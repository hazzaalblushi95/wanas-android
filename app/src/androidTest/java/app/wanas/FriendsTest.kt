package app.wanas

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.wanas.data.Friends
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** بند ٢٩٣ — الأصدقاء: الصداقة مش اتجاهية، مفيش تكرار، ومفيش نفسي في القائمة. */
@RunWith(AndroidJUnit4::class)
class FriendsTest {

    @Test
    fun pairIsUndirected() {
        assertEquals("a" to "b", Friends.pair("a", "b"))
        assertEquals("a" to "b", Friends.pair("b", "a"))
        println("FRIENDS_PAIR ok=true")
    }

    @Test
    fun otherUserIsTheCounterpart() {
        assertEquals("b", Friends.otherUser("a", "b", "a"))
        assertEquals("a", Friends.otherUser("a", "b", "b"))
        assertNull(Friends.otherUser("a", "b", "c"))
        println("FRIENDS_OTHER ok=true")
    }

    @Test
    fun cleanIdsDropsSelfAndDuplicates() {
        val ids = Friends.cleanIds(listOf("x", "y", "x", null, "  ", "me"), "me")
        assertEquals(listOf("x", "y"), ids)
        println("FRIENDS_CLEAN count=${ids.size}")
    }

    @Test
    fun areFriendsWorksBothWays() {
        val rows = listOf("a" to "b", "c" to "d")
        assertTrue(Friends.areFriends(rows, "a", "b"))
        assertTrue(Friends.areFriends(rows, "b", "a"))
        assertFalse(Friends.areFriends(rows, "a", "c"))
        println("FRIENDS_OK=1")
    }
}
