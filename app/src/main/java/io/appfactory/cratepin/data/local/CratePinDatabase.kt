package io.appfactory.cratepin.data.local

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

// Exposes five Room DAOs alongside unified FTS5 indexing and BM25 query helpers.
@Suppress("TooManyFunctions")
@Database(
    entities = [
        RoomZoneEntity::class,
        StorageBinEntity::class,
        InventoryItemEntity::class,
        BreakerPanelEntity::class,
        CircuitBreakerEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class CratePinDatabase : RoomDatabase() {
    abstract fun roomDao(): RoomDao

    abstract fun binDao(): BinDao

    abstract fun itemDao(): ItemDao

    abstract fun breakerPanelDao(): BreakerPanelDao

    abstract fun breakerDao(): BreakerDao

    @Volatile
    private var fts5Supported: Boolean? = null

    @Volatile
    internal var fts5Dirty: Boolean = false

    private fun isFts5Supported(db: SupportSQLiteDatabase): Boolean =
        fts5Supported ?: hasFts5CompileOption(db).also { fts5Supported = it }

    fun markFts5Dirty() {
        fts5Dirty = true
        runCatching {
            val db = openHelper.writableDatabase
            if (isFts5Supported(db)) {
                ensureFts5Table(db)
                setFts5DirtyFlag(db, true)
            }
        }
    }

    fun upsertFts5Doc(docType: String, docId: String, title: String, body: String, codeTag: String) {
        runCatching {
            val db = openHelper.writableDatabase
            if (!isFts5Supported(db)) return
            ensureFts5Table(db)
            db.execSQL(
                "DELETE FROM cratepin_fts5 WHERE doc_type = ? AND doc_id = ?",
                arrayOf(docType, docId),
            )
            db.compileStatement(INSERT_FTS5_SQL).use { stmt ->
                stmt.bindString(1, docType)
                stmt.bindString(2, docId)
                stmt.bindString(3, title)
                stmt.bindString(4, body)
                stmt.bindString(5, codeTag)
                stmt.executeInsert()
            }
        }.onFailure {
            markFts5Dirty()
        }
    }

    fun deleteFts5Doc(docType: String, docId: String) {
        runCatching {
            val db = openHelper.writableDatabase
            if (!isFts5Supported(db)) return
            ensureFts5Table(db)
            db.execSQL(
                "DELETE FROM cratepin_fts5 WHERE doc_type = ? AND doc_id = ?",
                arrayOf(docType, docId),
            )
        }.onFailure {
            markFts5Dirty()
        }
    }

    fun rebuildFts5Index(
        rooms: List<RoomZoneEntity>,
        bins: List<StorageBinEntity>,
        items: List<InventoryItemEntity>,
        breakers: List<CircuitBreakerEntity>,
    ) {
        val db = openHelper.writableDatabase
        if (!isFts5Supported(db)) return
        ensureFts5Table(db)
        val startedLocalTx = !db.inTransaction()
        if (startedLocalTx) db.beginTransaction()
        try {
            populateFts5Rows(db, rooms, bins, items, breakers)
            setFts5DirtyFlag(db, false)
            if (startedLocalTx) db.setTransactionSuccessful()
            fts5Dirty = false
        } finally {
            if (startedLocalTx) db.endTransaction()
        }
    }

    private fun populateFts5Rows(
        db: SupportSQLiteDatabase,
        rooms: List<RoomZoneEntity>,
        bins: List<StorageBinEntity>,
        items: List<InventoryItemEntity>,
        breakers: List<CircuitBreakerEntity>,
    ) {
        val roomsById = rooms.associateBy { it.id }
        val binsById = bins.associateBy { it.id }
        db.execSQL("DELETE FROM cratepin_fts5")
        db.compileStatement(INSERT_FTS5_SQL).use { stmt ->
            bins.forEach { bin ->
                val room = roomsById[bin.roomId]
                val body = joinNonBlank(room?.name, bin.category, bin.shelfPosition, bin.notes)
                bindAndInsert(stmt, FtsDocEntry(DOC_TYPE_BIN, bin.id, bin.label, body, bin.codeTag))
            }
            items.forEach { item ->
                val bin = binsById[item.binId]
                val room = bin?.let { roomsById[it.roomId] }
                val body = joinNonBlank(
                    item.category,
                    item.brand,
                    item.modelNumber,
                    item.serialNumber,
                    item.tagsCsv,
                    item.notes,
                    bin?.label,
                    room?.name,
                )
                val tag = bin?.codeTag ?: item.category
                bindAndInsert(stmt, FtsDocEntry(DOC_TYPE_ITEM, item.id, item.name, body, tag))
            }
            breakers.forEach { breaker ->
                val room = breaker.roomId?.let { roomsById[it] }
                val body = joinNonBlank(
                    breaker.panelName,
                    "Slot ${breaker.slotNumber}",
                    "${breaker.amperage}A",
                    breaker.breakerTypeKey,
                    breaker.statusName,
                    room?.name,
                    breaker.notes,
                )
                val codeTag = "${breaker.amperage}A S${breaker.slotNumber}"
                bindAndInsert(stmt, FtsDocEntry(DOC_TYPE_BREAKER, breaker.id, breaker.label, body, codeTag))
            }
        }
    }

    /**
     * Queries FTS5 returning `(doc_type, doc_id)` ordered by BM25 rank,
     * or `null` if FTS5 is unavailable on this SQLite build.
     */
    fun queryFts5(matchExpr: String, limit: Int = DEFAULT_FTS_LIMIT): List<Pair<String, String>>? {
        val db = openHelper.readableDatabase
        if (!isFts5Supported(db)) {
            fts5Dirty = false
            return null
        }
        if (fts5Dirty) {
            runCatching {
                val writableDb = openHelper.writableDatabase
                ensureFts5Table(writableDb)
                reconcileFts5IfNeeded(writableDb, forceDirty = true)
                fts5Dirty = false
            }
        }
        return if (matchExpr.isBlank()) {
            emptyList()
        } else {
            executeFts5Query(db, matchExpr, limit)
        }
    }

    private fun executeFts5Query(
        db: SupportSQLiteDatabase,
        matchExpr: String,
        limit: Int,
    ): List<Pair<String, String>>? = try {
        val results = mutableListOf<Pair<String, String>>()
        db.query(
            """
                SELECT doc_type, doc_id
                FROM cratepin_fts5
                WHERE cratepin_fts5 MATCH ?
                ORDER BY bm25(cratepin_fts5, 0.0, 0.0, 2.5, 1.0, 1.8)
                LIMIT ?
            """.trimIndent(),
            arrayOf(matchExpr, limit),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                results += cursor.getString(0) to cursor.getString(1)
            }
        }
        results
    } catch (_: SQLiteException) {
        null
    }

    companion object {
        const val DOC_TYPE_BIN = "bin"
        const val DOC_TYPE_ITEM = "item"
        const val DOC_TYPE_BREAKER = "breaker"
        private const val DEFAULT_FTS_LIMIT = 150
        private const val INSERT_FTS5_SQL =
            "INSERT INTO cratepin_fts5 (doc_type, doc_id, title, body, code_tag) VALUES (?, ?, ?, ?, ?)"
        private val FTS_SPECIAL_CHARS = Regex("""["*\-:()^+'\\/?,;.\[\]{}]""")

        fun build(context: Context): CratePinDatabase = Room
            .databaseBuilder(context.applicationContext, CratePinDatabase::class.java, "cratepin.db")
            .addCallback(ftsCallback())
            .build()

        fun buildInMemory(context: Context): CratePinDatabase = Room
            .inMemoryDatabaseBuilder(context.applicationContext, CratePinDatabase::class.java)
            .allowMainThreadQueries()
            .addCallback(ftsCallback())
            .build()

        fun buildFtsMatchQuery(raw: String): String {
            val cleaned = raw.trim().replace(FTS_SPECIAL_CHARS, " ")
            val tokens = cleaned.split(Regex("\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
            if (tokens.isEmpty()) return ""
            return tokens.joinToString(" ") { "\"$it\"*" }
        }

        private fun ftsCallback(): Callback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                runCatching {
                    if (hasFts5CompileOption(db)) ensureFts5Table(db)
                }
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                runCatching {
                    if (hasFts5CompileOption(db)) {
                        ensureFts5Table(db)
                        reconcileFts5IfNeeded(db)
                    }
                }
            }
        }

        internal fun hasFts5CompileOption(db: SupportSQLiteDatabase): Boolean = runCatching {
            db.query("PRAGMA compile_options").use { cursor ->
                while (cursor.moveToNext()) {
                    if (cursor.getString(0).equals("ENABLE_FTS5", ignoreCase = true)) {
                        return@runCatching true
                    }
                }
                false
            }
        }.getOrDefault(false)

        internal fun ensureFts5Table(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE VIRTUAL TABLE IF NOT EXISTS cratepin_fts5 USING fts5(
                    doc_type UNINDEXED,
                    doc_id UNINDEXED,
                    title,
                    body,
                    code_tag,
                    tokenize = 'unicode61'
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS cratepin_fts5_meta (
                    id INTEGER PRIMARY KEY CHECK (id = 1),
                    dirty INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent(),
            )
            db.execSQL("INSERT OR IGNORE INTO cratepin_fts5_meta (id, dirty) VALUES (1, 0)")
        }

        internal fun setFts5DirtyFlag(db: SupportSQLiteDatabase, dirty: Boolean) {
            db.execSQL(
                "INSERT OR REPLACE INTO cratepin_fts5_meta (id, dirty) VALUES (1, ?)",
                arrayOf(if (dirty) 1 else 0),
            )
        }

        internal fun isFts5DirtyFlag(db: SupportSQLiteDatabase): Boolean = runCatching {
            db.query("SELECT dirty FROM cratepin_fts5_meta WHERE id = 1").use { cursor ->
                cursor.moveToFirst() && cursor.getInt(0) != 0
            }
        }.getOrDefault(false)

        internal fun reconcileFts5IfNeeded(db: SupportSQLiteDatabase, forceDirty: Boolean = false) {
            val isDirty = forceDirty || isFts5DirtyFlag(db)
            var expectedCount = 0L
            var ftsCount = 0L
            if (!isDirty) {
                db.query(
                    """
                    SELECT
                        (SELECT COUNT(*) FROM bins) +
                        (SELECT COUNT(*) FROM items) +
                        (SELECT COUNT(*) FROM breakers),
                        (SELECT COUNT(*) FROM cratepin_fts5)
                    """.trimIndent(),
                ).use { cursor ->
                    if (cursor.moveToFirst()) {
                        expectedCount = cursor.getLong(0)
                        ftsCount = cursor.getLong(1)
                    }
                }
            }
            if (isDirty || expectedCount != ftsCount) {
                db.beginTransaction()
                try {
                    db.execSQL("DELETE FROM cratepin_fts5")
                    db.execSQL(
                        """
                        INSERT INTO cratepin_fts5 (doc_type, doc_id, title, body, code_tag)
                        SELECT '$DOC_TYPE_BIN', b.id, b.label,
                            TRIM(COALESCE(r.name, '') || ' ' || b.category || ' ' || b.shelfPosition || ' ' || b.notes),
                            b.codeTag
                        FROM bins b
                        LEFT JOIN rooms r ON r.id = b.roomId
                        """.trimIndent(),
                    )
                    db.execSQL(
                        """
                        INSERT INTO cratepin_fts5 (doc_type, doc_id, title, body, code_tag)
                        SELECT '$DOC_TYPE_ITEM', i.id, i.name,
                            TRIM(i.category || ' ' || i.brand || ' ' || i.modelNumber || ' ' || i.serialNumber ||
                                ' ' || i.tagsCsv || ' ' || i.notes || ' ' || COALESCE(b.label, '') ||
                                ' ' || COALESCE(r.name, '')),
                            COALESCE(b.codeTag, i.category)
                        FROM items i
                        LEFT JOIN bins b ON b.id = i.binId
                        LEFT JOIN rooms r ON r.id = b.roomId
                        """.trimIndent(),
                    )
                    db.execSQL(
                        """
                        INSERT INTO cratepin_fts5 (doc_type, doc_id, title, body, code_tag)
                        SELECT '$DOC_TYPE_BREAKER', br.id, br.label,
                            TRIM(br.panelName || ' Slot ' || br.slotNumber || ' ' || br.amperage || 'A ' ||
                                br.breakerTypeKey || ' ' || br.statusName || ' ' || COALESCE(r.name, '') ||
                                ' ' || br.notes),
                            br.amperage || 'A S' || br.slotNumber
                        FROM breakers br
                        LEFT JOIN rooms r ON r.id = br.roomId
                        """.trimIndent(),
                    )
                    setFts5DirtyFlag(db, false)
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
        }

        private data class FtsDocEntry(
            val docType: String,
            val docId: String,
            val title: String,
            val body: String,
            val codeTag: String,
        )

        private fun bindAndInsert(stmt: androidx.sqlite.db.SupportSQLiteStatement, entry: FtsDocEntry) {
            stmt.clearBindings()
            stmt.bindString(1, entry.docType)
            stmt.bindString(2, entry.docId)
            stmt.bindString(3, entry.title)
            stmt.bindString(4, entry.body)
            stmt.bindString(5, entry.codeTag)
            stmt.executeInsert()
        }

        private fun joinNonBlank(vararg parts: String?): String =
            parts.mapNotNull { it?.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
    }
}
