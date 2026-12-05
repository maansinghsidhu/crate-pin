package io.appfactory.cratepin.platform

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import io.appfactory.cratepin.domain.export.InsuranceReportCalculator
import io.appfactory.cratepin.domain.export.InsuranceValuationSummary
import io.appfactory.cratepin.domain.export.LabelSheetPaginator
import io.appfactory.cratepin.domain.export.LabelSheetTemplate
import io.appfactory.cratepin.domain.export.LabelSlotPlacement
import io.appfactory.cratepin.domain.model.BreakerPanel
import io.appfactory.cratepin.domain.model.CircuitBreaker
import io.appfactory.cratepin.domain.model.InventoryItem
import io.appfactory.cratepin.domain.model.RoomZone
import io.appfactory.cratepin.domain.model.StorageBin
import io.appfactory.cratepin.domain.model.ValueFormatter
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LabelSheetRequest(
    val template: LabelSheetTemplate,
    val bins: List<StorageBin>,
    val roomsById: Map<String, RoomZone>,
    val itemsByBin: Map<String, List<InventoryItem>>,
    val startSlotOffset: Int = 0,
    val includeItemSummary: Boolean = true,
)

data class InsurancePacketRequest(
    val title: String,
    val rooms: List<RoomZone>,
    val bins: List<StorageBin>,
    val items: List<InventoryItem>,
    val panels: List<BreakerPanel>,
    val breakers: List<CircuitBreaker>,
    val includePhotoIndex: Boolean = true,
    val includeBreakerDirectory: Boolean = true,
)

/**
 * Pure Android `PdfDocument` exporter generating multi-up Avery/thermal QR label PDFs
 * and Moving Manifest / Home Insurance Replacement-Value PDF packets.
 */
object PdfExportEngine {
    fun generateLabelSheetPdf(context: Context, request: LabelSheetRequest): File {
        val outDir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(outDir, "cratepin-labels-${System.currentTimeMillis()}.pdf")
        val doc = PdfDocument()
        try {
            PdfLabelSheetRenderer.writeToDocument(doc, request)
            FileOutputStream(file).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        return file
    }

    fun generateInsurancePacketPdf(context: Context, request: InsurancePacketRequest): File {
        val outDir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(outDir, "cratepin-manifest-${System.currentTimeMillis()}.pdf")
        val doc = PdfDocument()
        try {
            PdfInsurancePacketRenderer.writeToDocument(doc, request)
            FileOutputStream(file).use { doc.writeTo(it) }
        } finally {
            doc.close()
        }
        return file
    }
}

internal object PdfDrawPalette {
    val colorNavy = Color.rgb(13, 21, 38)
    val colorCyan = Color.rgb(2, 132, 199)
    val colorAmber = Color.rgb(234, 179, 8)
    val colorCrimson = Color.rgb(225, 29, 72)
    val colorSlate = Color.rgb(71, 85, 105)
    val colorBorder = Color.rgb(203, 213, 225)
    val colorBgTint = Color.rgb(245, 247, 250)

    fun bodyPaint(sizePt: Float, textColor: Int, bold: Boolean = false): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = sizePt
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    fun monoPaint(sizePt: Float, textColor: Int, bold: Boolean = false): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = sizePt
        typeface = Typeface.MONOSPACE
        isFakeBoldText = bold
    }

    fun drawScheduleHeader(canvas: Canvas, heading: String): Float {
        canvas.drawRect(0f, 0f, 612f, 44f, Paint().apply { color = colorNavy })
        canvas.drawText(heading, 36f, 27f, bodyPaint(12.5f, Color.WHITE, bold = true))
        return 70f
    }

    fun trimToWidth(text: String, paint: Paint, maxWidth: Float): String {
        val ellipsis = "…"
        return when {
            text.isEmpty() || maxWidth <= 0f -> ""
            paint.measureText(text) <= maxWidth -> text
            else -> {
                val availableWidth = (maxWidth - paint.measureText(ellipsis)).coerceAtLeast(0f)
                val count = paint.breakText(text, true, availableWidth, null)
                when {
                    count <= 0 -> ellipsis
                    count >= text.length -> text
                    else -> {
                        val safeEnd =
                            if (Character.isLowSurrogate(text[count])) (count - 1).coerceAtLeast(0) else count
                        if (safeEnd <= 0) ellipsis else text.substring(0, safeEnd) + ellipsis
                    }
                }
            }
        }
    }
}

