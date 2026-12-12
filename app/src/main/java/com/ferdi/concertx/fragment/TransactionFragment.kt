package com.ferdi.concertx.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ferdi.concertx.R
import com.ferdi.concertx.adapter.TransactionAdapter
import com.ferdi.concertx.data.ConcertXDbHelper
import com.ferdi.concertx.model.TransactionItem
import com.ferdi.concertx.util.SessionManager

class TransactionFragment : Fragment() {

    private lateinit var dbHelper: ConcertXDbHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var transactionAdapter: TransactionAdapter

    private lateinit var rvTransactions: RecyclerView
    private lateinit var layoutEmpty: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_transaction, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = ConcertXDbHelper(requireContext())
        sessionManager = SessionManager(requireContext())

        rvTransactions = view.findViewById(R.id.rvTransactions)
        layoutEmpty = view.findViewById(R.id.layoutTransactionsEmpty)

        transactionAdapter = TransactionAdapter(
            dataSet = emptyList(),
            onUpdateClick = { item, newQuantity ->
                handleUpdateTransaction(item, newQuantity)
            },
            onDeleteClick = { item ->
                showDeleteConfirmationDialog(item)
            }
        )

        val layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.VERTICAL, false)
        rvTransactions.layoutManager = layoutManager
        rvTransactions.adapter = transactionAdapter

        loadTransactions()
    }

    override fun onResume() {
        super.onResume()
        loadTransactions()
    }

    private fun loadTransactions() {
        val userId = sessionManager.getUserId()
        val transactions = dbHelper.getTransactionsByUser(userId)

        if (transactions.isEmpty()) {
            rvTransactions.visibility = View.GONE
            layoutEmpty.visibility = View.VISIBLE
        } else {
            layoutEmpty.visibility = View.GONE
            rvTransactions.visibility = View.VISIBLE
            transactionAdapter.updateData(transactions)
        }
    }

    private fun handleUpdateTransaction(item: TransactionItem, newQuantity: Int) {
        val updated = dbHelper.updateTransactionQuantity(item.transactionId, newQuantity)
        if (updated) {
            Toast.makeText(requireContext(), "Transaction quantity updated.", Toast.LENGTH_SHORT).show()
            loadTransactions()
        } else {
            Toast.makeText(requireContext(), "Failed to update transaction.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showDeleteConfirmationDialog(item: TransactionItem) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Transaction")
            .setMessage("Are you sure you want to delete your booking for ${item.concertTitle}?")
            .setPositiveButton("Delete") { _, _ ->
                val deleted = dbHelper.deleteTransaction(item.transactionId)
                if (deleted) {
                    Toast.makeText(requireContext(), "Transaction deleted.", Toast.LENGTH_SHORT).show()
                    loadTransactions()
                } else {
                    Toast.makeText(requireContext(), "Failed to delete transaction.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
