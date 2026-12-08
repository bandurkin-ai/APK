package app.shlagbaum.auto.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShareLinkTest {
    private val gates = listOf(
        Gate(name = "Въезд с Лесной", phone = "+79161234567", icon = "car", color = 3),
        Gate(name = "Паркинг", phone = "89035550102"),
    )

    @Test fun roundTripKeepsNamePhoneIconColor() {
        val parsed = ShareLink.parse(ShareLink.build(gates))!!
        assertEquals(listOf("Въезд с Лесной", "Паркинг"), parsed.map { it.name })
        assertEquals(listOf("+79161234567", "89035550102"), parsed.map { it.phone })
        assertEquals("car", parsed[0].icon)
        assertEquals(3, parsed[0].color)
    }

    @Test fun linkInsideMessageTextIsFound() {
        val text = "Открывайте шлагбаум с телефона\n${ShareLink.build(gates)}\n\nВаш номер должен быть в списке."
        assertEquals(2, ShareLink.parse(text)!!.size)
    }

    @Test fun telUriBecomesOneGate() {
        val parsed = ShareLink.parse("tel:+7 (916) 123-45-67")!!
        assertEquals(1, parsed.size)
        assertEquals("+79161234567", parsed[0].phone)
    }

    @Test fun garbageIsNull() {
        assertNull(ShareLink.parse("привет"))
        assertNull(ShareLink.parse("shlagbaum://add?d=@@@"))
        assertNull(ShareLink.parse("shlagbaum://add?d=bm90IGpzb24"))
        assertNull(ShareLink.parse("shlagbaum://add?d=W10"))
        assertNull(ShareLink.parse("tel:12"))
    }

    @Test fun unknownIconAndColorFallBack() {
        // [{"n":"A","p":"12345","i":"rocket","c":99}]
        val parsed = ShareLink.parse("shlagbaum://add?d=W3sibiI6IkEiLCJwIjoiMTIzNDUiLCJpIjoicm9ja2V0IiwiYyI6OTl9XQ")!!
        assertEquals("barrier", parsed[0].icon)
        assertEquals(GateIconKeys.COLORS - 1, parsed[0].color)
    }

    @Test fun phoneFormatting() {
        assertEquals("+7 (916) 123-45-67", Phone.format("+79161234567"))
        assertEquals("8 (903) 555-01-02", Phone.format("89035550102"))
        assertEquals("112", Phone.format("112"))
    }
}
