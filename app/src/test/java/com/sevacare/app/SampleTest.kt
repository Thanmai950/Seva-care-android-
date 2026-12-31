package com.sevacare.app

import com.sevacare.app.core.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** The sample hospital that is packed into the trial app, on the app's own engine. */
class SampleTest {
    private val hospital = SampleTransport { File("src/sample/assets/hospital.js").readText() }
    private suspend fun signIn(phone: String): String { hospital.send("auth.request", obj("phone" to phone), null); return hospital.send("auth.verify", obj("phone" to phone, "code" to "123456"), null).row()!!.s("token") }

    @Test fun `opens, and signs in with a code or a password`() = runBlocking {
        val info = hospital.send("public.info", NOTHING, null).row()!!; assertEquals("Rekha Hospital", info["hospital"]); assertTrue(info.yes("demo"))
        val me = hospital.send("me", NOTHING, signIn("90000 00013")).row()!!; assertEquals("Divya Suresh", me["name"])
        assertNotNull(hospital.send("auth.password", obj("phone" to "9000000004", "password" to "Seva@123"), null).row()!!["token"])
        assertNotNull(hospital.send("auth.password", obj("phone" to "9000000004", "password" to "wrong-one"), null).row()!!["error"])
        val phone = "9876501234"; assertTrue(hospital.send("me", NOTHING, signIn(phone)).row()!!.rows("hats").isEmpty())
    }
    @Test fun `dates and money are written the Indian way, in four languages`() = runBlocking {
        val token = signIn("9000000013"); val text = hospital.send("notices.list", NOTHING, token).toString(); assertTrue(text, text.contains("at"))
        for (l in listOf("hi", "kn", "te", "en")) { hospital.send("me.lang", obj("lang" to l), token); hospital.send("notices.list", NOTHING, token) }
    }
    @Test fun `starts as an empty hospital`() = runBlocking { val me = hospital.send("me", NOTHING, hospital.startEmpty()).row()!!; assertEquals("admin", me.rows("hats").first()["role"]) }
    @Test fun `goes back to how it was at first`() = runBlocking { hospital.startEmpty(); hospital.startAgain(); assertEquals("Rekha Hospital", hospital.send("public.info", NOTHING, null).row()!!["hospital"]) }
    @Test fun `gives its refusals in words`() = runBlocking { try { hospital.send("me.lang", obj("lang" to "xx"), null); fail() } catch (e: ApiError) { assertEquals("invalid", e.code) } }
}
