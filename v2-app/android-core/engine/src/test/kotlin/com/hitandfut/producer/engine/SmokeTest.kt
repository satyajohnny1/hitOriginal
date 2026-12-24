package com.hitandfut.producer.engine

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SmokeTest { @Test fun versionIsSet() = assertEquals("0.1.0", EngineInfo.VERSION) }
