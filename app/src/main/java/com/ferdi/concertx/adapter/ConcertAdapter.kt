package com.ferdi.concertx.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.ferdi.concertx.R
import com.ferdi.concertx.model.Concert
import com.ferdi.concertx.util.FormatUtils

class ConcertAdapter(
    private var dataSet: List<Concert>,
    private val onConcertClick: (Concert) -> Unit
) : RecyclerView.Adapter<ConcertAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivPoster: ImageView
        val tvTitle: TextView
        val tvVenueCity: TextView
        val tvDate: TextView
        val tvCityTag: TextView

        init {
            ivPoster = view.findViewById(R.id.ivConcertPoster)
            tvTitle = view.findViewById(R.id.tvConcertTitle)
            tvVenueCity = view.findViewById(R.id.tvConcertVenueCity)
            tvDate = view.findViewById(R.id.tvConcertDate)
            tvCityTag = view.findViewById(R.id.tvConcertCityTag)
        }
    }

    override fun onCreateViewHolder(viewGroup: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(viewGroup.context)
            .inflate(R.layout.item_concert, viewGroup, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, position: Int) {
        val concert = dataSet[position]
        val context = viewHolder.itemView.context

        val posterRes = FormatUtils.getPosterDrawableRes(context, concert.image)
        viewHolder.ivPoster.setImageResource(posterRes)
        viewHolder.ivPoster.contentDescription = concert.title

        viewHolder.tvTitle.text = concert.title
        viewHolder.tvVenueCity.text = "${concert.venue}, ${concert.city}"
        viewHolder.tvDate.text = FormatUtils.formatDate(concert.date)
        viewHolder.tvCityTag.text = concert.city

        viewHolder.itemView.setOnClickListener {
            onConcertClick(concert)
        }
    }

    override fun getItemCount(): Int {
        return dataSet.size
    }

    fun updateData(newData: List<Concert>) {
        dataSet = newData
        notifyDataSetChanged()
    }
}
