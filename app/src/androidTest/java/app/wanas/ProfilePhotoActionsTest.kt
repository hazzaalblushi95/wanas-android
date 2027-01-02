package app.wanas

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import app.wanas.data.ProfilePhotoActions
import app.wanas.ui.ProfilePhotoDialog
import app.wanas.ui.WanasDirection
import app.wanas.ui.WanasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** بند ٨١ — إجراءات صورة الملف: العنوان، «انشر كمنشور»، عنوان المنشور، و«اخفيه من ملفي». */
class ProfilePhotoActionsTest {

    @get:Rule
    val rule = createComposeRule()

    private val tag = "WanasPhotoAct"

    @Test
    fun theTitlesAndTheLimitsMatchReactNative() {
        val avatarTitle = ProfilePhotoActions.title("avatar")
        val coverTitle = ProfilePhotoActions.title("cover")
        val otherKind = ProfilePhotoActions.kindOf("something")
        val avatarShape = ProfilePhotoActions.shape("avatar")
        val coverShape = ProfilePhotoActions.shape("cover")
        val max = ProfilePhotoActions.CAPTION_MAX
        val long = "ع".repeat(200)
        val clamped = ProfilePhotoActions.clampCaption(long).length
        val blank = ProfilePhotoActions.caption("   ")
        val trimmed = ProfilePhotoActions.caption("  عنوان  ")
        val hideOff = ProfilePhotoActions.hideRowVisible(false)
        val hideOn = ProfilePhotoActions.hideRowVisible(true)
        val savingOff = ProfilePhotoActions.confirmEnabled(false)
        val savingOn = ProfilePhotoActions.confirmEnabled(true)
        val ok = avatarTitle == "صورتك الشخصية الجديدة" && coverTitle == "صورة الغلاف الجديدة" &&
            otherKind == "avatar" && avatarShape == "circle" && coverShape == "cover" &&
            max == 120 && clamped == 120 && blank == null && trimmed == "عنوان" &&
            !hideOff && hideOn && savingOff && !savingOn
        Log.i(
            tag,
            "PHOTOACT_RULES ok=$ok avatar='$avatarTitle' cover='$coverTitle' max=$max clamped=$clamped shape=$avatarShape/$coverShape hide_off=$hideOff hide_on=$hideOn saving_off=$savingOff",
        )
        assertEquals("صورتك الشخصية الجديدة", avatarTitle)
        assertEquals("صورة الغلاف الجديدة", coverTitle)
        assertEquals("avatar", otherKind)
        assertEquals("circle", avatarShape)
        assertEquals(120, max)
        assertEquals(120, clamped)
        assertNull(blank)
        assertEquals("عنوان", trimmed)
        assertTrue(ok)
    }

    @Test
    fun theServerCallCarriesTheSameFieldsAsReactNative() {
        val withPost = ProfilePhotoActions.payload(
            kind = "cover",
            path = "uid/profile-1.jpg",
            media = "uid/profile-2.jpg",
            caption = "  عنوان المنشور  ",
            asPost = true,
            hideProfile = true,
        )
        val withoutPost = ProfilePhotoActions.payload(
            kind = "avatar",
            path = "uid/profile-3.jpg",
            media = null,
            caption = "   ",
            asPost = false,
            hideProfile = true,
        )
        val ok = withPost["p_kind"] == "cover" &&
            withPost["p_path"] == "uid/profile-1.jpg" &&
            withPost["p_media"] == "uid/profile-2.jpg" &&
            withPost["p_title"] == "عنوان المنشور" &&
            withPost["p_as_post"] == true &&
            withPost["p_hide_profile"] == true &&
            withoutPost["p_kind"] == "avatar" &&
            withoutPost["p_media"] == null &&
            withoutPost["p_title"] == null &&
            withoutPost["p_as_post"] == false &&
            withoutPost["p_hide_profile"] == false &&
            withPost.size == 6
        Log.i(
            tag,
            "PHOTOACT_PAYLOAD ok=$ok kind=" + withPost["p_kind"] + " media=" + (withPost["p_media"] != null) +
                " title=" + (withPost["p_title"] != null) + " as_post=" + withPost["p_as_post"] +
                " hide=" + withPost["p_hide_profile"] + " hide_off=" + withoutPost["p_hide_profile"] + " fields=" + withPost.size,
        )
        assertEquals("cover", withPost["p_kind"])
        assertEquals("عنوان المنشور", withPost["p_title"])
        assertEquals(true, withPost["p_hide_profile"])
        assertEquals(false, withoutPost["p_hide_profile"])
        assertNull(withoutPost["p_title"])
        assertEquals(6, withPost.size)
    }

