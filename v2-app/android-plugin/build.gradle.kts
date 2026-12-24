// Android library (AAR) that Unity loads. Uses AGP 8.5.2 + Kotlin 2.0.21, which are the versions available in the local Gradle cache.
// It compiles the *same sources* as android-core (engine + bridge) so the tested code is exactly what ships.
buildscript {
    repositories { google(); mavenCentral() }
    dependencies {
        classpath("com.android.tools.build:gradle:8.5.2")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.0.21")
        classpath("com.google.devtools.ksp:symbol-processing-gradle-plugin:2.0.21-1.0.28")
    }
}
