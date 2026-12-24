plugins { id("org.jetbrains.kotlin.jvm"); application }

repositories { mavenCentral() }

dependencies {
    api(project(":engine"))
    testImplementation(platform("org.junit:junit-bom:5.11.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin { jvmToolchain(21) }

tasks.test { useJUnitPlatform(); testLogging { events("passed", "skipped", "failed") } }

application { mainClass.set("com.hitandfut.producer.bridge.StdioMainKt") }
