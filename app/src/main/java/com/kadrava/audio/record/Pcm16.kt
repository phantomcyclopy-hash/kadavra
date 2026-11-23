package com.kadrava.audio.record

/** 16-bit samples to little-endian bytes (the PCM cache format). Returns the number of bytes written to [dst]. */
fun shortsToLittleEndian(src: ShortArray, off: Int, n: Int, dst: ByteArray): Int {
    var o = 0
    for (i in 0 until n) {
        val v = src[off + i].toInt()
        dst[o++] = (v and 0xFF).toByte()
        dst[o++] = ((v shr 8) and 0xFF).toByte()
    }
    return o
}

/** Float samples (-1..1, clipped) to 16-bit little-endian bytes, the PCM cache format. Returns the bytes written to [dst]. */
fun floatsToPcm16LittleEndian(src: FloatArray, off: Int, n: Int, dst: ByteArray): Int {
    var o = 0
    for (i in 0 until n) {
        val x = src[off + i]
        val v = Math.round((if (x > 1f) 1f else if (x < -1f) -1f else x) * 32767f)
        dst[o++] = (v and 0xFF).toByte()
        dst[o++] = ((v shr 8) and 0xFF).toByte()
    }
    return o
}
