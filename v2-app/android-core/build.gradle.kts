// Kotlin plugin is loaded via buildscript classpath so the build also works offline from the local Gradle cache.
buildscript {
    repositories { mavenCentral(); google() }
    dependencies { classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.2.21") }
}
