package io.appfactory.cratepin.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.appfactory.cratepin.R

/**
 * Clean, accurate, localized copy helpers for Privacy Policy, Terms of Service,
 * and Open-Source Licenses in CratePin.
 */
object CratePinLegalCopy {
    @Composable
    fun privacyPolicySections(): List<Pair<String, String>> = listOf(
        stringResource(R.string.legal_privacy_h1) to stringResource(R.string.legal_privacy_b1),
        stringResource(R.string.legal_privacy_h2) to stringResource(R.string.legal_privacy_b2),
        stringResource(R.string.legal_privacy_h3) to stringResource(R.string.legal_privacy_b3),
        stringResource(R.string.legal_privacy_h4) to stringResource(R.string.legal_privacy_b4),
        stringResource(R.string.legal_privacy_h5) to stringResource(R.string.legal_privacy_b5),
    )

    @Composable
    fun termsOfServiceSections(): List<Pair<String, String>> = listOf(
        stringResource(R.string.legal_terms_h1) to stringResource(R.string.legal_terms_b1),
        stringResource(R.string.legal_terms_h2) to stringResource(R.string.legal_terms_b2),
        stringResource(R.string.legal_terms_h3) to stringResource(R.string.legal_terms_b3),
        stringResource(R.string.legal_terms_h4) to stringResource(R.string.legal_terms_b4),
    )

    @Composable
    fun openSourceLicenses(): List<Pair<String, String>> = listOf(
        stringResource(R.string.legal_lic_h1) to stringResource(R.string.legal_lic_b1),
        stringResource(R.string.legal_lic_h2) to stringResource(R.string.legal_lic_b2),
        stringResource(R.string.legal_lic_h3) to stringResource(R.string.legal_lic_b3),
        stringResource(R.string.legal_lic_h4) to stringResource(R.string.legal_lic_b4),
        stringResource(R.string.legal_lic_h5) to stringResource(R.string.legal_lic_b5),
    )
}
