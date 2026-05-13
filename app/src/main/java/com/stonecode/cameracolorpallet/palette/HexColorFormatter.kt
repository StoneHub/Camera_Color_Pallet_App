package com.stonecode.cameracolorpallet.palette

fun rgbIntToHex(rgb: Int): String = "#%06X".format(0xFFFFFF and rgb)
