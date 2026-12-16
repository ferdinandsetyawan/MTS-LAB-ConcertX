package com.ferdi.concertx.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.ferdi.concertx.R
import com.ferdi.concertx.model.TransactionItem
import com.ferdi.concertx.util.FormatUtils

class TransactionAdapter(
    private var dataSet: List<TransactionItem>,
    private val onUpdateClick: (TransactionItem, Int) -> Unit,
    private val onDeleteClick: (TransactionItem) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivPoster: ImageView
        val tvTitle: TextView
        val tvVenue: TextView
        val tvDate: TextView
        val tvQuantity: TextView
        val etUpdateQty: EditText
        val btnUpdate: Button
        val btnDelete: Button

        init {
            ivPoster = view.findViewById(R.id.ivTxPoster)
            tvTitle = view.findViewById(R.id.tvTxTitle)
            tvVenue = view.findViewById(R.id.tvTxVenue)
            tvDate = view.findViewById(R.id.tvTxDate)
            tvQuantity = view.findViewById(R.id.tvTxQuantity)
            etUpdateQty = view.findViewById(R.id.etTxUpdateQty)
            btnUpdate = view.findViewById(R.id.btnTxUpdate)
            btnDelete = view.findViewById(R.id.btnTxDelete)
        }
    }

    override fun onCreateViewHolder(viewGroup: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(viewGroup.context)
            .inflate(R.layout.item_transaction, viewGroup, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, position: Int) {
        val item = dataSet[position]
        val context = viewHolder.itemView.context

        val posterRes = FormatUtils.getPosterDrawableRes(context, item.concertImage)
        viewHolder.ivPoster.setImageResource(posterRes)
        viewHolder.ivPoster.contentDescription = item.concertTitle

        viewHolder.tvTitle.text = item.concertTitle
        viewHolder.tvVenue.text = item.concertVenue
        viewHolder.tvDate.text = FormatUtils.formatDate(item.concertDate)

        val unitLabel = if (item.quantity == 1) "ticket" else "tickets"
        viewHolder.tvQuantity.text = "Quantity: ${item.quantity} $unitLabel"

        viewHolder.etUpdateQty.setText("")
        viewHolder.etUpdateQty.error = null

        viewHolder.btnUpdate.setOnClickListener {
            val rawInput = viewHolder.etUpdateQty.text.toString().trim()
            if (rawInput.isEmpty()) {
                viewHolder.etUpdateQty.error = "Quantity must be filled"
                viewHolder.etUpdateQty.requestFocus()
                return@setOnClickListener
            }

            val parsedQty = rawInput.toIntOrNull()
            if (parsedQty == null || parsedQty <= 0) {
                viewHolder.etUpdateQty.error = "Quantity must be a number greater than 0"
                viewHolder.etUpdateQty.requestFocus()
                return@setOnClickListener
            }

            val maxAllowed = item.concertStock + item.quantity
            if (parsedQty > maxAllowed) {
                viewHolder.etUpdateQty.error = "Exceeds available stock (max $maxAllowed)"
                viewHolder.etUpdateQty.requestFocus()
                return@setOnClickListener
            }

            viewHolder.etUpdateQty.error = null
            onUpdateClick(item, parsedQty)
        }

        viewHolder.btnDelete.setOnClickListener {
            onDeleteClick(item)
        }
    }

    override fun getItemCount(): Int {
        return dataSet.size
    }

    fun updateData(newData: List<TransactionItem>) {
        dataSet = newData
        notifyDataSetChanged()
    }
}
