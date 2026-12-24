plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }

repositories { google(); mavenCentral() }

android {
    namespace = "com.hitandfut.producer.hubdemo"
    compileSdk = 36
    defaultConfig { applicationId = "com.hitandfut.producer.hubdemo"; minSdk = 26; targetSdk = 34; versionCode = 1; versionName = "0.1" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildTypes { release { isMinifyEnabled = false } }
}

dependencies {
    implementation(project(":plugin"))
    implementation(project(":hub"))
}
