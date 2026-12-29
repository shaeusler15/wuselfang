plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.github.shaeusler15.wuselfang"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.github.shaeusler15.wuselfang"
        minSdk = 26
        targetSdk = 35
        versionCode = 71
        versionName = "0.21.4"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        // Release-Key kommt aus CI-Secrets (siehe docs/RELEASING.md).
        // Ohne Umgebungsvariablen bleibt der Release-Build unsigniert.
        val releaseStoreFile = System.getenv("RELEASE_STORE_FILE")
        if (!releaseStoreFile.isNullOrBlank()) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = System.getenv("RELEASE_STORE_PASSWORD")
                keyAlias = "wuselfang"
                keyPassword = System.getenv("RELEASE_STORE_PASSWORD")
                storeType = "PKCS12"
            }
        }
    }

    testOptions {
        unitTests.all {
            // Socket-Integrationstests teilen sich sonst eine
            // JVM mit allen anderen Klassen; liegengebliebene
            // Threads/Sockets machten CI-Läufe flaky, obwohl
            // jede Klasse einzeln grün war (v0.18.6-Lauf
            // 51976295069). Frische JVM je Testklasse.
            it.forkEvery = 1
            it.maxParallelForks = 1
            it.testLogging {
                events("failed")
                exceptionFormat =
                    org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
                showStackTraces = true
            }
        }
    }

    lint {
        abortOnError = true
        checkDependencies = true
        sarifReport = true
        htmlReport = true
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }


    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
