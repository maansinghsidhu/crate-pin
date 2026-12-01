package io.appfactory.cratepin.platform

/**
 * Strict Wave-4 tenant boundary identifier for CratePin inside shared Firebase project `fleet-01-maani`.
 * Never share collections, configs, or local storage with sibling tenants.
 */
object TenantConfig {
    const val APP_TENANT_ID: String = "crate-pin"
    const val SCHEMA_VERSION: Int = 1
}
