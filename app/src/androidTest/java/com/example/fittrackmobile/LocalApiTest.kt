package com.example.fittrackmobile

import android.view.View
import androidx.fragment.app.DialogFragment
import androidx.navigation.fragment.NavHostFragment
import androidx.appcompat.app.AlertDialog
import com.example.fittrackmobile.fragments.HomeFragment
import android.widget.EditText
import android.widget.LinearLayout
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.fittrackmobile.data.FitApi
import com.example.fittrackmobile.data.SecureSession
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Requires a disposable emulator and local synthetic Django fixtures described in API.md. */
@RunWith(AndroidJUnit4::class)
class LocalApiTest {
    private fun isolated() {
        assumeTrue(BuildConfig.DEBUG && BuildConfig.API_URL == "http://10.0.2.2:18991/api/" &&
            InstrumentationRegistry.getArguments().getString("isolated") == "yes")
        runBlocking { FitApp.api.logout() }
    }

    @Test fun googleButtonsUseConfiguredAudience() {
        isolated()
        val expected = InstrumentationRegistry.getArguments().getString("audience") ?: return
        assertEquals(expected, BuildConfig.GOOGLE_ID)
        for ((start, button) in listOf(R.id.btnIniciarSesion to R.id.btnGoogleSignIn,
            R.id.btnCrearCuenta to R.id.btnGoogleSignUp)) {
            ActivityScenario.launch(MainActivity::class.java).use { activity ->
                activity.onActivity { it.findViewById<View>(start).performClick() }
                activity.onActivity { assertTrue(it.findViewById<View>(button).isShown) }
            }
        }
    }

    @Test fun registrationSurvivesRecreation() {
        isolated()
        ActivityScenario.launch(MainActivity::class.java).use { activity ->
            activity.onActivity { it.findViewById<View>(R.id.btnCrearCuenta).performClick() }
            activity.onActivity {
                it.findViewById<EditText>(R.id.etEmail).setText("rotation@example.org")
                it.findViewById<EditText>(R.id.etPassword).setText("LocalDemo927")
                it.findViewById<EditText>(R.id.etConfirmarPassword).setText("LocalDemo927")
            }
            activity.recreate()
            activity.onActivity {
                assertTrue(it.findViewById<EditText>(R.id.etEmail).text.toString() == "rotation@example.org")
                assertTrue(it.findViewById<EditText>(R.id.etPassword).text.length == 12)
                assertTrue(it.findViewById<View>(R.id.btnRegistrar).isEnabled)
            }
        }
    }

    @Test fun trainerAndOwnership() = runBlocking {
        isolated()
        val api = FitApp.api
        api.authenticate("coach@example.com", "LocalDemo927")
        val before = api.snapshot()
        val favorite = before.catalog.first().id
        repeat(2) { api.favorite(favorite, true) }
        assertTrue(favorite in api.snapshot().favorites)
        assertEquals("entrenador", before.role)
        val name = "Android " + System.nanoTime()
        api.write("ejercicios", null, JSONObject().put("nombre",name)
            .put("categoria","Core").put("tipo","Yoga"))
        val item = api.snapshot().catalog.single { it.name == name }
        api.write("ejercicios", item.id, JSONObject().put("tipo", "Fuerza"))
        val denied = runCatching { api.write("ejercicios", item.id, null) }.exceptionOrNull()
        assertTrue(denied is com.example.fittrackmobile.data.ApiError && denied.status == 403)
        api.logout()
        api.authenticate("demo@example.com", "LocalDemo927")
        assertFalse(favorite in api.snapshot().favorites)
        assertEquals("Fuerza", api.snapshot().catalog.single { it.id == item.id }.type)
        val forbidden = runCatching { api.write("registros", null, JSONObject()
            .put("entrenamiento", before.workouts.first().id).put("ejercicio", item.id).put("cantidad",1)) }.exceptionOrNull()
        assertTrue(forbidden is com.example.fittrackmobile.data.ApiError && forbidden.status == 400)
        api.logout()
    }

