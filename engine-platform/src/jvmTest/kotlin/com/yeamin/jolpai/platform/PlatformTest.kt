package com.yeamin.jolpai.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformTest {
    @Test fun codePointsMatchJava() {
        for (s in listOf("abc", "অংক", "😀👍🏽", "a😀b")) {
            var i = 0
            while (i < s.length) {
                assertEquals(s.codePointAt(i), s.codePointAt(i))
                assertEquals(Character.codePointAt(s, i), (s as CharSequence).codePointAt(i))
                assertEquals(Character.charCount(Character.codePointAt(s, i)), charCount((s as CharSequence).codePointAt(i)))
                i += charCount((s as CharSequence).codePointAt(i))
            }
        }
    }

    @Test fun bitFlags() {
        val f = BitFlags(200)
        f.set(0); f.set(63); f.set(64); f.set(199)
        for (i in 0 until 200) assertEquals(i in setOf(0, 63, 64, 199), f[i])
    }

    @Test fun littleEndian() {
        val bytes = java.nio.ByteBuffer.allocate(8).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(-123456).putFloat(3.25f).array()
        val r = LittleEndianReader(bytes)
        assertEquals(-123456, r.int())
        assertEquals(3.25f, r.float())
        assertEquals(8, r.position)
    }

    @Test fun lockIsReentrant() {
        val lock = EngineLock()
        assertEquals(2, lock.withLock { lock.withLock { 2 } })
    }

    @Test fun missingResource() {
        assertFalse(readResourceBytes("/no/such/file") != null)
        assertTrue(currentTimeMillis() > 0)
    }
}

class LruCacheTest {
    @Test fun keepsMostRecentlyUsed() {
        val c = LruCache<String, Int>(2)
        c["a"] = 1
        c["b"] = 2
        assertEquals(1, c["a"]) // a is now the most recent
        c["c"] = 3 // drops b
        assertEquals(null, c["b"])
        assertEquals(1, c["a"])
        assertEquals(3, c["c"])
        assertEquals(2, c.size)
        assertEquals(3, c.getOrPut("c") { 9 })
        assertEquals(9, c.getOrPut("d") { 9 })
        assertEquals(null, c["a"])
    }
}

class FilesTest {
    @Test fun writeAppendRead() {
        val dir = java.nio.file.Files.createTempDirectory("jolpai").toFile()
        val path = java.io.File(dir, "f.txt").path
        assertTrue(writeFile(path, "আমি\n"))
        assertTrue(appendToFile(path, "তুমি\n"))
        assertEquals("আমি\nতুমি\n", readFileBytes(path)!!.decodeToString())
        assertTrue(writeFile(path, "x"))
        assertEquals("x", readFileBytes(path)!!.decodeToString())
        assertEquals(null, readFileBytes(java.io.File(dir, "missing").path))
        dir.deleteRecursively()
    }
}
