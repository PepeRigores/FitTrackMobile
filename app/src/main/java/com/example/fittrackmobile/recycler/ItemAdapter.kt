package com.example.fittrackmobile.recycler

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.fittrackmobile.R
import com.example.fittrackmobile.databinding.LayoutItemBinding

class ItemAdapter(private val toggle: (Int) -> Unit, private val choosing: Boolean = false,
                  private val edit: (Exercise) -> Unit) :
    ListAdapter<Exercise, ItemAdapter.Holder>(Diff) {

    private object Diff : DiffUtil.ItemCallback<Exercise>() {
        override fun areItemsTheSame(oldItem: Exercise, newItem: Exercise) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Exercise, newItem: Exercise) = oldItem == newItem
    }

    class Holder(val binding: LayoutItemBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(LayoutItemBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            name.text = item.name
            muscle.text = root.context.catalogLabel(item.muscle)
            description.text = listOf(item.type, item.unit).joinToString(" · ") { root.context.catalogLabel(it) }
            if (choosing) {
                description.append(" · " + root.context.getString(if (item.added) R.string.already_added else R.string.choose_item))
            }
            root.alpha = if (item.added) .6f else 1f
            icon.setImageResource(if (item.type == "Cardio") R.drawable.ic_activity else R.drawable.ic_exercises)
            root.setOnClickListener { if (!item.added) edit(item) }
            root.isClickable = !item.added
            val color = if (item.favorite) R.color.brand_red else R.color.text_light_secondary
            favorite.setColorFilter(root.context.getColor(color))
            val action = if (item.favorite) R.string.favorite_remove else R.string.favorite_add
            favorite.contentDescription = root.context.getString(action, name.text)
            favorite.setOnClickListener { toggle(item.id) }
        }
    }
}