    @Test fun sharedSessionAndData() {
        val placeName = "Android UI " + System.nanoTime()
        isolated()
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val api = FitApp.api
        ActivityScenario.launch(MainActivity::class.java).use { activity ->
            fun await(predicate: (MainActivity) -> Boolean) {
                repeat(100) {
                    var ready = false
                    activity.onActivity { ready = predicate(it) }
                    if (ready) return
                    Thread.sleep(150)
                }
                fail("UI state timed out")
            }
            await { it.findViewById<View>(R.id.btnIniciarSesion)?.performClick() == true }
            await { it.findViewById<View>(R.id.etEmail) != null }
            activity.onActivity {
                it.findViewById<EditText>(R.id.etEmail).setText("api@example.com")
                it.findViewById<EditText>(R.id.etPassword).setText("LocalDemo927")
            }
            await { it.findViewById<View>(R.id.btnIniciarSesion)?.isEnabled == true }
            activity.onActivity { it.findViewById<View>(R.id.btnIniciarSesion).performClick() }
            await { it.findViewById<LinearLayout>(R.id.stats)?.childCount == 3 }
            activity.onActivity { it.findViewById<View>(R.id.routines).performClick() }
            await { (it.findViewById<LinearLayout>(R.id.listWorkouts)?.childCount ?: 0) >= 2 }
            fun editor(activity: MainActivity, tag: String = "editor"): AlertDialog? {
                val host = activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
                val home = host.childFragmentManager.primaryNavigationFragment as HomeFragment
                val form = home.childFragmentManager.findFragmentByTag(tag) as? DialogFragment
                return form?.dialog as? AlertDialog
            }
            activity.onActivity { it.findViewById<View>(R.id.createWorkout).performClick() }
            await { editor(it)?.isShowing == true }
            activity.onActivity {
                val dialog = requireNotNull(editor(it))
                val place = dialog.findViewById<EditText>(103)!!
                place.setText(placeName)
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
            }
            await {
                val list = it.findViewById<LinearLayout>(R.id.listWorkouts)
                (0 until list.childCount).any { i ->
                    list.getChildAt(i).findViewById<android.widget.TextView>(R.id.detail).text == placeName
                }
            }
            fun card(activity: MainActivity): View {
                val list = activity.findViewById<LinearLayout>(R.id.listWorkouts)
                return (0 until list.childCount).map { list.getChildAt(it) }.first {
                    it.findViewById<android.widget.TextView>(R.id.detail).text == placeName
                }
            }
            activity.onActivity { card(it).findViewById<View>(R.id.addRecord).performClick() }
            await { editor(it, "picker")?.isShowing == true }
            activity.onActivity {
                editor(it, "picker")!!.findViewById<EditText>(R.id.picker_search)!!.setText("Caminar")
            }
            fun resultRow(activity: MainActivity): View? =
                editor(activity, "picker")?.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.picker_list)
                    ?.getChildAt(0)?.takeIf { it.findViewById<android.widget.TextView>(R.id.name).text == "Caminar" }
            await { resultRow(it) != null }
            activity.recreate()
            await { resultRow(it) != null }
            activity.onActivity {
                assertEquals("Caminar", editor(it, "picker")!!.findViewById<EditText>(R.id.picker_search)!!.text.toString())
                resultRow(it)!!.performClick()
            }
            await { editor(it)?.isShowing == true }
            activity.onActivity {
                val form = editor(it)!!
                assertEquals("1", form.findViewById<EditText>(102)!!.text.toString())
                form.findViewById<EditText>(104)!!.setText("2.5")
                form.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
            }
            await { card(it).findViewById<LinearLayout>(R.id.records).childCount == 1 }
            activity.onActivity { card(it).findViewById<LinearLayout>(R.id.records).getChildAt(0).performClick() }
            await { editor(it)?.isShowing == true }
            activity.onActivity {
                val form = editor(it)!!
                assertEquals("2.5", form.findViewById<EditText>(104)!!.text.toString())
                form.findViewById<EditText>(104)!!.setText("3.5")
                form.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
            }
            await {
                val row = card(it).findViewById<LinearLayout>(R.id.records).getChildAt(0)
                (row as? android.widget.TextView)?.text?.contains("3.5") == true
            }
            activity.onActivity { it.findViewById<View>(R.id.exercises).performClick() }
            await { it.findViewById<View>(R.id.items) != null && it.findViewById<View>(R.id.fab)?.visibility == View.GONE }
            activity.recreate()
            await { it.findViewById<View>(R.id.items) != null }
        }
        runBlocking {
            val restored = FitApi(BuildConfig.API_URL, SecureSession(ctx))
            val snapshot = restored.snapshot()
            val walk = snapshot.catalog.single { it.name == "Caminar" }
            assertTrue(snapshot.workouts.any { it.place == placeName && it.records.any { r -> r.amount == 3.5 } })
            if (InstrumentationRegistry.getArguments().getString("web") == "yes") {
                val remo = snapshot.catalog.single { it.name == "Remo" }
                assertTrue(remo.id in snapshot.favorites)
                restored.favorite(remo.id, false)
                restored.favorite(walk.id, true)
            }
            assertEquals("usuario", snapshot.role)
            assertTrue(snapshot.workouts.any { it.place == "From API" })
            assertFalse(snapshot.workouts.any { it.place == "Web coach" })
            restored.write("entrenamientos", null, JSONObject().put("lugar","From Android")
                .put("fecha","2026-04-16T09:00:00Z"))
            val workout = restored.snapshot().workouts.first { it.place == "From Android" && it.records.isEmpty() }
            restored.write("registros", null, JSONObject().put("entrenamiento", workout.id)
                .put("ejercicio", snapshot.catalog.first().id).put("series", 4).put("cantidad", 12))
            val result = restored.snapshot()
            assertEquals(snapshot.progress.records + 1, result.progress.records)
            assertEquals(snapshot.progress.workouts + 1, result.progress.workouts)
            val saved = result.workouts.single { it.id == workout.id }.records.single()
            restored.write("registros", saved.id, null)
            assertTrue(restored.snapshot().workouts.single { it.id == workout.id }.records.isEmpty())
            api.logout()
            assertFalse(FitApi(BuildConfig.API_URL, SecureSession(ctx)).hasSession())
        }
    }
}
