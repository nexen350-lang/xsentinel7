plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.quantum_prof.vtscansuite"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.quantum_prof.vtscansuite"
        minSdk = 30
        targetSdk = 36
        val ciRunNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()
        versionCode = if (ciRunNumber != null) 7 + ciRunNumber else 8
        versionName = if (ciRunNumber != null) "3.1.$ciRunNumber" else "3.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            val envStorePath = System.getenv("SIGNING_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }
            val envStoreFile = envStorePath?.let { file(it) }?.takeIf { it.exists() }
            val backupStoreFile = file("sentinel-backup-release.p12")

            if (envStoreFile != null) {
                storeFile = envStoreFile
                System.getenv("SIGNING_STORE_TYPE")?.takeIf { it.isNotBlank() }?.let { storeType = it }
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
            } else if (backupStoreFile.exists()) {
                storeFile = backupStoreFile
                storeType = "PKCS12"
                storePassword = System.getenv("BACKUP_KEYSTORE_PASSWORD") ?: "SentinelRelease2026"
                keyAlias = System.getenv("BACKUP_KEY_ALIAS") ?: "sentinel"
                keyPassword = System.getenv("BACKUP_KEY_PASSWORD") ?: "SentinelRelease2026"
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            vcsInfo {
                // F-Droid baut den getaggten Commit und vergleicht das Ergebnis mit der
                // veroeffentlichten APK. Der eingebettete Commit-Hash wuerde dabei immer
                // abweichen, also wird er nicht in die APK geschrieben.
                include = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        // Wird für BuildConfig.DEBUG gebraucht (HTTP-Logging nur im Debug-Build).
        buildConfig = true
    }

    lint {
        // Existing lint findings are recorded in the baseline so CI only fails on new issues.
        baseline = file("lint-baseline.xml")
    }

    dependenciesInfo {
        // Deaktiviert die Metadaten für Abhängigkeiten in der APK
        includeInApk = false
        // Deaktiviert die Metadaten für Abhängigkeiten im App Bundle (AAB)
        includeInBundle = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
        // Opt-in auf das künftige Standardverhalten (Annotation gilt für Param + Feld), KT-73255
        freeCompilerArgs.add("-Xannotation-default-target=param-property")
    }
}


dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    val composeBom = platform("androidx.compose:compose-bom:2025.09.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    // Core Compose libraries
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Integration with Activities
    implementation("androidx.activity:activity-compose:1.13.0")

    // Tooling support (debug)
    debugImplementation("androidx.compose.ui:ui-tooling")

    // ... other dependencies
    implementation("com.squareup.retrofit2:converter-kotlinx-serialization:2.11.0") // Hauptversion muss zu Retrofit passen

    implementation("androidx.datastore:datastore-preferences:1.2.1")
    // Falls du zusätzlich Proto DataStore nutzt:
    implementation("androidx.datastore:datastore:1.2.1")
}