private object PdfLabelSheetRenderer {
    private data class LabelDrawArgs(
        val slot: LabelSlotPlacement,
        val template: LabelSheetTemplate,
        val bin: StorageBin,
        val roomName: String,
        val items: List<InventoryItem>,
        val includeSummary: Boolean,
    )

    fun writeToDocument(doc: PdfDocument, request: LabelSheetRequest) {
        val placements =
            LabelSheetPaginator.computePlacements(
                template = request.template,
                labelCount = request.bins.size,
                startSlotOffset = request.startSlotOffset,
            )
        val totalPages =
            LabelSheetPaginator
                .pageCount(request.template, request.bins.size, request.startSlotOffset)
                .coerceAtLeast(1)

        val groupedByPage = placements.withIndex().groupBy { it.value.pageIndex }
        for (pageIdx in 0 until totalPages) {
            val info =
                PdfDocument.PageInfo
                    .Builder(
                        request.template.pageWidthPt,
                        request.template.pageHeightPt,
                        pageIdx + 1,
                    ).create()
            val page = doc.startPage(info)
            groupedByPage[pageIdx].orEmpty().forEach { (binIdx, slot) ->
                val bin = request.bins[binIdx]
                val roomName = request.roomsById[bin.roomId]?.name.orEmpty()
                val binItems = request.itemsByBin[bin.id].orEmpty()
                drawSingleLabel(
                    canvas = page.canvas,
                    args =
                    LabelDrawArgs(
                        slot = slot,
                        template = request.template,
                        bin = bin,
                        roomName = roomName,
                        items = binItems,
                        includeSummary = request.includeItemSummary,
                    ),
                )
            }
            doc.finishPage(page)
        }
    }

    private fun drawSingleLabel(canvas: Canvas, args: LabelDrawArgs) {
        val slot = args.slot
        val rect = RectF(slot.leftPt, slot.topPt, slot.leftPt + slot.widthPt, slot.topPt + slot.heightPt)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDrawPalette.colorBorder
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        canvas.drawRoundRect(rect, 4f, 4f, borderPaint)

        val qrSize = qrPixelSizeFor(args.template)
        val qrLeft = rect.left + 8f
        val qrTop = rect.top + (rect.height() - qrSize) / 2f
        val qrBmp = QrBitmapGenerator.generateQrBitmap(args.bin.qrPayload, sizePx = qrSize * 2)
        if (qrBmp != null) {
            canvas.drawBitmap(qrBmp, null, RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize), null)
            qrBmp.recycle()
        }

        drawLabelTextBlock(canvas, rect, qrLeft + qrSize + 8f, args)
    }

    private fun drawLabelTextBlock(canvas: Canvas, rect: RectF, textLeft: Float, args: LabelDrawArgs) {
        val compact = args.template == LabelSheetTemplate.AVERY_5160
        val availWidth = (rect.right - textLeft - 6f).coerceAtLeast(40f)
        val tapeHeight = if (compact) 13f else 17f
        val tapeRight = textLeft + availWidth.coerceAtMost(96f)
        val tapeRect = RectF(textLeft, rect.top + 8f, tapeRight, rect.top + 8f + tapeHeight)
        canvas.drawRoundRect(
            tapeRect,
            2f,
            2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PdfDrawPalette.colorAmber },
        )

        val codePaint = PdfDrawPalette.monoPaint(if (compact) 8.5f else 10.5f, Color.rgb(26, 20, 0), bold = true)
        canvas.drawText(args.bin.codeTag.take(14), textLeft + 4f, rect.top + 8f + tapeHeight - 3.5f, codePaint)

        val titlePaint = PdfDrawPalette.bodyPaint(if (compact) 10f else 13f, PdfDrawPalette.colorNavy, bold = true)
        val titleY = rect.top + 8f + tapeHeight + if (compact) 13f else 18f
        val safeLabel = PdfDrawPalette.trimToWidth(args.bin.label, titlePaint, availWidth)
        canvas.drawText(safeLabel, textLeft, titleY, titlePaint)

        val metaPaint = PdfDrawPalette.bodyPaint(if (compact) 7.5f else 9.5f, PdfDrawPalette.colorSlate)
        val loc = listOf(args.roomName, args.bin.shelfPosition).filter { it.isNotBlank() }.joinToString(" · ")
        val metaY = rect.top + 8f + tapeHeight + if (compact) 25f else 33f
        canvas.drawText(PdfDrawPalette.trimToWidth(loc, metaPaint, availWidth), textLeft, metaY, metaPaint)

        if (args.includeSummary && !compact && args.items.isNotEmpty()) {
            val summaryPaint = PdfDrawPalette.bodyPaint(8.5f, PdfDrawPalette.colorNavy)
            val maxLines = if (args.template == LabelSheetTemplate.AVERY_5163) 3 else 6
            val startY = rect.top + 8f + tapeHeight + 48f
            args.items.take(maxLines).forEachIndexed { idx, item ->
                val lineText = PdfDrawPalette.trimToWidth("• ${item.quantity}× ${item.name}", summaryPaint, availWidth)
                canvas.drawText(lineText, textLeft, startY + idx * 11.5f, summaryPaint)
            }
        }
    }

    private fun qrPixelSizeFor(template: LabelSheetTemplate): Int = when (template) {
        LabelSheetTemplate.AVERY_5160 -> 54
        LabelSheetTemplate.AVERY_5163 -> 96
        LabelSheetTemplate.AVERY_5164 -> 132
        LabelSheetTemplate.THERMAL_4X6 -> 168
    }
}

