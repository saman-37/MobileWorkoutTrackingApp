package com.samanbrar.sklabruns2.ui.history

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.samanbrar.sklabruns2.R
import com.samanbrar.sklabruns2.database.Exercise
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Use the modern ListAdapter for efficiency and simplicity
class HistoryListAdapter(
    private val onClick: (Exercise) -> Unit
) : ListAdapter<Exercise, HistoryListAdapter.Viewholder>(ExerciseDiffCallback) {

    class Viewholder(v: View) : RecyclerView.ViewHolder(v) {
        val title: TextView = v.findViewById(R.id.title)
        val subtitle: TextView = v.findViewById(R.id.subtitle)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Viewholder {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.row_history_entry, parent, false)
        return Viewholder(v)
    }

    override fun onBindViewHolder(h: Viewholder, position: Int) {
        val e = getItem(position) // Use getItem() from ListAdapter
        val ctx = h.itemView.context

        // Date/time
        val sdf = SimpleDateFormat("HH:mm:ss MMM dd yyyy", Locale.getDefault())
        val dateStr = sdf.format(Date(e.dateTimeMillis))

        // Activity label from arrays.xml
        val labels = ctx.resources.getStringArray(R.array.activity_types)
        val activityLabel = if (e.activityType in labels.indices) {
            labels[e.activityType]
        } else {
            "Other"
        }

        // Check the inputType to display the correct title
        val inputTypeLabel = when (e.inputType) {
            0 -> "Manual Entry"
            1 -> "GPS"
            2 -> "Automatic"
            else -> "Unknown"
        }
        h.title.text = "$inputTypeLabel: $activityLabel, $dateStr"

        // Subtitle
        val distKm = e.distance / 1000.0
        val mins = (e.duration / 60.0).toInt()
        val secs = (e.duration % 60.0).toInt()
        h.subtitle.text = String.format(
            Locale.getDefault(),
            "%.2f Kilometers, %dmins %dsecs",
            distKm, mins, secs
        )

        h.itemView.setOnClickListener { onClick(e) }
    }
}

// DiffUtil helps the ListAdapter understand how to calculate changes efficiently
object ExerciseDiffCallback : DiffUtil.ItemCallback<Exercise>() {
    override fun areItemsTheSame(oldItem: Exercise, newItem: Exercise): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: Exercise, newItem: Exercise): Boolean {
        return oldItem == newItem
    }
}
