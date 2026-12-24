plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }

repositories { google(); mavenCentral() }

android {
    namespace = "com.hitandfut.producer.hubdemo"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.hitandfut.producer.hubdemo"; minSdk = 26; targetSdk = 34
        // CI passes -PversionName=<tag without v> -PversionCode=<run number>; local builds default to 0.1 / 1
        versionCode = (project.findProperty("versionCode") as String?)?.toInt() ?: 1
        versionName = (project.findProperty("versionName") as String?) ?: "0.1"
    }
    // Release signing comes from the environment (GitHub secrets). Without it only the debug build is installable.
    val keystorePath: String? = System.getenv("ANDROID_KEYSTORE_PATH")
    signingConfigs {
        if (keystorePath != null) create("release") {
            storeFile = file(keystorePath); storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD"); keyAlias = System.getenv("ANDROID_KEY_ALIAS"); keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildTypes { release { isMinifyEnabled = false; if (keystorePath != null) signingConfig = signingConfigs.getByName("release") } }
}

dependencies {
    implementation(project(":plugin"))
    implementation(project(":hub"))
}
