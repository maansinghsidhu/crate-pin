package io.appfactory.cratepin.platform

/**
 * Strict tenant boundary identifier for CratePin inside Firebase project `maani-apps`
 * (Identity Platform Auth Tenant `crate-pin-y00ly`, Named Firestore Database `crate-pin`).
 * Never share collections, configs, or local storage with sibling tenants.
 */
object TenantConfig {
    const val APP_TENANT_ID: String = "crate-pin"
    const val SCHEMA_VERSION: Int = 1
}
