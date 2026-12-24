plugins { id("org.jetbrains.kotlin.jvm"); application }

repositories { mavenCentral() }

dependencies { implementation(project(":engine")) }

kotlin { jvmToolchain(21) }

application { mainClass.set("com.hitandfut.producer.sim.MainKt") }
