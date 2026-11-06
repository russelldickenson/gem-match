package com.gemmatch

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.gemmatch.data.INTRO_GIFT
import com.gemmatch.data.ProgressRepository
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressTest {
    private fun repo(f: File) = ProgressRepository(PreferenceDataStoreFactory.create { f })

    @Test fun savedAndRestoredKeepingBestStars() = runBlocking {
        val f = File.createTempFile("progress", ".preferences_pb").also { it.delete(); it.deleteOnExit() }
        val r = repo(f)
        r.recordWin(1, 2, 2)
        r.recordWin(1, 1, 2) // replay never lowers the best
        val p = r.progress.first()
        assertEquals(2, p.starsFor(1))
        assertEquals(2, p.highestUnlocked)
    }

    private fun fresh() = repo(File.createTempFile("progress", ".preferences_pb").also { it.delete(); it.deleteOnExit() })

    @Test fun seenTipsArePersistedOnce() = runBlocking {
        val r = fresh()
        assertEquals(emptySet<String>(), r.progress.first().tipsSeen)
        r.markTipSeen("rocks")
        r.markTipSeen("rocks")
        r.markTipSeen("ice")
        assertEquals(setOf("rocks", "ice"), r.progress.first().tipsSeen)
    }

    @Test fun noBoostersUntilLevelTenIsWon() = runBlocking {
        val r = fresh()
        for (id in 1..9) assertEquals(null, r.recordWin(id, 3, id + 1))
        val p = r.progress.first()
        assertEquals(0, p.hammers)
        assertEquals(0, p.shuffles)
    }

    @Test fun levelTenGivesTheIntroGiftOnceThenOnePerNewLevel() = runBlocking {
        val r = fresh()
        val gift = r.recordWin(10, 2, 11)!!
        assertEquals(true, gift.intro)
        assertEquals(INTRO_GIFT, r.progress.first().hammers)
        assertEquals(null, r.recordWin(10, 3, 11)) // replay gives nothing
        assertEquals(1, r.recordWin(11, 1, 12)!!.hammers) // odd level: hammer
        assertEquals(1, r.recordWin(12, 1, 13)!!.shuffles) // even level: shuffle
        assertEquals(null, r.recordWin(11, 3, 12))
        val p = r.progress.first()
        assertEquals(INTRO_GIFT + 1, p.hammers)
        assertEquals(INTRO_GIFT + 1, p.shuffles)
    }
}
