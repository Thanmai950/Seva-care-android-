package com.sevacare.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.sevacare.app.core.keysFor
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Opens every tab as every kind of person, on the size of screen they are likely to hold. Needs a demo server: BASE=http://localhost:4000 */
@RunWith(RobolectricTestRunner::class)
class TourTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun tour(size: String, vararg names: String) {
        assumeTrue("Set BASE to a demo server", BASE.isNotEmpty())
        val at = People(rule); val faults = mutableListOf<String>()
        for (name in names) { at.enter(name)
            for (key in keysFor(at.app.hat, at.app.info)) {
                at.tab(key); at.settle()
                at.snap("$size-${name.replace(" ", "")}-$key"); faults += at.faults().map { "$name, $key: $it" }
                if (at.has("Something went wrong")) faults += "$name, $key: an error is showing"
            }
            at.app.pause()
        }
        assertEquals("", faults.joinToString("\n"))
    }
    private val everyone = arrayOf("Divya", "Suresh", "Asha", "Arun", "Lakshmi", "Manju", "Dr Arjun", "Dr Kiran", "Dr Leela", "Kavya", "Joseph", "Neha", "Ravi", "Anita", "Salim", "Imran", "Raghunath", "Sudha", "Basava", "Yogesh", "Farida", "Mohit")
    @Test fun `phones`() = tour("phone", *everyone)
    @Test @Config(qualifiers = "en-rIN-w360dp-h640dp-port-mdpi") fun `small phones`() = tour("small", *everyone)
    @Test @Config(qualifiers = "en-rIN-w840dp-h390dp-land-mdpi") fun `phones on their side`() = tour("side", "Suresh", "Lakshmi", "Dr Arjun", "Anita", "Salim", "Imran")
    @Test @Config(qualifiers = "en-rIN-w600dp-h960dp-port-mdpi") fun `small tablets and folding phones`() = tour("fold", *everyone)
    @Test @Config(qualifiers = "en-rIN-w800dp-h1280dp-port-mdpi") fun `tablets held upright`() = tour("upright", *everyone)
    @Test @Config(qualifiers = "en-rIN-w1180dp-h800dp-land-mdpi") fun `tablets`() = tour("tablet", *everyone, "Dr Meera")
}
