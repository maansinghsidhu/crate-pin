import com.diffplug.spotless.LineEnding
import java.time.Duration
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.detekt)
    alias(libs.plugins.spotless)
}

android {
    namespace = "io.appfactory.cratepin"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.appfactory.cratepin"
        minSdk = 26
        targetSdk = 36
        versionCode = 10001
        versionName = "1.0.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "BILLING_ENABLED", "false")
    }

    // Reproducible F-Droid builds: omit encrypted Google dependency block
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    androidResources {
        noCompress += listOf("traineddata")
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("foss") {
            dimension = "distribution"
        }
        create("play") {
            dimension = "distribution"
            applicationId = "com.cratepin"
            buildConfigField("boolean", "BILLING_ENABLED", "true")
            val webClientId = (project.findProperty("GOOGLE_WEB_CLIENT_ID") as String?) ?: ""
            buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$webClientId\"")
            val tenantId =
                (project.findProperty("FIREBASE_TENANT_ID") as String?)
                    ?: (project.findProperty("FIREBASE_AUTH_TENANT_ID") as String?)
                    ?: "crate-pin-y00ly"
            buildConfigField("String", "FIREBASE_TENANT_ID", "\"$tenantId\"")
            buildConfigField("String", "FIREBASE_AUTH_TENANT_ID", "\"$tenantId\"")
            val databaseId = (project.findProperty("FIRESTORE_DATABASE_ID") as String?) ?: "crate-pin"
            buildConfigField("String", "FIRESTORE_DATABASE_ID", "\"$databaseId\"")
        }
    }

    val keystorePropsFile = rootProject.file("keystore.properties")
    val envKeystorePath = System.getenv("PLAY_KEYSTORE_PATH")
    val resolvedEnvKeystore =
        envKeystorePath
            ?.takeIf { it.isNotBlank() }
            ?.let { path -> listOf(rootProject.file(path), file(path)).firstOrNull { it.exists() } }
    signingConfigs {
        if (keystorePropsFile.exists()) {
            val props = Properties().apply { keystorePropsFile.inputStream().use { load(it) } }
            create("release") {
                val propPath = props.getProperty("storeFile")
                val resolvedPropFile = rootProject.file(propPath)
                storeFile = if (resolvedPropFile.exists()) resolvedPropFile else file(propPath)
                storePassword = props.getProperty("storePassword")
                keyAlias = props.getProperty("keyAlias")
                keyPassword = props.getProperty("keyPassword")
            }
        } else if (resolvedEnvKeystore != null) {
            create("release") {
                storeFile = resolvedEnvKeystore
                storePassword = System.getenv("PLAY_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("PLAY_KEY_ALIAS")
                keyPassword = System.getenv("PLAY_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            ndk {
                debugSymbolLevel = "FULL"
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (signingConfigs.findByName("release") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
            all { testTask ->
                testTask.maxHeapSize = "2048m"
                testTask.forkEvery = 3L
                testTask.jvmArgs("-XX:+UseG1GC")
                testTask.timeout.set(Duration.ofMinutes(8))
                testTask.testLogging {
                    events("started", "failed")
                }
                System.getenv("ROBOLECTRIC_DEPENDENCY_REPO_URL")?.takeIf { url -> url.isNotBlank() }?.let { url ->
                    testTask.systemProperty("robolectric.dependency.repo.url", url)
                }
            }
        }
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkReleaseBuilds = false
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

spotless {
    lineEndings = LineEnding.UNIX
    kotlin {
        target("src/**/*.kt")
        ktlint("1.4.1").editorConfigOverride(
            mapOf(
                "ktlint_function_naming_ignore_when_annotated_with" to "Composable",
                "max_line_length" to "120",
            ),
        )
    }
    kotlinGradle {
        target("*.gradle.kts")
        ktlint("1.4.1")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.window.size)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.exifinterface)
    implementation(libs.zxing.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    // FOSS: 100% open-source Apache-2.0 Tesseract OCR + ZXing (zero Google/Firebase blobs)
    "fossImplementation"(libs.tesseract4android)

    // Play: Bundled ML Kit OCR & Barcode + Credential Manager + Firebase Auth + Tenant Firestore + Billing v8
    "playImplementation"(libs.mlkit.text.recognition)
    "playImplementation"(libs.mlkit.barcode.scanning)
    "playImplementation"(libs.guava.android)
    "playImplementation"(libs.androidx.credentials)
    "playImplementation"(libs.androidx.credentials.play.services.auth)
    "playImplementation"(libs.google.identity.googleid)
    "playImplementation"(platform(libs.firebase.bom))
    "playImplementation"(libs.firebase.auth)
    "playImplementation"(libs.firebase.firestore)
    "playImplementation"(libs.kotlinx.coroutines.play.services)
    "playImplementation"(libs.play.billing.ktx)
    "playImplementation"("com.google.android.play:review-ktx:2.0.2")

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.room.testing)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
}

val requestedTasks = gradle.startParameter.taskNames
val wantsPlayPlugins =
    requestedTasks.isEmpty() ||
        requestedTasks.any {
            it.contains("Play", ignoreCase = true) ||
                it.equals("check", ignoreCase = true) ||
                it.equals("build", ignoreCase = true)
        }
if (file("src/play/google-services.json").exists() && wantsPlayPlugins) {
    apply(plugin = "com.google.gms.google-services")
}

// Prevent parallel KSP + Room schema export races and dual Robolectric JVM thrashing
tasks.matching { it.name.startsWith("kspPlay") }.configureEach {
    mustRunAfter(tasks.matching { it.name.startsWith("kspFoss") })
}
tasks.matching { it.name == "testPlayDebugUnitTest" }.configureEach {
    mustRunAfter(tasks.matching { it.name == "testFossDebugUnitTest" })
}

// Ensure FOSS tasks never accidentally trigger Google Services tasks
tasks
    .matching {
        it.name.contains("Foss", ignoreCase = true) &&
            (
                it.name.contains("GoogleServices", ignoreCase = true) ||
                    it.name.contains("Crashlytics", ignoreCase = true)
            )
    }.configureEach {
        enabled = false
    }

// Aggregate dual-flavor debug unit tests for standard `testDebugUnitTest` release gates
if (tasks.findByName("testDebugUnitTest") == null) {
    tasks.register("testDebugUnitTest") {
        group = "verification"
        description = "Runs unit tests for both fossDebug and playDebug variants."
        dependsOn("testFossDebugUnitTest", "testPlayDebugUnitTest")
    }
}
