plugins { id("com.android.library"); id("org.jetbrains.kotlin.android") }

repositories { google(); mavenCentral() }

android {
    namespace = "com.hitandfut.producer.plugin"
    compileSdk = 34
    defaultConfig { minSdk = 26; consumerProguardFiles("consumer-rules.pro") }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    sourceSets["main"].java.srcDirs("../../android-core/engine/src/main/kotlin", "../../android-core/bridge/src/main/kotlin", "../../android-core/hubmodel/src/main/kotlin")
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/content-assets"))
    buildTypes { release { isMinifyEnabled = false } }
}

// Ship the game content (tiers, crew, theatres …) inside the AAR as assets/content/*.json
val copyContent = tasks.register<Copy>("copyContent") {
    from("../../content"); into(layout.buildDirectory.dir("generated/content-assets/content")); include("*.json")
}
tasks.named("preBuild") { dependsOn(copyContent) }