private object PdfInsurancePacketRenderer {
    fun writeToDocument(doc: PdfDocument, request: InsurancePacketRequest) {
        val summary = InsuranceReportCalculator.summarize(request.rooms, request.bins, request.items)
        val dateText = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

        var pageNum = 1
        val page1 = doc.startPage(PdfDocument.PageInfo.Builder(612, 792, pageNum++).create())
        drawSummaryCoverPage(page1.canvas, request.title, dateText, summary, request.breakers.size)
        doc.finishPage(page1)

        pageNum = drawInventorySchedulePages(doc, pageNum, request)
        if (request.includeBreakerDirectory && request.breakers.isNotEmpty()) {
            pageNum = drawBreakerDirectoryPages(doc, pageNum, request.panels, request.breakers, request.rooms)
        }
        if (request.includePhotoIndex) {
            drawPhotoIndexPages(doc, pageNum, request.bins, request.panels, request.rooms)
        }
    }

    private fun drawSummaryCoverPage(
        canvas: Canvas,
        title: String,
        dateText: String,
        summary: InsuranceValuationSummary,
        breakerCount: Int,
    ) {
        canvas.drawRect(0f, 0f, 612f, 96f, Paint().apply { color = PdfDrawPalette.colorNavy })
        canvas.drawRect(0f, 96f, 612f, 102f, Paint().apply { color = PdfDrawPalette.colorCyan })
        val titlePaint = PdfDrawPalette.bodyPaint(21f, Color.WHITE, bold = true)
        canvas.drawText(PdfDrawPalette.trimToWidth(title, titlePaint, 540f), 36f, 48f, titlePaint)
        val subPaint = PdfDrawPalette.bodyPaint(11f, Color.rgb(148, 163, 184))
        canvas.drawText("Generated by CratePin Offline Home Vault · $dateText", 36f, 72f, subPaint)

        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PdfDrawPalette.colorBgTint }
        canvas.drawRoundRect(RectF(36f, 124f, 576f, 206f), 8f, 8f, cardBg)
        val valLabelPaint = PdfDrawPalette.bodyPaint(10f, PdfDrawPalette.colorSlate)
        canvas.drawText("TOTAL INSURED REPLACEMENT VALUE", 52f, 148f, valLabelPaint)
        canvas.drawText(
            ValueFormatter.formatCurrencyCents(summary.totalReplacementValueCents),
            52f,
            180f,
            PdfDrawPalette.monoPaint(22f, PdfDrawPalette.colorNavy, bold = true),
        )
        val countsText =
            "${summary.totalRooms} Rooms · ${summary.totalBins} Bins · " +
                "${summary.totalItems} Items · $breakerCount Breakers"
        canvas.drawText(countsText, 272f, 180f, PdfDrawPalette.monoPaint(12.5f, PdfDrawPalette.colorCyan, bold = true))

