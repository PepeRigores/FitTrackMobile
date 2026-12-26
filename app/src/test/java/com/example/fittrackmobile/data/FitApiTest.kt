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
}
