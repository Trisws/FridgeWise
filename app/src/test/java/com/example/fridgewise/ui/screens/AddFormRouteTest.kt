package com.example.fridgewise.ui.screens

import com.example.fridgewise.assistant.ParsedItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.net.URLDecoder
import java.time.LocalDate

class AddFormRouteTest {
    private fun route(name: String, expiry: LocalDate? = LocalDate.of(2026, 12, 20)) = prefilledAddFormRoute(
        "food/new",
        ParsedItem(name, 2.0, FoodUnit.BOX, expiry, StorageLocation.FREEZER),
        "name", "qty", "unit", "expiry", "storage",
    )

    /** Decodes the way Navigation's Uri.getQueryParameter does for a percent-encoded value. */
    private fun decoded(route: String, key: String): String? =
        route.substringAfter('?').split('&').map { it.split('=', limit = 2) }
            .firstOrNull { it[0] == key }?.get(1)?.let { URLDecoder.decode(it, "UTF-8") }

    @Test
    fun `special characters round trip`() {
        listOf("sữa & bơ", "a/b?c=d", "100% cam", "cà+phê", "thịt bò #1", "bún  chả").forEach { name ->
            val r = route(name)
            assertEquals(name, decoded(r, "name"))
            val rawName = r.substringAfter("name=").substringBefore("&qty")
            assertFalse(rawName, rawName.any { it in "&/?# +" })
        }
    }

    @Test
    fun `other args and optional expiry`() {
        val r = route("sữa chua")
        assertEquals("2.0", decoded(r, "qty"))
        assertEquals("BOX", decoded(r, "unit"))
        assertEquals("2026-12-20", decoded(r, "expiry"))
        assertEquals("FREEZER", decoded(r, "storage"))
        assertNull(decoded(route("sữa chua", expiry = null), "expiry"))
    }
}
