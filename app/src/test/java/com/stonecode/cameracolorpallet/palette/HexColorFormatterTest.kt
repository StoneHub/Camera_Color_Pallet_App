package com.stonecode.cameracolorpallet.palette

import org.junit.Assert.assertEquals
import org.junit.Test

class HexColorFormatterTest {
    @Test
    fun formatsBlackWithoutAlpha() {
        assertEquals("#000000", rgbIntToHex(0xFF000000.toInt()))
    }

    @Test
    fun formatsWhiteWithoutAlpha() {
        assertEquals("#FFFFFF", rgbIntToHex(0xFFFFFFFF.toInt()))
    }

    @Test
    fun ignoresAlphaChannel() {
        assertEquals("#336699", rgbIntToHex(0x12336699))
    }
}
