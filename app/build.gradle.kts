import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.aboutLibraries)
}

android {
    namespace = "westgerani.kestgmrany.sugarandsalt"
    ndkVersion = "30.0.16248370"
    compileSdk {
    version = release(37) {
        minorApiLevel = 2
    }
}

    defaultConfig {
        applicationId = "westgerani.kestgmrany.sugarandsalt"
        minSdk = 33
        targetSdk = 37
        versionCode = 2
        versionName = "1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    }

    signingConfigs {
        create("release") {
            // Secrets come from the GitHub Actions environment; local builds can point
            // RELEASE_KEYSTORE_PATH at the checked out (gitignored) jks.
            val keystore = System.getenv("RELEASE_KEYSTORE_PATH") ?: file("../sugarandsalt.jks").absolutePath
            val keystoreFile = file(keystore)
            if (keystoreFile.exists()) {
                storeFile = keystoreFile
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS") ?: "sugarandsalt"
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    // One APK per ABI plus a universal one. The ONNX Runtime native libraries alone are
    // 26-45 MB each, so a single fat APK would be ~110 MB. The split APKs keep just one ABI's
    // libraries; the universal APK is what gets published as the unsigned build.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64")
            isUniversalApk = true
        }
    }

    packaging {
        jniLibs {
            // The universal APK would otherwise pick up x86 libraries from the ONNX Runtime AAR;
            // x86 devices are effectively gone, so keep the APK to the three supported ABIs.
            excludes += "lib/x86/**"
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            optimization {
                enable = true
                keepRules {
                    includeDefault = true
                }
            }
        }
        // Same as release but left unsigned, for people who want to sign it themselves.
        create("unsigned") {
            initWith(getByName("release"))
            signingConfig = null
            matchingFallbacks += listOf("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlin {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_21
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        noCompress.add("onnx")
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "4.4.5"
        }
    }
}

aboutLibraries {
    export {
        outputFile = file("src/main/assets/aboutlibraries.json")
        prettyPrint = true
    }
}

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn("exportLibraryDefinitions")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigationevent)

    implementation(libs.miuix.ui.android)
    implementation(libs.miuix.preference.android)
    implementation(libs.miuix.icons.symbol.android)
    implementation(libs.miuix.blur.android)
    implementation(libs.miuix.squircle.android)
    implementation(libs.miuix.nav.android)
    implementation(libs.miuix.glass.android)
    implementation(libs.miuix.material.android)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.datastore)

    implementation(libs.onnxruntime.android)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    
    implementation(libs.aboutlibraries.core)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}