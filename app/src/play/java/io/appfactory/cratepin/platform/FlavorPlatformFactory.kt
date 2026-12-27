package io.appfactory.cratepin.platform

import android.content.Context

object FlavorPlatformFactory {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository =
        PlatformAccountAuthRepository(context.applicationContext)

    fun createCloudSyncRepository(context: Context): CloudSyncRepository =
        PlatformCloudSyncRepository(context.applicationContext)

    fun createVisionEngine(context: Context): VisionEngine = PlayMlKitVisionEngine()

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()

    fun createEntitlementRepository(context: Context): EntitlementRepository =
        PlatformEntitlementRepository(context.applicationContext)
}
