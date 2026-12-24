package com.hitandfut.producer.engine

import java.io.File

object TestSupport {
    /** Gradle runs tests with the module dir as working dir: android-core/engine -> ../../content */
    val content: GameContent by lazy { GameContent.load(File(System.getProperty("user.dir"), "../../content").canonicalFile) }
}
