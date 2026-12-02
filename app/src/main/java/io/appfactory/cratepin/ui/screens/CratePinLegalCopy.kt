package io.appfactory.cratepin.ui.screens

/**
 * Clean, accurate, user-readable copy constants for Privacy Policy, Terms of Service,
 * and Open-Source Licenses in CratePin.
 */
object CratePinLegalCopy {
    val PRIVACY_POLICY_SECTIONS: List<Pair<String, String>> = listOf(
        "Offline-First Storage" to (
            "All rooms, storage bins, photos, item valuations, and circuit breaker " +
                "panels are stored locally on your device in Room SQLite and internal app storage."
            ),
        "FOSS Build Guarantee" to (
            "The F-Droid / GitHub FOSS flavor strips INTERNET and ACCESS_NETWORK_STATE " +
                "permissions completely and contains zero analytics, ads, or cloud SDKs."
            ),
        "Optional Google Play Cloud Sync" to (
            "If you opt in on the Google Play flavor via Google Sign-In or Email & Password, " +
                "metadata (room names, bin labels, item summaries, breaker schedules, and summary counts—" +
                "never bin photos or billing credentials) is synced exclusively to CratePin's isolated tenant " +
                "database (crate-pin) scoped to your authenticated user ID."
            ),
        "Encrypted Local Backups" to (
            "AES-256-GCM + PBKDF2-HMAC-SHA256 local ZIP backups stay under your control."
            ),
        "Account Deletion" to (
            "You can permanently delete your cloud account and synced cloud data at any time " +
                "from Settings -> Account -> Delete Account while keeping or clearing local device data as desired."
            ),
    )

    val TERMS_OF_SERVICE_SECTIONS: List<Pair<String, String>> = listOf(
        "User Data Ownership" to (
            "You retain full ownership of all data, photos, inventories, and notes you create " +
                "within CratePin. Your data belongs to you, stored securely on your device and optionally " +
                "synchronized to your private cloud storage if enabled."
            ),
        "Electrical Safety Disclaimer" to (
            "CratePin breaker maps and electrical panel documentation are provided for personal " +
                "reference logs only. Electrical work carries inherent risks. Users must strictly follow local " +
                "electrical codes, shut off main power before servicing panels, and always verify zero voltage " +
                "with an approved voltage tester before touching any wiring or components."
            ),
        "CratePin Free vs. Pro" to (
            "CratePin Free includes unlimited rooms, storage bins, items, interactive photo pinning, " +
                "circuit breaker mapping, offline QR stickers, and AES-256 encrypted backups. CratePin Pro " +
                "unlocks on-device AI Bin Vision Tagger, Appliance Nameplate OCR, Multi-Up QR Label Sheet PDFs, " +
                "and Moving & Home Insurance Replacement-Value PDF packets."
            ),
        "Open-Source Licensing" to (
            "CratePin is open-source software licensed under the Apache License 2.0. You may review, " +
                "audit, and contribute to the source code repository under the terms of the license."
            ),
    )

    val OPEN_SOURCE_LICENSES: List<Pair<String, String>> = listOf(
        "Kotlin & Coroutines" to "Apache-2.0",
        "Jetpack Compose, Material 3, Room, CameraX, DataStore, Glance" to "Apache-2.0",
        "ZXing Core" to "Apache-2.0",
        "Tesseract4Android / Tesseract OCR" to "Apache-2.0 (FOSS flavor)",
        "Space Grotesk, Plus Jakarta Sans & JetBrains Mono fonts" to "SIL OFL 1.1",
    )
}
