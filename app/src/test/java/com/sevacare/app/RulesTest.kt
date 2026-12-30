package com.sevacare.app

import com.sevacare.app.core.*
import com.sevacare.app.feature.blood.compatible
import com.sevacare.app.feature.setup.people
import com.sevacare.app.feature.setup.prices
import com.sevacare.app.shared.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** The app's own small rules. The hospital's rules are tested in the server. */
class RulesTest {
    private val source = File("src/main/java").walk().filter { it.extension == "kt" && "shared" !in it.path }.associate { it.name to it.readText() }
    private fun used(pattern: String) = source.flatMap { (file, text) -> Regex(pattern).findAll(text).map { file to it.groupValues[1] } }

    @Test fun `every word the app asks for exists in all four languages`() {
        val keys = used("""\bt\("([A-Za-z0-9_]+)"""") + used(""""t:([A-Za-z0-9_]+)"""")
        assertTrue(keys.size > 100); assertEquals(emptyList<Any>(), keys.filter { it.second !in WORDS })
        assertEquals(emptyList<Any>(), WORDS.filter { (_, v) -> v.size != 4 || v.any(String::isBlank) }.keys.toList())
    }
    @Test fun `every icon the app asks for exists`() {
        val names = used("""\bIcon(?:Btn)?\("([a-z]+)"""") + used("""icon = "([a-z]+)"""") + used("""Look\.\w+, "([a-z]+)"""") + used("""Empty\("[^"]*", "([a-z]+)"""")
        // "mark" is the logo, drawn in Basics.kt.
        assertTrue(names.size > 40); assertEquals(emptyList<Any>(), names.filter { it.second !in ICONS && it.second != "mark" })
    }
    @Test fun `money is grouped the Indian way and read back exactly`() {
        assertEquals("₹12,34,567", rupees(1_234_567_00)); assertEquals("₹999.05", rupees(999_05)); assertEquals("−₹1,000", rupees(-1000_00)); assertEquals("₹0", rupees(0))
        assertEquals("₹1.2 Cr", short(1_20_00_000_00)); assertEquals("₹4.5 L", short(4_50_000_00))
        assertEquals(68_000_50L, toPaise("68,000.5")); assertNull(toPaise("ten"))
        for (n in listOf(1L, 50L, 100L, 12_345L, 9_999_999L)) assertEquals(n, toPaise(typed(n)))
    }
    @Test fun `days follow the calendar in India`() {
        assertEquals("2027-01-01", dayPlus("2026-12-31", 1)); assertEquals("2028-02-29", dayPlus("2028-02-28", 1)); assertEquals("2026-12-28", monday("2027-01-03")); assertEquals("2027-01", monthPlus("2026-12", 1))
        // Half past eleven at night in London is already the next morning in India.
        assertEquals("2026-12-30", isoDay(java.time.Instant.parse("2026-12-29T23:30:00Z").toEpochMilli()))
    }
    @Test fun `only bags that suit the patient are offered`() {
        assertTrue(compatible("AB+", "O-", "red")); assertTrue(compatible("O-", "O-", "red")); assertFalse(compatible("O-", "O+", "red")); assertFalse(compatible("A+", "B+", "red")); assertTrue(compatible("A+", "O+", "red"))
        assertTrue(compatible("O+", "AB+", "plasma")); assertFalse(compatible("AB+", "O+", "plasma")); assertTrue(compatible("B+", "B+", "whole")); assertFalse(compatible("B+", "O-", "whole"))
    }
    @Test fun `lists pasted from a spreadsheet are read line by line`() {
        assertEquals(listOf("Complete blood count" to 350_00L, "Blood sugar, fasting" to 1_120_50L), prices("Complete blood count\t350\nBlood sugar, fasting, ₹1,120.50\nThyroid profile"))
        val p = people("Dr Anil Rao, 98000 00001, Doctor, Surgery\nSunita\t9800000002\tStaff nurse\nNobody, 12, Doctor"); assertEquals(listOf("doctor", "nurse"), p.map { it["role"] }); assertEquals("Surgery", p[0]["dept"])
    }
    @Test fun `a hospital address is accepted the way people write it`() {
        assertEquals("https://care.example.in", Session.normal(" care.example.in/ ")); assertEquals("http://192.168.1.5:4000", Session.normal("http://192.168.1.5:4000")); assertNull(Session.normal("hello")); assertNull(Session.normal("https://care.example.in/login"))
    }
    @Test fun `work that may wait is the same as on the server`() { assertTrue(CAN_WAIT.containsAll(listOf("vitals.add", "note.add", "dose.give", "task.done"))); assertFalse(Offline.canWait("pay.start")); assertFalse(Offline.canWait("order.add")) }
}
