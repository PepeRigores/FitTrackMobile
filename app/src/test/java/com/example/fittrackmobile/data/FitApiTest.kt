package com.example.fittrackmobile.data

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class FitApiTest {
    private val server = MockWebServer()
    private val store = object : SessionStore {
        var saved: String? = null
        override fun read() = saved
        override fun save(refresh: String) { saved = refresh }
        override fun clear() { saved = null }
    }
    private val api = FitApi(server.url("/api/").toString(), store)
    private fun reply(code: Int, json: String = "") {
        server.enqueue(MockResponse().setResponseCode(code).setBody(json))
    }
    @After fun stop() = server.shutdown()

    @Test fun emailFlowDoesNotGrantSession() = runBlocking {
        listOf("register", "verify/resend", "reset").forEach { action ->
            reply(202)
            api.mail(action, " x@example.org ", if (action == "register") "test-only" else null)
            val req = server.takeRequest()
            assertEquals("/api/auth/$action/", req.path)
            assertNull(req.getHeader("Authorization"))
            val body = JSONObject(req.body.readUtf8())
            assertEquals("x@example.org", body.getString("email"))
            assertEquals(action == "register", body.has("password"))
            assertFalse(api.hasSession())
        }
    }

    @Test fun verificationRequired() = runBlocking {
        reply(403, """{"code":"verification_required"}""")
        val error = runCatching { api.authenticate("x@example.org","test-only") }.exceptionOrNull()
        assertTrue(error is ApiError && error.verification)
        assertFalse(api.hasSession())
    }

    @Test fun refreshThenRetryOnceAndLogout() = runBlocking {
        reply(200, """{"access":"first","refresh":"sample"}""")
        api.authenticate("x@example.org", "test-only")
        assertEquals("/api/auth/login/", server.takeRequest().path)
        reply(401)
        reply(200, """{"access":"second"}""")
        reply(204)
        api.write("registros", 11, null)
        assertEquals("Bearer first", server.takeRequest().getHeader("Authorization"))
        val refresh = server.takeRequest()
        assertNull(refresh.getHeader("Authorization"))
        assertEquals("/api/auth/refresh/", refresh.path)
        val retry = server.takeRequest()
        assertEquals("DELETE", retry.method)
        assertEquals("/api/registros/11/", retry.path)
        assertEquals("Bearer second", retry.getHeader("Authorization"))
        api.logout()
        assertFalse(api.hasSession())
    }

    @Test fun expiredRefreshClearsSession() = runBlocking {
        store.save("expired")
        reply(401)
        val error = runCatching { api.snapshot() }.exceptionOrNull()
        assertTrue(error is ApiError && error.status == 401)
        assertFalse(api.hasSession())
        assertEquals(1, server.requestCount)
    }

    @Test fun googleExchangeAndForbiddenMutation() = runBlocking {
        reply(200, """{"access":"a","refresh":"b"}""")
        api.authenticate(google="mock")
        val google = server.takeRequest()
        assertEquals("/api/auth/google/", google.path)
        assertEquals("mock", JSONObject(google.body.readUtf8()).getString("credential"))
        reply(403)
        val error = runCatching { api.write("ejercicios", 9, JSONObject()) }.exceptionOrNull()
        assertTrue(error is ApiError && error.status == 403)
        assertEquals("PATCH", server.takeRequest().method)
        assertTrue(api.hasSession())
    }
    private val mixed = listOf(ExerciseSet(10.0, 25.0, 40), ExerciseSet(7.0, 30.0, null))
    private val metadata = """{"actions":{"POST":{"detalle_series":{}}}}"""

    @Test fun oldServerNeverReceivesLossyWrite() = runBlocking {
        store.save("fixture")
        reply(200, """{"access":"fixture"}""")
        reply(200, """{"actions":{"POST":{"series":{}}}}""")
        val failed = runCatching { api.write("registros", 7, setPayload(mixed, "reps", 1, 2, true)) }
        assertTrue(failed.exceptionOrNull() is UnsupportedSets)
        assertEquals(2, server.requestCount)
        server.takeRequest()
        assertEquals("OPTIONS", server.takeRequest().method)
    }

    @Test fun postAndPatchConfirmAllSets() = runBlocking {
        store.save("fixture")
        reply(200, """{"access":"fixture"}""")
        for (id in listOf(null, 7)) {
            val payload = setPayload(mixed, "reps", 1, 2, id != null)
            reply(200, metadata)
            reply(if (id == null) 201 else 200, payload.toString())
            api.write("registros", id, payload)
            if (id == null) server.takeRequest()
            assertEquals("OPTIONS", server.takeRequest().method)
            val write = server.takeRequest()
            assertEquals(if (id == null) "POST" else "PATCH", write.method)
            assertEquals(mixed, readSets(JSONObject(write.body.readUtf8())))
        }
    }

    @Test fun ignoredDetailsAreNotReportedAsSaved() = runBlocking {
        store.save("fixture")
        reply(200, """{"access":"fixture"}""")
        reply(200, metadata)
        reply(201, mixed.first().json().put("series", 2).toString())
        val result = runCatching { api.write("registros", null, setPayload(mixed, "reps", 1, 2, false)) }
        assertTrue(result.exceptionOrNull() is UnconfirmedSets)
    }
}
