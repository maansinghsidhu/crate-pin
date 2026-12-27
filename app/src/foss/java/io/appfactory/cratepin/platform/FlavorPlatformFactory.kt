package io.appfactory.cratepin.platform

import android.content.Context

object FlavorPlatformFactory {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository = PlatformAccountAuthRepository()

    fun createCloudSyncRepository(context: Context): CloudSyncRepository = PlatformCloudSyncRepository()

    fun createVisionEngine(context: Context): VisionEngine = FossVisionEngine(context.applicationContext)

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()

    fun createEntitlementRepository(context: Context): EntitlementRepository =
        LocalPreviewEntitlementRepository(context.applicationContext)
}
