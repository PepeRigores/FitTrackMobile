package com.example.fittrackmobile.recycler

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.fittrackmobile.R
import com.example.fittrackmobile.databinding.LayoutItemBinding

class ItemAdapter(private val toggle: (Int) -> Unit) :
    ListAdapter<Exercise, ItemAdapter.Holder>(Diff) {

    private object Diff : DiffUtil.ItemCallback<Exercise>() {
        override fun areItemsTheSame(oldItem: Exercise, newItem: Exercise) = oldItem.name == newItem.name
        override fun areContentsTheSame(oldItem: Exercise, newItem: Exercise) = oldItem == newItem
    }

    class Holder(val binding: LayoutItemBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(LayoutItemBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            name.setText(item.name)
            muscle.setText(item.muscle)
            description.setText(item.description)
            icon.setImageResource(item.icon)
            val color = if (item.favorite) R.color.accent_orange else R.color.text_light_secondary
            favorite.setColorFilter(root.context.getColor(color))
            val action = if (item.favorite) R.string.favorite_remove else R.string.favorite_add
            favorite.contentDescription = root.context.getString(action, name.text)
            favorite.setOnClickListener { toggle(item.name) }
        }
    }
}
