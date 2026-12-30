package com.example.fittrackmobile.fragments

import android.os.Bundle
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.example.fittrackmobile.R
import com.example.fittrackmobile.data.ExerciseSet
import com.example.fittrackmobile.viewmodels.ListViewModel

internal class SetEditor(
    private val host: LinearLayout,
    private val model: ListViewModel,
    private val unit: Int
) {
    private val ctx = host.context
    private val rows = mutableListOf<Row>()
    private val list = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }

    fun initialize(saved: Bundle?, initial: List<ExerciseSet>) {
        host.addView(list)
        val draft = saved?.getStringArrayList("sets")
        if (draft != null) draft.chunked(3).forEach { add(it) }
        else initial.forEach { add(listOf(it.amount.display(), it.weight.display(), it.rest?.toString().orEmpty())) }
        host.addView(Button(ctx).apply {
            setText(R.string.copy_set)
            setOnClickListener {
                add(rows.last().draft())
                post { rows.last().amount.requestFocus() }
            }
        })
    }

    private fun add(values: List<String>) {
        val row = Row(values)
        rows.add(row)
        list.addView(row.container)
        renumber()
    }

    private fun renumber(): Unit = rows.forEachIndexed { index, row ->
        row.title.text = ctx.getString(R.string.set_number, index + 1)
        row.remove.isEnabled = rows.size > 1
        row.remove.contentDescription = ctx.getString(R.string.remove_set, index + 1)
        row.inputs.forEachIndexed { i, input ->
            input.id = 104 + index * 3 + i
            input.contentDescription = ctx.getString(R.string.set_field, index + 1, input.hint)
        }
    }

    fun save(out: Bundle) = out.putStringArrayList("sets", ArrayList(rows.flatMap { it.draft() }))
    fun values() = rows.map { it.value() }

    private inner class Row(values: List<String>) {
        val container = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        val title = TextView(ctx).apply {
            setTextColor(ctx.getColor(R.color.light_blue))
            textSize = 17f
        }
        val remove: Button = Button(ctx).apply {
            setText(R.string.remove_item)
            setOnClickListener {
                if (rows.size > 1) {
                    rows.remove(this@Row)
                    list.removeView(container)
                    renumber()
                }
            }
        }
        private val fields = LinearLayout(ctx)
        val inputs = listOf(unit, R.string.kg, R.string.rest_seconds).mapIndexed { i, label ->
            val column = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
            fields.addView(column, LinearLayout.LayoutParams(0, -2, 1f))
            column.addView(TextView(ctx).apply {
                setText(label)
                setTextColor(ctx.getColor(R.color.text_light_secondary))
            })
            EditText(ctx).apply {
                inputType = InputType.TYPE_CLASS_NUMBER or
                    (if (i == 2 || (i == 0 && unit == R.string.rep_unit)) 0 else InputType.TYPE_NUMBER_FLAG_DECIMAL)
                setSingleLine()
                setTextColor(ctx.getColor(R.color.text_light_primary))
                setHint(label)
                setText(values[i])
                isSaveEnabled = false
                column.addView(this)
            }
        }
        val amount get() = inputs.first()

        init {
            container.addView(title)
            container.addView(fields)
            val actions = LinearLayout(ctx)
            actions.addView(Button(ctx).apply {
                setText(R.string.start_rest)
                setOnClickListener {
                    val seconds = inputs.last().text.toString().toIntOrNull()
                    if (seconds != null && seconds > 0) model.startRest(seconds)
                    else Toast.makeText(ctx, R.string.rest_positive, Toast.LENGTH_SHORT).show()
                }
            }, LinearLayout.LayoutParams(0, -2, 1f))
            actions.addView(remove)
            container.addView(actions)
        }

        fun draft() = inputs.map { it.text.toString().trim() }
        fun value(): ExerciseSet {
            val (quantity, kilos, seconds) = draft()
            return ExerciseSet(quantity.replace(',', '.').toDouble(), kilos.replace(',', '.').toDouble(),
                seconds.takeIf { it.isNotEmpty() }?.toInt())
        }
    }
}

internal fun Double.display() = toString().removeSuffix(".0")
