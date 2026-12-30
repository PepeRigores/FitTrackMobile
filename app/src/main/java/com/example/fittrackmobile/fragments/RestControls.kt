package com.example.fittrackmobile.fragments

import android.os.SystemClock
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.fittrackmobile.R
import com.example.fittrackmobile.viewmodels.ListViewModel
import com.example.fittrackmobile.viewmodels.RestClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

internal fun ListViewModel.startRest(seconds: Int) {
    require(seconds > 0)
    restClock.value = RestClock(seconds * 1000L, SystemClock.elapsedRealtime())
}

internal fun LinearLayout.attachClock(owner: LifecycleOwner, model: ListViewModel) {
    val bar = LinearLayout(context)
    val time = TextView(context).apply {
        textSize = 20f
        setTextColor(context.getColor(R.color.light_blue))
    }
    val pause = Button(context).apply {
        setOnClickListener {
            model.restClock.value = model.restClock.value?.toggle(SystemClock.elapsedRealtime())
        }
    }
    val stop = Button(context).apply {
        setText(R.string.stop_rest)
        setOnClickListener { model.restClock.value = null }
    }
    bar.addView(pause, LinearLayout.LayoutParams(0, -2, 1f))
    bar.addView(stop, LinearLayout.LayoutParams(0, -2, 1f))
    addView(time)
    addView(bar)
    owner.lifecycleScope.launch {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.restClock.collectLatest { clock ->
                visibility = if (clock == null) View.GONE else View.VISIBLE
                if (clock == null) return@collectLatest
                pause.setText(if (clock.started == null) R.string.resume_rest else R.string.pause_rest)
                while (true) {
                    val left = clock.seconds(SystemClock.elapsedRealtime())
                    pause.visibility = if (left == 0L) View.GONE else View.VISIBLE
                    time.accessibilityLiveRegion = if (left == 0L) View.ACCESSIBILITY_LIVE_REGION_POLITE
                        else View.ACCESSIBILITY_LIVE_REGION_NONE
                    time.text = if (left == 0L) context.getString(R.string.rest_done)
                        else context.getString(R.string.rest_left, left / 60, left % 60)
                    if (left == 0L || clock.started == null) break
                    delay(200)
                }
            }
        }
    }
}
