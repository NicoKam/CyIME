package com.kingzcheung.xime.platform

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [25], application = Application::class)
class AndroidCompatTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    private val clipboard get() = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

    @Test fun readingTheSameCopyDoesNotRefreshItsExpiryOrHistoryKey() {
        val first = ClipData.newPlainText("API25 private copy", "same secret")
        val stamp = AndroidCompat.clipboardTimestamp(clipboard, first, newCopy = true)
        val reread = ClipData.newPlainText("API25 private copy", "same secret")
        assertEquals(stamp, AndroidCompat.clipboardTimestamp(clipboard, reread))
        val changed = ClipData.newPlainText("API25 private copy", "new secret")
        assertEquals(0L, AndroidCompat.clipboardTimestamp(clipboard, changed))
        assertTrue(AndroidCompat.clipboardTimestamp(clipboard, changed, newCopy = true) > stamp)
    }

    @Test fun aKnownSyncedWriteHasOneTimeAndClearingDoesNotMakeANewReadableCopy() {
        clipboard.setPrimaryClip(ClipData.newPlainText("API25 received copy", "synced value"))
        assertEquals(0L, AndroidCompat.clipboardTimestamp(clipboard))
        val stamp = AndroidCompat.clipboardTimestamp(clipboard, newCopy = true)
        assertTrue(stamp > 0)
        assertEquals(stamp, AndroidCompat.clipboardTimestamp(clipboard))
        AndroidCompat.clearClipboard(clipboard)
        assertEquals(0L, AndroidCompat.clipboardTimestamp(clipboard))
        assertEquals("", clipboard.primaryClip!!.getItemAt(0).text.toString())
    }

    @Test fun clearingAnExpiredCopyLeavesNoTextToPaste() {
        clipboard.setPrimaryClip(ClipData.newPlainText("expired", "123456"))
        AndroidCompat.clearClipboard(clipboard)
        assertEquals("", clipboard.primaryClip!!.getItemAt(0).text.toString())
    }

    @Test fun disabledSystemAnimationsAreRespectedOnApi25() {
        Settings.Global.putFloat(app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        assertFalse(AndroidCompat.animatorsEnabled(app))
        Settings.Global.putFloat(app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        assertTrue(AndroidCompat.animatorsEnabled(app))
    }
}
