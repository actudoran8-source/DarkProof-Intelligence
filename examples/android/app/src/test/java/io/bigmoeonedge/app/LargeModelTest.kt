package io.bigmoeonedge.app

import io.bigmoeonedge.app.ui.LargeModel
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LargeModelTest {
    @Test
    fun aSplitModelIsWeighedWithAllItsShards() {
        val dir = Files.createTempDirectory("lm").toFile()
        fun put(name: String, n: Int) = File(dir, name).apply { writeBytes(ByteArray(n)) }
        val first = put("Big-00001-of-00003.gguf", 10)
        put("Big-00002-of-00003.gguf", 20)
        put("Big-00003-of-00003.gguf", 30)
        put("Other-00001-of-00002.gguf", 1000)
        val single = put("Small.gguf", 7)
        assertEquals(60L, LargeModel.modelBytes(first))
        assertEquals(7L, LargeModel.modelBytes(single))
        dir.deleteRecursively()
    }

    @Test
    fun onlyAModelManyTimesTheMemoryIsLarge() {
        assertNull(LargeModel.of("", 15000))
        assertNull(LargeModel.of("/nope/x.gguf", 0))
        assertNull(LargeModel.of("/nope/x.gguf", 15000)) // missing file weighs 0
    }
}
