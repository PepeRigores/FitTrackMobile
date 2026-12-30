package com.example.fittrackmobile.data

import com.example.fittrackmobile.recycler.Exercise
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

interface SessionStore {
    fun read(): String?
    fun save(refresh: String)
    fun clear()
}

class ApiError(val status: Int, val verification: Boolean = false) : IOException()

data class Record(val id: Int, val exercise: Int, val name: String, val unit: String,
                  val details: List<ExerciseSet>) {
    val amount get() = details.first().amount
}
data class Workout(val id: Int, val date: String, val place: String, val notes: String,
                   val records: List<Record>)
data class Progress(val workouts: Int, val records: Int, val days: List<Pair<String,Int>>,
                    val ranking: List<Pair<String,Int>>)
data class Snapshot(val email: String, val role: String, val catalog: List<Exercise>,
                    val workouts: List<Workout>, val progress: Progress, val favorites: Set<Int> = emptySet())

private fun <T> JSONArray.rows(convert: (JSONObject) -> T) = List(length()) { convert(getJSONObject(it)) }

class FitApi(private val base: String, private val store: SessionStore) {
    private val client = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .retryOnConnectionFailure(false).callTimeout(18, TimeUnit.SECONDS).build()
    private val mutex = Mutex()
    private var access: String? = null

    private suspend fun <T> serial(block: () -> T) = withContext(Dispatchers.IO) {
        mutex.withLock { block() }
    }

    private fun request(path: String, body: JSONObject? = null, method: String = "GET",
                        bearer: String? = null): String {
        val payload = body?.toString()?.toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url(base + path).method(method, payload)
        bearer?.let { request.header("Authorization", "Bearer $it") }
        return client.newCall(request.build()).execute().use {
            val text = it.body?.string().orEmpty()
            if (!it.isSuccessful) throw ApiError(it.code, text.contains("verification_required"))
            text
        }
    }

    private fun renew(): String {
        val refresh = store.read() ?: throw ApiError(401)
        try {
            val result = JSONObject(request("auth/refresh/", JSONObject().put("refresh", refresh), "POST"))
            return result.getString("access").also { access = it }
        } catch (error: ApiError) {
            if (error.status == 401 || error.status == 400) {
                clear()
                throw ApiError(401)
            }
            throw error
        }
    }

    private fun authenticated(path: String, body: JSONObject? = null, method: String = "GET"): String {
        val token = access ?: renew()
        try {
            return request(path, body, method, token)
        } catch (error: ApiError) {
            if (error.status != 401) throw error
        }
        return request(path, body, method, renew())
    }

    private fun clear() {
        access = null
        store.clear()
    }

    suspend fun logout() = serial { clear() }
    suspend fun hasSession() = serial { access != null || store.read() != null }

    suspend fun authenticate(email: String = "", password: String = "", google: String? = null) = serial {
        val json = if (google == null) {
            request("auth/login/", JSONObject().put("email", email.trim()).put("password", password), "POST")
        } else request("auth/google/", JSONObject().put("credential", google), "POST")
        val pair = JSONObject(json)
        val token = pair.getString("access")
        store.save(pair.getString("refresh"))
        access = token
    }

    suspend fun mail(action: String, email: String, password: String? = null) = serial {
        require(action in setOf("register", "verify/resend", "reset"))
        request("auth/$action/", JSONObject().put("email", email.trim()).put("password", password), "POST")
        Unit
    }

    suspend fun write(resource: String, id: Int?, data: JSONObject?) = serial {
        require(resource in setOf("ejercicios", "registros", "entrenamientos"))
        require(id != null || data != null)
        val path = if (id == null) "$resource/" else "$resource/$id/"
        val method = if (id == null) "POST" else if (data == null) "DELETE" else "PATCH"
        if (resource == "registros" && data != null && data.has("detalle_series")) {
            // DRF advertises writable fields on the collection, even for an empty account.
            val metadata = authenticated("registros/", method = "OPTIONS")
            val fields = JSONObject(metadata).getJSONObject("actions").getJSONObject("POST")
            val supports = fields.optJSONObject("detalle_series")?.optBoolean("read_only", false) == false
            val body = compatiblePayload(data, supports)
            val reply = authenticated(path, body, method)
            val confirmed = runCatching {
                val record = JSONObject(reply)
                (!supports || record.optJSONArray("detalle_series")?.length() == readSets(data).size) &&
                    readSets(record) == readSets(data)
            }.getOrDefault(false)
            if (!confirmed) throw UnconfirmedSets()
        } else authenticated(path, data, method)
        Unit
    }

    suspend fun favorite(id: Int, enabled: Boolean) = serial {
        authenticated("favoritos/$id/", if (enabled) JSONObject() else null, if (enabled) "PUT" else "DELETE")
        Unit
    }

    suspend fun snapshot() = serial {
        val user = JSONObject(authenticated("auth/me/"))
        val catalog = JSONArray(authenticated("ejercicios/")).rows {
            Exercise(it.getInt("id"), it.getString("nombre"), it.getString("categoria"),
                it.getString("tipo"), it.getString("unidad"))
        }
        val workouts = JSONArray(authenticated("entrenamientos/")).rows { w ->
            Workout(w.getInt("id"), w.getString("fecha"), w.getString("lugar"),
                if (w.isNull("notas")) "" else w.getString("notas"),
                w.getJSONArray("registros").rows {
                    Record(it.getInt("id"), it.getInt("ejercicio"), it.getString("ejercicio_nombre"),
                        it.getString("ejercicio_unidad"), readSets(it))
                })
        }
        val stats = JSONObject(authenticated("estadisticas/"))
        val progress = Progress(stats.getInt("total_entrenamientos"), stats.getInt("total_ejercicios_registrados"),
            stats.getJSONArray("entrenamientos_chart").rows { it.getString("fecha__date") to it.getInt("count") },
            stats.getJSONArray("ejercicios_frecuentes").rows { it.getString("ejercicio__nombre") to it.getInt("count") })
        Snapshot(user.getString("email"), user.getString("role"), catalog, workouts, progress,
            JSONArray(authenticated("favoritos/")).rows { it.getInt("ejercicio_id") }.toSet())
    }
}
