plugins { id("org.jetbrains.kotlin.jvm") }

group = "com.hitandfut.producer"
version = "0.1.0"

repositories { mavenCentral() }

dependencies {
    testImplementation(platform("org.junit:junit-bom:5.11.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin { jvmToolchain(21) }

tasks.test {
    useJUnitPlatform()
    jvmArgs("-Xmx1g")
    testLogging { events("passed", "skipped", "failed"); showStandardStreams = false }
}
