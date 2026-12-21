package com.yeamin.jolpai.desktop

import com.yeamin.jolpai.suggest.Language
import com.yeamin.jolpai.suggest.LearnedBigram
import com.yeamin.jolpai.suggest.LearnedWord
import com.yeamin.jolpai.suggest.PersonalWord
import org.junit.AfterClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File
import java.nio.file.Files

class MacEngineTest {

    companion object {
        private lateinit var dir: File
        private lateinit var engine: MacEngine

        // On the JVM the data comes from the engines' resources; the folder is only used on the Mac.
        @BeforeClass @JvmStatic fun loadOnce() {
            dir = Files.createTempDirectory("jolpai-mac").toFile()
            engine = MacEngine(dir.path, File(dir, "learned.tsv").path)
            engine.load()
        }

        @AfterClass @JvmStatic fun cleanUp() {
            dir.deleteRecursively()
        }
    }

    @Test fun avroGivesDictionaryWords() {
        assertTrue(engine.isReady)
        val r = engine.avro("ami", "")
        assertEquals("আমি", r.selectedText)
        assertTrue(r.candidates.size > 1)
        assertEquals("বাংলা", engine.avro("bangla", "").selectedText)
    }

    @Test fun avroWorksBeforeLoading() {
        val fresh = MacEngine(dir.path, null)
        assertFalse(fresh.isReady)
        assertEquals("আমি", fresh.avro("ami", "").selectedText)
        assertEquals("আমি", fresh.avroPhonetic("ami"))
    }

    @Test fun pickedWordComesFirstAndIsSaved() {
        val file = File(dir, "picks.tsv")
        val e = MacEngine(dir.path, file.path)
        e.load()
        val choices = e.avro("kotha", "").candidates
        val other = choices.first { it != choices[0] }
        e.commitAvro("kotha", other, "আমি ")
        assertEquals(other, e.avro("kotha", "").selectedText)

        // A new start (the next login) remembers it.
        val again = MacEngine(dir.path, file.path)
        again.load()
        assertEquals(other, again.avro("kotha", "").selectedText)

        again.forgetLearned()
        val cleared = MacEngine(dir.path, file.path)
        cleared.load()
        assertEquals(choices[0], cleared.avro("kotha", "").selectedText)
    }

    @Test fun learningCanBeTurnedOff() {
        val file = File(dir, "off.tsv")
        val e = MacEngine(dir.path, file.path)
        e.load()
        e.learning = false
        val choices = e.avro("kotha", "").candidates
        e.commitAvro("kotha", choices.last(), "")
        assertEquals(choices[0], e.avro("kotha", "").selectedText)
        assertFalse(file.exists() && file.length() > 0)
    }

    @Test fun worksWithoutTheModel() {
        val e = MacEngine(dir.path, null)
        e.load()
        e.useModel = false
        assertEquals("আমি", e.avro("ami", "").selectedText)
    }

    @Test fun bijoyChart() {
        val keys = engine.bijoyKeys()
        assertEquals("ক", keys["j"])
        assertEquals("খ", keys["J"])
        assertEquals("০", keys["0"])
    }

    @Test fun nextWordsComeFromTheSentence() {
        assertTrue(engine.nextWords("আমি ", 3).isNotEmpty())
    }

    @Test fun bijoyKeys() {
        engine.bijoyReset()
        assertEquals("ক", engine.bijoy("", "j")!!.insert)
        assertNull(engine.bijoy("", " "))
        val edit = engine.bijoy("্", "f")!!
        assertEquals(1, edit.deleteBefore)
        assertEquals("আ", edit.insert)
    }
}

class FileHistoryStoreTest {
    private val dir = Files.createTempDirectory("jolpai-store").toFile()
    private val path = File(dir, "learned.tsv").path

    @Test fun roundTrip() {
        val s = FileHistoryStore(path)
        s.saveWord(LearnedWord(Language.BANGLA, "আমি", 1, 10, 1f))
        s.saveWord(LearnedWord(Language.BANGLA, "আমি", 2, 20, 2f)) // the later line wins
        s.saveBigram(LearnedBigram(Language.BANGLA, "আমি", "ভাত", 1, 20, 1f))
        s.saveSelection("ami", "আমি")
        s.saveSelection("tumi", "তুমি")
        s.deleteSelection("tumi")
        s.savePersonal(PersonalWord(Language.BANGLA, "জলপাই"), present = true)
        s.saveSelection("bad\tvalue", "x") // can't be stored: skipped

        val snap = FileHistoryStore(path).loadSnapshot()
        assertEquals(listOf(LearnedWord(Language.BANGLA, "আমি", 2, 20, 2f)), snap.words)
        assertEquals(1, snap.bigrams.size)
        assertEquals(mapOf("ami" to "আমি"), snap.selections)
        assertEquals(listOf(PersonalWord(Language.BANGLA, "জলপাই")), snap.personal)
    }

    @Test fun forgetAndClear() {
        val s = FileHistoryStore(path)
        s.saveWord(LearnedWord(Language.BANGLA, "ভাত", 1, 10, 1f))
        s.saveBigram(LearnedBigram(Language.BANGLA, "আমি", "ভাত", 1, 10, 1f))
        s.deleteLearned(Language.BANGLA, "ভাত")
        val snap = FileHistoryStore(path).loadSnapshot()
        assertTrue(snap.words.isEmpty())
        assertTrue(snap.bigrams.isEmpty())

        s.saveWord(LearnedWord(Language.BANGLA, "মাছ", 1, 10, 1f))
        s.savePersonal(PersonalWord(Language.BANGLA, "জলপাই"), present = true)
        s.clearLearned()
        val after = FileHistoryStore(path).loadSnapshot()
        assertTrue(after.words.isEmpty())
        assertEquals(1, after.personal.size) // personal words are kept
    }

    @Test fun compactsAnOverlongFile() {
        val s = FileHistoryStore(path)
        repeat(3000) { s.saveWord(LearnedWord(Language.BANGLA, "আমি", it + 1, it.toLong(), 1f)) }
        val snap = FileHistoryStore(path).loadSnapshot()
        assertEquals(3000, snap.words.single().count)
        assertEquals(1, File(path).readLines().size)
        assertNotNull(FileHistoryStore(path).loadSnapshot().words.singleOrNull())
    }
}
