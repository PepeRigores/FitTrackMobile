package com.example.fittrackmobile.fragments

import android.app.Application
import android.os.Looper
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import android.os.Bundle
import android.view.ContextThemeWrapper
import android.widget.*
import androidx.core.view.descendants
import com.example.fittrackmobile.R
import com.example.fittrackmobile.data.ExerciseSet
import com.example.fittrackmobile.viewmodels.ListViewModel
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35], application=Application::class)
class SetsUiTest {
    @Test fun countdownPausesResumesAndShowsCompletionAfterBackground() {
        val ctx = ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.Theme_FitTrackMobile)
        val owner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry(this)
        }
        val model = ListViewModel()
        val host = LinearLayout(ctx)
        val looper = shadowOf(Looper.getMainLooper())
        host.attachClock(owner, model)
        owner.lifecycle.currentState = Lifecycle.State.STARTED
        model.startRest(3)
        looper.idle()
        val label = host.getChildAt(0) as TextView
        val pause = host.descendants.filterIsInstance<Button>().first()
        assertTrue(label.text.endsWith("00:03"))
        pause.performClick()
        looper.idleFor(Duration.ofSeconds(5))
        assertTrue(label.text.endsWith("00:03"))
        pause.performClick()
        owner.lifecycle.currentState = Lifecycle.State.CREATED
        looper.idleFor(Duration.ofSeconds(4))
        owner.lifecycle.currentState = Lifecycle.State.STARTED
        looper.idle()
        assertEquals(ctx.getString(R.string.rest_done), label.text)
        host.descendants.filterIsInstance<Button>().last().performClick()
        looper.idle()
        assertEquals(View.GONE, host.visibility)
        owner.lifecycle.currentState = Lifecycle.State.DESTROYED
    }

    @Test fun editCopyRemoveRestoreAndStartTimer() {
        val ctx = ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.Theme_FitTrackMobile)
        val host = LinearLayout(ctx)
        val model = ListViewModel()
        val editor = SetEditor(host, model, R.string.rep_unit)
        val initial = listOf(ExerciseSet(10.0, 20.0, 45))
        editor.initialize(null, initial)
        fun buttons(id: Int) = host.descendants.filterIsInstance<Button>().filter { it.text.toString() == ctx.getString(id) }.toList()
        assertFalse(buttons(R.string.remove_item).single().isEnabled)
        buttons(R.string.copy_set).single().performClick()
        host.findViewById<EditText>(107).setText("8")
        host.findViewById<EditText>(108).setText("25.5")
        buttons(R.string.start_rest).last().performClick()
        assertEquals(45000L, model.restClock.value!!.millis)
        val saved = Bundle()
        editor.save(saved)
        val restored = SetEditor(LinearLayout(ctx),model,R.string.rep_unit)
        restored.initialize(saved, initial)
        assertEquals(initial + ExerciseSet(8.0,25.5,45),restored.values())
        buttons(R.string.remove_item).first().performClick()
        assertEquals(8.0,editor.values().single().amount,0.0)
    }
}
