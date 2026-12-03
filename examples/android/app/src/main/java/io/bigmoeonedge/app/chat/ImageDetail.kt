package io.bigmoeonedge.app.chat

/**
 * DarkProof: how much of a photo the model reads. Two knobs move together: the engine's cap on
 * image tokens (`image-max-tokens`, each token prefilled like a prompt token, so on a phone's CPU
 * this is what sets the wait) and the size the app sends the photo at (a 4096 px camera photo is
 * megabytes on the wire and thousands of tokens at the projector's own cap). Pure, so it is tested
 * without Android; [ImageShrink] does the decoding and [ImageDetailPrefs] keeps the choice.
 */
enum class ImageDetail(
    val key: String,
    val label: String,
    /** The engine's `image-max-tokens`; 0 = the projector's own cap. */
    val maxTokens: Int,
    /** Longest side, in pixels, the app sends a photo at; 0 = as taken. */
    val longSide: Int,
    val help: String,
) {
    FAST("fast", "Fast", 256, 768, "About 256 image tokens, photos sent at 768 px. Quickest: a scene, an object, big text."),
    NORMAL("normal", "Normal", 512, 1024, "About 512 image tokens, photos sent at 1024 px. Scenes, labels, signs and most pages."),
    DETAILED("detailed", "Detailed", 1024, 1536, "About 1024 image tokens, photos sent at 1536 px. Small print and busy pages; about twice as slow as Normal."),
    FULL("full", "Full", 0, 0, "The model's own maximum and the photo as taken. A camera photo can take an hour or more on a phone."),
    ;

    companion object {
        val DEFAULT = NORMAL

        fun of(key: String?): ImageDetail = entries.firstOrNull { it.key == key } ?: DEFAULT

        /** The level whose engine cap this is (what another client may have set), or null. */
        fun ofTokens(tokens: Int): ImageDetail? = entries.firstOrNull { it.maxTokens == tokens }
    }
}

object ImageSizing {
    /**
     * The size an image of [w] x [h] is sent at so its longest side is at most [longSide], aspect
     * kept; null when it is sent as it is ([longSide] 0, or already that small).
     */
    fun scaledSize(w: Int, h: Int, longSide: Int): Pair<Int, Int>? {
        if (longSide <= 0 || w <= 0 || h <= 0) return null
        val long = maxOf(w, h)
        if (long <= longSide) return null
        val f = longSide.toDouble() / long
        return maxOf(1, Math.round(w * f).toInt()) to maxOf(1, Math.round(h * f).toInt())
    }

    /**
     * The decoder's power-of-two subsampling for that target: the largest that still leaves the
     * long side at [longSide] or more, so a 12 MP photo is never decoded whole into memory and the
     * final scale only ever shrinks.
     */
    fun sampleSize(w: Int, h: Int, longSide: Int): Int {
        if (longSide <= 0) return 1
        var s = 1
        while (maxOf(w, h) / (s * 2) >= longSide) s *= 2
        return s
    }
}
