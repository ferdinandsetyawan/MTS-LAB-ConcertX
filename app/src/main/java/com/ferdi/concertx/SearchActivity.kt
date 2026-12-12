package com.ferdi.concertx

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.ferdi.concertx.adapter.ConcertAdapter
import com.ferdi.concertx.data.ConcertXDbHelper

class SearchActivity : AppCompatActivity() {

    private lateinit var dbHelper: ConcertXDbHelper
    private lateinit var concertAdapter: ConcertAdapter

    private lateinit var etSearchKeyword: EditText
    private lateinit var rvSearchResults: RecyclerView
    private lateinit var tvSearchEmpty: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_search)

        val rootView = findViewById<LinearLayout>(R.id.searchRoot)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        dbHelper = ConcertXDbHelper(this)

        val btnBack = findViewById<ImageButton>(R.id.btnSearchBack)
        btnBack.setOnClickListener { finish() }

        etSearchKeyword = findViewById(R.id.etSearchKeyword)
        rvSearchResults = findViewById(R.id.rvSearchResults)
        tvSearchEmpty = findViewById(R.id.tvSearchEmpty)

        concertAdapter = ConcertAdapter(emptyList()) { concert ->
            val intent = Intent(this, ConcertDetailActivity::class.java).apply {
                putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, concert.concertId)
            }
            startActivity(intent)
        }

        val layoutManager = LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)
        rvSearchResults.layoutManager = layoutManager
        rvSearchResults.adapter = concertAdapter

        etSearchKeyword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                filterLocalConcerts(s?.toString() ?: "")
            }
        })

        filterLocalConcerts("")
        etSearchKeyword.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        filterLocalConcerts(etSearchKeyword.text.toString())
    }

    private fun filterLocalConcerts(keyword: String) {
        val results = dbHelper.searchConcerts(keyword)
        if (results.isEmpty()) {
            rvSearchResults.visibility = View.GONE
            tvSearchEmpty.visibility = View.VISIBLE
        } else {
            tvSearchEmpty.visibility = View.GONE
            rvSearchResults.visibility = View.VISIBLE
            concertAdapter.updateData(results)
        }
    }
}