        val nextY = drawCategoryBars(canvas, summary, startY = 236f)
        drawRoomSummaryTable(canvas, summary, startY = nextY + 18f)
    }

    private fun drawCategoryBars(canvas: Canvas, summary: InsuranceValuationSummary, startY: Float): Float {
        var y = startY
        val headerPaint = PdfDrawPalette.bodyPaint(13f, PdfDrawPalette.colorNavy, bold = true)
        canvas.drawText("REPLACEMENT VALUE BY CATEGORY", 36f, y, headerPaint)
        y += 18f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PdfDrawPalette.colorBgTint }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PdfDrawPalette.colorCyan }
        val rowPaint = PdfDrawPalette.bodyPaint(10.5f, PdfDrawPalette.colorNavy)
        val valPaint = PdfDrawPalette.monoPaint(10.5f, PdfDrawPalette.colorSlate)

        summary.categoryBreakdown.take(8).forEach { cat ->
            canvas.drawText(PdfDrawPalette.trimToWidth(cat.category, rowPaint, 128f), 36f, y + 11f, rowPaint)
            canvas.drawRoundRect(RectF(170f, y, 450f, y + 13f), 3f, 3f, trackPaint)
            val fillW = (280f * cat.shareFraction).coerceAtLeast(if (cat.totalValueCents > 0) 6f else 0f)
            canvas.drawRoundRect(RectF(170f, y, 170f + fillW, y + 13f), 3f, 3f, fillPaint)
            canvas.drawText(ValueFormatter.formatCurrencyCents(cat.totalValueCents), 466f, y + 11f, valPaint)
            y += 22f
        }
        return y
    }

    private fun drawRoomSummaryTable(canvas: Canvas, summary: InsuranceValuationSummary, startY: Float) {
        var y = startY
        val hdrPaint = PdfDrawPalette.bodyPaint(13f, PdfDrawPalette.colorNavy, bold = true)
        canvas.drawText("ROOM & ZONE SUMMARY", 36f, y, hdrPaint)
        y += 16f
        canvas.drawLine(
            36f,
            y,
            576f,
            y,
            Paint().apply {
                color = PdfDrawPalette.colorBorder
                strokeWidth = 0.8f
            },
        )
        y += 16f
        val rowPaint = PdfDrawPalette.bodyPaint(10.5f, PdfDrawPalette.colorNavy)
        val valPaint = PdfDrawPalette.monoPaint(10.5f, PdfDrawPalette.colorSlate)
        summary.roomBreakdown.take(12).forEach { room ->
            canvas.drawText(PdfDrawPalette.trimToWidth(room.roomName, rowPaint, 214f), 36f, y, rowPaint)
            canvas.drawText("${room.binCount} bins · ${room.itemCount} items", 260f, y, valPaint)
            canvas.drawText(ValueFormatter.formatCurrencyCents(room.totalValueCents), 466f, y, valPaint)
            y += 18f
        }
    }

    private fun drawInventorySchedulePages(doc: PdfDocument, startPageNum: Int, request: InsurancePacketRequest): Int {
        val roomsById = request.rooms.associateBy { it.id }
        val itemsByBin = request.items.groupBy { it.binId }
        val sortedBins = request.bins.sortedWith(compareBy({ roomsById[it.roomId]?.name ?: "" }, { it.codeTag }))

        var pageNum = startPageNum
        var page = doc.startPage(PdfDocument.PageInfo.Builder(612, 792, pageNum++).create())
        var y = PdfDrawPalette.drawScheduleHeader(page.canvas, "ITEMIZED INVENTORY & MOVING MANIFEST")
        val linePaint = Paint().apply {
            color = PdfDrawPalette.colorBorder
            strokeWidth = 0.7f
        }

        sortedBins.forEach { bin ->
            val binItems = itemsByBin[bin.id].orEmpty()
            if (y > 700f) {
                doc.finishPage(page)
                page = doc.startPage(PdfDocument.PageInfo.Builder(612, 792, pageNum++).create())
                y = PdfDrawPalette.drawScheduleHeader(page.canvas, "ITEMIZED INVENTORY & MOVING MANIFEST (CONT.)")
            }
            val roomName = roomsById[bin.roomId]?.name ?: "Unassigned"
            val state = drawBinScheduleBlock(
                doc = doc,
                cursor = ScheduleCursor(page, pageNum, y),
                bin = bin,
                roomName = roomName,
                binItems = binItems,
            )
            page = state.page
            pageNum = state.nextPageNum
            y = state.yPos
            page.canvas.drawLine(36f, y, 576f, y, linePaint)
            y += 14f
        }
        doc.finishPage(page)
        return pageNum
    }

    private data class ScheduleCursor(val page: PdfDocument.Page, val nextPageNum: Int, val yPos: Float)

    private fun drawBinScheduleBlock(
        doc: PdfDocument,
        cursor: ScheduleCursor,
        bin: StorageBin,
        roomName: String,
        binItems: List<InventoryItem>,
    ): ScheduleCursor {
        var page = cursor.page
        var pageNum = cursor.nextPageNum
        var y = cursor.yPos
        val binTitlePaint = PdfDrawPalette.bodyPaint(11.5f, PdfDrawPalette.colorCyan, bold = true)
        val itemPaint = PdfDrawPalette.bodyPaint(9.5f, PdfDrawPalette.colorNavy)
        val valPaint = PdfDrawPalette.monoPaint(9.5f, PdfDrawPalette.colorSlate)

        val flags =
            listOfNotNull(
                if (bin.isFragile) "FRAGILE" else null,
                if (bin.isSeasonal) "SEASONAL" else null,
            ).joinToString(" · ")
        val suffix = if (flags.isNotBlank()) "($flags)" else ""
        val binHeader = "[${bin.codeTag}] ${bin.label} — $roomName $suffix"
        page.canvas.drawText(PdfDrawPalette.trimToWidth(binHeader, binTitlePaint, 540f), 36f, y, binTitlePaint)
        y += 14f

        if (binItems.isEmpty()) {
            page.canvas.drawText("  (No itemized entries yet)", 44f, y, valPaint)
            return ScheduleCursor(page, pageNum, y + 14f)
        }
        binItems.forEach { item ->
            if (y > 748f) {
                doc.finishPage(page)
                page = doc.startPage(PdfDocument.PageInfo.Builder(612, 792, pageNum++).create())
                y = PdfDrawPalette.drawScheduleHeader(page.canvas, "ITEMIZED INVENTORY (CONT.)")
                val contHdr = PdfDrawPalette.trimToWidth("$binHeader (cont.)", binTitlePaint, 540f)
                page.canvas.drawText(contHdr, 36f, y, binTitlePaint)
                y += 14f
            }
            val serialPart =
                listOfNotNull(
                    item.brand.takeIf { it.isNotBlank() },
                    item.modelNumber.takeIf { it.isNotBlank() }?.let { "M:$it" },
                    item.serialNumber.takeIf { it.isNotBlank() }?.let { "S:$it" },
                ).joinToString(" ")
            val tagText = if (serialPart.isNotBlank()) "($serialPart)" else ""
            val leftLabel = "${item.quantity}× ${item.name} $tagText"
            page.canvas.drawText(PdfDrawPalette.trimToWidth(leftLabel, itemPaint, 420f), 44f, y, itemPaint)
            page.canvas.drawText(ValueFormatter.formatCurrencyCents(item.totalValueCents), 485f, y, valPaint)
            y += 14f
        }
        return ScheduleCursor(page, pageNum, y)
    }

    private fun drawBreakerDirectoryPages(
        doc: PdfDocument,
        startPageNum: Int,
        panels: List<BreakerPanel>,
        breakers: List<CircuitBreaker>,
        rooms: List<RoomZone>,
    ): Int {
        val roomsById = rooms.associateBy { it.id }
        var pageNum = startPageNum
        var page = doc.startPage(PdfDocument.PageInfo.Builder(612, 792, pageNum++).create())
        var y = PdfDrawPalette.drawScheduleHeader(page.canvas, "ELECTRICAL CIRCUIT BREAKER DIRECTORY")

        val rowPaint = PdfDrawPalette.bodyPaint(10f, PdfDrawPalette.colorNavy)
        val valPaint = PdfDrawPalette.monoPaint(9.5f, PdfDrawPalette.colorSlate)
        val alertPaint = PdfDrawPalette.bodyPaint(9.5f, PdfDrawPalette.colorCrimson, bold = true)
        val panelTitlePaint = PdfDrawPalette.bodyPaint(12f, PdfDrawPalette.colorCyan, bold = true)

        panels.forEach { panel ->
            if (y > 710f) {
                doc.finishPage(page)
                page = doc.startPage(PdfDocument.PageInfo.Builder(612, 792, pageNum++).create())
                y = PdfDrawPalette.drawScheduleHeader(page.canvas, "ELECTRICAL CIRCUIT BREAKER DIRECTORY (CONT.)")
            }
            val panelHeader = "${panel.name} (${panel.mainAmperage}A) · ${panel.locationLabel}"
            val trimmedPanel = PdfDrawPalette.trimToWidth(panelHeader, panelTitlePaint, 540f)
            page.canvas.drawText(trimmedPanel, 36f, y, panelTitlePaint)
            y += 18f

            breakers.filter { it.panelId == panel.id }.sortedBy { it.slotNumber }.forEach { br ->
                if (y > 748f) {
                    doc.finishPage(page)
                    page = doc.startPage(PdfDocument.PageInfo.Builder(612, 792, pageNum++).create())
                    y = PdfDrawPalette.drawScheduleHeader(page.canvas, "ELECTRICAL CIRCUIT BREAKER DIRECTORY (CONT.)")
                }
                val roomText = br.roomId?.let { roomsById[it]?.name }.orEmpty()
                val labelText = "${br.label} ${if (roomText.isNotBlank()) "($roomText)" else ""}"
                val statusPaint = if (br.status.name == "TRIPPED") alertPaint else valPaint
                page.canvas.drawText("Slot ${br.slotNumber.toString().padStart(2, '0')}", 40f, y, valPaint)
                page.canvas.drawText("${br.amperage}A/${br.voltage}V ${br.breakerType.shortLabel}", 104f, y, valPaint)
                page.canvas.drawText(PdfDrawPalette.trimToWidth(labelText, rowPaint, 290f), 216f, y, rowPaint)
                page.canvas.drawText(br.status.label, 524f, y, statusPaint)
                y += 16f
            }
            y += 14f
        }
        doc.finishPage(page)
        return pageNum
    }

    private fun drawPhotoIndexPages(
        doc: PdfDocument,
        startPageNum: Int,
        bins: List<StorageBin>,
        panels: List<BreakerPanel>,
        rooms: List<RoomZone>,
    ) {
        val roomsById = rooms.associateBy { it.id }
        val photoEntries =
            buildList {
                bins.filter { !it.photoPath.isNullOrBlank() }.forEach { bin ->
                    add(Triple("${bin.codeTag} · ${bin.label}", roomsById[bin.roomId]?.name.orEmpty(), bin.photoPath!!))
                }
                panels.filter { !it.photoPath.isNullOrBlank() }.forEach { panel ->
                    add(Triple("PANEL · ${panel.name}", panel.locationLabel, panel.photoPath!!))
                }
            }
        if (photoEntries.isEmpty()) return

        var pageNum = startPageNum
        var page = doc.startPage(PdfDocument.PageInfo.Builder(612, 792, pageNum++).create())
        var y = PdfDrawPalette.drawScheduleHeader(page.canvas, "VISUAL PHOTOGRAPHIC EVIDENCE INDEX")
        var col = 0

        val captionPaint = PdfDrawPalette.bodyPaint(10f, PdfDrawPalette.colorNavy, bold = true)
        val subPaint = PdfDrawPalette.bodyPaint(9f, PdfDrawPalette.colorSlate)
        val boxBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDrawPalette.colorBorder
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        photoEntries.forEach { (title, sub, path) ->
            if (col == 0 && y + 210f > 756f) {
                doc.finishPage(page)
                page = doc.startPage(PdfDocument.PageInfo.Builder(612, 792, pageNum++).create())
                y = PdfDrawPalette.drawScheduleHeader(page.canvas, "VISUAL PHOTOGRAPHIC EVIDENCE INDEX (CONT.)")
            }
            val left = if (col == 0) 36f else 318f
            val boxRect = RectF(left, y, left + 258f, y + 170f)
            ImageBitmapUtils.decodeFileBitmap(path, maxDim = 640)?.let { bmp ->
                page.canvas.drawBitmap(bmp, null, boxRect, null)
                bmp.recycle()
            }
            page.canvas.drawRect(boxRect, boxBorder)
            page.canvas.drawText(PdfDrawPalette.trimToWidth(title, captionPaint, 254f), left, y + 185f, captionPaint)
            page.canvas.drawText(PdfDrawPalette.trimToWidth(sub, subPaint, 254f), left, y + 198f, subPaint)
            if (col == 0) {
                col = 1
            } else {
                col = 0
                y += 222f
            }
        }
        doc.finishPage(page)
    }
}
