plugins {
    id("com.android.application") version "9.5.3" apply false
    // AGP 9 built-in Kotlin: no kotlin-android plugin;
    // the Compose plugin 2.5.0 aligns Kotlin to 2.5.0.
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
}
