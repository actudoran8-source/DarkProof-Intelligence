package io.bigmoeonedge.app

import io.bigmoeonedge.app.chat.ImageDetail
import io.bigmoeonedge.app.chat.ImageSizing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** DarkProof: how much of a photo the model reads, and the size a photo is sent at. */
class ImageDetailTest {
    @Test fun normalIsTheDefaultAndKeysRoundTrip() {
        assertEquals(ImageDetail.NORMAL, ImageDetail.DEFAULT)
        assertEquals(512, ImageDetail.DEFAULT.maxTokens)
        assertEquals(ImageDetail.NORMAL, ImageDetail.of(null))
        assertEquals(ImageDetail.NORMAL, ImageDetail.of("bogus"))
        for (d in ImageDetail.entries) assertEquals(d, ImageDetail.of(d.key))
        assertEquals(ImageDetail.FULL, ImageDetail.ofTokens(0))
        assertNull(ImageDetail.ofTokens(777))
    }

    @Test fun moreDetailMeansMoreTokensAndPixels() {
        val capped = ImageDetail.entries.filter { it.maxTokens > 0 }
        assertEquals(capped.sortedBy { it.maxTokens }, capped)
        assertEquals(capped.sortedBy { it.longSide }, capped)
        assertEquals(0, ImageDetail.FULL.longSide)
    }

    @Test fun aCameraPhotoIsSentAtTheLongSideAspectKept() {
        assertEquals(1024 to 768, ImageSizing.scaledSize(4096, 3072, 1024))
        assertEquals(576 to 768, ImageSizing.scaledSize(3072, 4096, 768))
        assertNull("already small", ImageSizing.scaledSize(800, 600, 1024))
        assertNull("as taken", ImageSizing.scaledSize(4096, 3072, 0))
        assertEquals(1536 to 1, ImageSizing.scaledSize(9000, 2, 1536))
    }

    @Test fun decodingSubsamplesWithoutGoingBelowTheTarget() {
        assertEquals(4, ImageSizing.sampleSize(4096, 3072, 1024))
        assertEquals(2, ImageSizing.sampleSize(4096, 3072, 1536))
        assertEquals(1, ImageSizing.sampleSize(800, 600, 1024))
        assertEquals(1, ImageSizing.sampleSize(4096, 3072, 0))
        for (side in listOf(768, 1024, 1536)) {
            val s = ImageSizing.sampleSize(4000, 3000, side)
            assertTrue(4000 / s >= side)
        }
    }
}
