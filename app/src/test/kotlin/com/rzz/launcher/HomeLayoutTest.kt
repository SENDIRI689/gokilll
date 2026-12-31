package com.rzz.launcher

import org.junit.Assert.*
import org.junit.Test

class HomeLayoutTest {
    @Test fun placeAndMoveBetweenPages() {
        val l = HomeLayout(); l.addPage()
        assertTrue(l.place("a", 0)); assertTrue(l.moveApp("a", 1))
        assertTrue(l.pages[0].isEmpty()); assertEquals(1, l.pages[1].size)
    }
    @Test fun capacityRespected() {
        val l = HomeLayout(2)
        assertTrue(l.place("a", 0)); assertTrue(l.place("b", 0)); assertFalse(l.place("c", 0))
    }
    @Test fun folderLifecycle() {
        val l = HomeLayout(); l.place("a", 0); l.place("b", 0); l.place("c", 0)
        val f = l.createFolder("a", "b", "Games", "f1")!!
        assertEquals(listOf("a", "b"), f.apps)
        assertTrue(l.moveIntoFolder("c", "f1")); assertEquals(3, l.folder("f1")!!.apps.size)
        assertTrue(l.renameFolder("f1", "Work")); assertEquals("Work", l.folder("f1")!!.name)
        assertTrue(l.moveOutOfFolder("a", "f1", 0)); assertEquals(2, l.folder("f1")!!.apps.size)
        assertTrue(l.deleteFolder("f1")); assertNull(l.folder("f1"))
        assertTrue(l.contains("b") && l.contains("c"))
    }
    @Test fun emptyFolderDisappears() {
        val l = HomeLayout(); l.place("a", 0); l.place("b", 0); l.createFolder("a", "b", "x", "f")
        l.remove("a"); l.remove("b"); assertNull(l.folder("f"))
    }
    @Test fun jsonRoundTripAndValidation() {
        val l = HomeLayout(); l.place("a", 0); l.place("b", 0); l.place("c", 0); l.createFolder("a", "b", "F", "id1"); l.addPage(); l.place("z", 1)
        val r = HomeLayout.fromJson(l.toJson()).getOrThrow()
        assertEquals(l.toJson(), r.toJson())
        assertTrue(HomeLayout.fromJson("{bad").isFailure)
        assertTrue(HomeLayout.fromJson("{\"version\":9,\"pages\":[]}").isFailure)
    }
    @Test fun cannotRemoveNonEmptyOrLastPage() {
        val l = HomeLayout(); l.place("a", 0)
        assertFalse(l.removePage(0)); l.addPage(); assertTrue(l.removePage(1))
    }
}
