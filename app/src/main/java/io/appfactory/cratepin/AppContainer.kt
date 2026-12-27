package io.appfactory.cratepin

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import io.appfactory.cratepin.data.local.CratePinDatabase
import io.appfactory.cratepin.data.preferences.UserPreferencesRepository
import io.appfactory.cratepin.data.repository.CratePinRepository
import io.appfactory.cratepin.platform.AccountAuthRepository
import io.appfactory.cratepin.platform.CloudSyncRepository
import io.appfactory.cratepin.platform.EntitlementRepository
import io.appfactory.cratepin.platform.FlavorPlatformFactory
import io.appfactory.cratepin.platform.InAppReviewHelper
import io.appfactory.cratepin.platform.LocalPreviewEntitlementRepository
import io.appfactory.cratepin.platform.VisionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

// Optional dependency overrides are exposed with defaults for isolated Robolectric & JVM tests.
@Suppress("LongParameterList")
class AppContainer(
    context: Context,
    prefsDataStore: DataStore<Preferences>? = null,
    entitlementDataStore: DataStore<Preferences>? = null,
    databaseOverride: CratePinDatabase? = null,
    photosDirOverride: File? = null,
    accountAuthRepositoryOverride: AccountAuthRepository? = null,
    cloudSyncRepositoryOverride: CloudSyncRepository? = null,
    entitlementScope: CoroutineScope? = null,
) {
    private val appContext = context.applicationContext

    val photosDir: File = photosDirOverride ?: File(appContext.filesDir, "photos").apply { mkdirs() }
    val database: CratePinDatabase = databaseOverride ?: CratePinDatabase.build(appContext)
    val repository: CratePinRepository = CratePinRepository(database, photosDir)
    val preferencesRepository: UserPreferencesRepository =
        prefsDataStore?.let { UserPreferencesRepository(it) } ?: UserPreferencesRepository(appContext)
    val entitlementRepository: EntitlementRepository =
        entitlementDataStore?.let { ds ->
            LocalPreviewEntitlementRepository(
                dataStore = ds,
                scope = entitlementScope ?: CoroutineScope(SupervisorJob() + Dispatchers.IO),
            )
        } ?: FlavorPlatformFactory.createEntitlementRepository(appContext)
    val accountAuthRepository: AccountAuthRepository =
        accountAuthRepositoryOverride ?: FlavorPlatformFactory.createAccountAuthRepository(appContext)
    val cloudSyncRepository: CloudSyncRepository =
        cloudSyncRepositoryOverride ?: FlavorPlatformFactory.createCloudSyncRepository(appContext)
    val visionEngine: VisionEngine by lazy { FlavorPlatformFactory.createVisionEngine(appContext) }
    val inAppReviewHelper: InAppReviewHelper = FlavorPlatformFactory.createInAppReviewHelper()
}
