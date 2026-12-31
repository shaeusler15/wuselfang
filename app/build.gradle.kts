plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.github.shaeusler15.wuselfang"
    compileSdk = 37
    // Compose 1.13 (BOM 2026.12.00) and
    // activity-compose 1.13.1 require compiling
    // against SDK 37.1; targetSdk stays 35.
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "com.github.shaeusler15.wuselfang"
        minSdk = 26
        targetSdk = 35
        versionCode = 81
        versionName = "0.24.6"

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
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(composeBom)
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.core:core-ktx:1.20.0")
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

// Core coverage gate (v0.24.1 pipeline fix): the pure
// game logic in core/ is where regressions hurt most,
// so its line coverage from the unit tests must stay
// at or above 60%. UI/net/data are reported but not
// gated. The actual value is printed on every run so
// the floor can be raised once it is known in CI.
tasks.register("verifyCoreCoverage") {
    group = "verification"
    description =
        "Fails if core/ line coverage is below 60%."
    dependsOn("createDebugUnitTestCoverageReport")
    val report = layout.buildDirectory.file(
        "reports/coverage/test/debug/report.xml"
    )
    inputs.file(report)
    doLast {
        val file = report.get().asFile
        check(file.isFile) {
            "Coverage report missing: $file"
        }
        val factory =
            javax.xml.parsers.DocumentBuilderFactory
                .newInstance()
        // JaCoCo XML carries a DOCTYPE; never fetch
        // the external DTD (offline, no XXE).
        factory.setFeature(
            "http://apache.org/xml/features/" +
                "nonvalidating/load-external-dtd",
            false
        )
        factory.isExpandEntityReferences = false
        val doc = factory.newDocumentBuilder()
            .parse(file)
        val packages =
            doc.getElementsByTagName("package")
        var missed = 0L
        var covered = 0L
        for (i in 0 until packages.length) {
            val pkg = packages.item(i)
                as org.w3c.dom.Element
            if (pkg.getAttribute("name") !=
                "com/github/shaeusler15/" +
                "wuselfang/core"
            ) {
                continue
            }
            val counters = pkg.childNodes
            for (j in 0 until counters.length) {
                val node = counters.item(j)
                if (node !is org.w3c.dom.Element ||
                    node.tagName != "counter" ||
                    node.getAttribute("type") != "LINE"
                ) {
                    continue
                }
                missed += node.getAttribute("missed")
                    .toLong()
                covered += node.getAttribute("covered")
                    .toLong()
            }
        }
        val total = missed + covered
        check(total > 0) {
            "No core/ lines in coverage report"
        }
        val percent = covered * 100.0 / total
        println(
            "core/ line coverage: " +
                "%.1f%% (%d/%d lines, gate 60%%)"
                    .format(percent, covered, total)
        )
        check(percent >= 60.0) {
            "core/ line coverage %.1f%% is below " +
                "the 60%% gate".format(percent)
        }
    }
}
