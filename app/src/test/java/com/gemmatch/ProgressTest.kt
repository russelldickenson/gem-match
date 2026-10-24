package com.gemmatch

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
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
}