    @Test
    fun theDialogShowsTheTitleTheSwitchAndTheButtons() {
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        ProfilePhotoDialog(
                            kind = "avatar",
                            saving = false,
                            asPost = true,
                            hideOnProfile = false,
                            caption = "",
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val dialog = rule.onAllNodesWithTag("photo-dialog").fetchSemanticsNodes().size
        val title = rule.onAllNodesWithTag("photo-title", useUnmergedTree = true).fetchSemanticsNodes().size
        val asPost = rule.onAllNodesWithTag("photo-aspost", useUnmergedTree = true).fetchSemanticsNodes().size
        val caption = rule.onAllNodesWithTag("photo-caption", useUnmergedTree = true).fetchSemanticsNodes().size
        val hide = rule.onAllNodesWithTag("photo-hide", useUnmergedTree = true).fetchSemanticsNodes().size
        val confirm = rule.onAllNodesWithTag("photo-confirm", useUnmergedTree = true).fetchSemanticsNodes().size
        val cancel = rule.onAllNodesWithTag("photo-cancel", useUnmergedTree = true).fetchSemanticsNodes().size
        val error = rule.onAllNodesWithTag("photo-error", useUnmergedTree = true).fetchSemanticsNodes().size
        val ok = dialog == 1 && title == 1 && asPost == 1 && caption == 1 && hide == 1 &&
            confirm == 1 && cancel == 1 && error == 0
        Log.i(
            tag,
            "PHOTOACT_DIALOG ok=$ok dialog=$dialog title=$title aspost=$asPost caption=$caption hide=$hide confirm=$confirm cancel=$cancel error=$error",
        )
        assertEquals(1, dialog)
        assertEquals(1, title)
        assertEquals(1, caption)
        assertEquals(1, hide)
        assertEquals(1, confirm)
        assertEquals(1, cancel)
        assertEquals(0, error)
    }

    @Test
    fun thePostRowsFollowTheSwitchAndTheSaveWaitsWhileUploading() {
        val asPost = mutableStateOf(false)
        val saving = mutableStateOf(false)
        val error = mutableStateOf<String?>(null)
        var confirmed = 0
        var cancelled = 0
        rule.setContent {
            WanasTheme {
                WanasDirection {
                    Box(Modifier.fillMaxSize()) {
                        ProfilePhotoDialog(
                            kind = "cover",
                            saving = saving.value,
                            asPost = asPost.value,
                            hideOnProfile = false,
                            caption = "",
                            error = error.value,
                            onConfirm = { confirmed += 1 },
                            onCancel = { cancelled += 1 },
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val hideOff = rule.onAllNodesWithTag("photo-hide", useUnmergedTree = true).fetchSemanticsNodes().size
        val captionOff = rule.onAllNodesWithTag("photo-caption", useUnmergedTree = true).fetchSemanticsNodes().size

        rule.runOnUiThread { asPost.value = true }
        rule.waitForIdle()
        val hideOn = rule.onAllNodesWithTag("photo-hide", useUnmergedTree = true).fetchSemanticsNodes().size
        val captionOn = rule.onAllNodesWithTag("photo-caption", useUnmergedTree = true).fetchSemanticsNodes().size

        rule.runOnUiThread { saving.value = true }
        rule.waitForIdle()
        rule.onAllNodesWithTag("photo-confirm", useUnmergedTree = true)[0].performClick()
        rule.waitForIdle()
        val blocked = confirmed

        rule.runOnUiThread {
            saving.value = false
            error.value = ProfilePhotoActions.errorTitle()
        }
        rule.waitForIdle()
        val errorShown = rule.onAllNodesWithTag("photo-error", useUnmergedTree = true).fetchSemanticsNodes().size
        rule.onAllNodesWithTag("photo-confirm", useUnmergedTree = true)[0].performClick()
        rule.waitForIdle()
        val afterConfirm = confirmed

        val ok = hideOff == 0 && captionOff == 0 && hideOn == 1 && captionOn == 1 &&
            blocked == 0 && afterConfirm == 1 && errorShown == 1 && cancelled == 0
        Log.i(
            tag,
            "PHOTOACT_FLOW ok=$ok hide_off=$hideOff caption_off=$captionOff hide_on=$hideOn caption_on=$captionOn blocked=$blocked confirmed=$afterConfirm error=$errorShown",
        )
        assertEquals(0, hideOff)
        assertEquals(1, hideOn)
        assertEquals(0, blocked)
        assertEquals(1, afterConfirm)
        assertEquals(1, errorShown)
    }
}
