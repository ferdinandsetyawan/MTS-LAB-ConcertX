package com.ferdi.concertx.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.Volley
import com.ferdi.concertx.ConcertDetailActivity
import com.ferdi.concertx.R
import com.ferdi.concertx.SearchActivity
import com.ferdi.concertx.adapter.ConcertAdapter
import com.ferdi.concertx.data.ConcertXDbHelper
import com.ferdi.concertx.model.Concert
import com.ferdi.concertx.util.FormatUtils

class HomeFragment : Fragment() {

    private lateinit var dbHelper: ConcertXDbHelper
    private lateinit var requestQueue: RequestQueue
    private lateinit var concertAdapter: ConcertAdapter

    private lateinit var rvConcerts: RecyclerView
    private lateinit var tvConcertCount: TextView
    private lateinit var layoutLoading: LinearLayout
    private lateinit var layoutError: LinearLayout
    private lateinit var layoutEmpty: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = ConcertXDbHelper(requireContext())
        requestQueue = Volley.newRequestQueue(requireContext())

        val tvWordmark = view.findViewById<TextView>(R.id.tvHomeWordmark)
        tvWordmark.text = FormatUtils.buildWordmark(requireContext())

        val ivSearch = view.findViewById<ImageView>(R.id.ivSearch)
        ivSearch.setOnClickListener {
            startActivity(Intent(requireContext(), SearchActivity::class.java))
        }

        rvConcerts = view.findViewById(R.id.rvConcerts)
        tvConcertCount = view.findViewById(R.id.tvConcertCount)
        layoutLoading = view.findViewById(R.id.layoutHomeLoading)
        layoutError = view.findViewById(R.id.layoutHomeError)
        layoutEmpty = view.findViewById(R.id.layoutHomeEmpty)

        val btnRetry = view.findViewById<Button>(R.id.btnHomeRetry)
        btnRetry.setOnClickListener {
            fetchConcertsFromApi()
        }

        concertAdapter = ConcertAdapter(emptyList()) { concert ->
            val intent = Intent(requireContext(), ConcertDetailActivity::class.java).apply {
                putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, concert.concertId)
            }
            startActivity(intent)
        }

        val layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.VERTICAL, false)
        rvConcerts.layoutManager = layoutManager
        rvConcerts.adapter = concertAdapter

        val cachedConcerts = dbHelper.getAllConcerts()
        if (cachedConcerts.isNotEmpty()) {
            displayConcerts(cachedConcerts)
        } else {
            showLoadingState()
        }

        fetchConcertsFromApi()
    }

    override fun onResume() {
        super.onResume()
        val cached = dbHelper.getAllConcerts()
        if (cached.isNotEmpty()) {
            displayConcerts(cached)
        }
    }

    private fun fetchConcertsFromApi() {
        val hasCached = dbHelper.getAllConcerts().isNotEmpty()
        if (!hasCached) {
            showLoadingState()
        }

        val request = JsonArrayRequest(
            Request.Method.GET,
            CONCERTS_API_URL,
            null,
            { response ->
                if (!isAdded) return@JsonArrayRequest
                try {
                    val parsedList = mutableListOf<Concert>()
                    for (i in 0 until response.length()) {
                        val obj = response.getJSONObject(i)
                        parsedList.add(
                            Concert(
                                concertId = obj.getInt("concertId"),
                                title = obj.getString("title"),
                                artist = obj.getString("artist"),
                                venue = obj.getString("venue"),
                                city = obj.getString("city"),
                                latitude = obj.getDouble("latitude"),
                                longitude = obj.getDouble("longitude"),
                                date = obj.getString("date"),
                                price = obj.getInt("price"),
                                image = obj.getString("image"),
                                description = obj.getString("description"),
                                stock = obj.getInt("stock")
                            )
                        )
                    }
                    dbHelper.insertOrSyncConcerts(parsedList)
                    displayConcerts(dbHelper.getAllConcerts())
                } catch (_: Exception) {
                    handleFetchFailure()
                }
            },
            {
                if (!isAdded) return@JsonArrayRequest
                handleFetchFailure()
            }
        )
        request.tag = REQUEST_TAG
        requestQueue.add(request)
    }

    private fun handleFetchFailure() {
        val cached = dbHelper.getAllConcerts()
        if (cached.isNotEmpty()) {
            displayConcerts(cached)
        } else {
            showErrorState()
            Toast.makeText(
                requireContext(),
                "Failed to fetch concerts from server.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun displayConcerts(concerts: List<Concert>) {
        if (concerts.isEmpty()) {
            showEmptyState()
            return
        }
        layoutLoading.visibility = View.GONE
        layoutError.visibility = View.GONE
        layoutEmpty.visibility = View.GONE
        rvConcerts.visibility = View.VISIBLE

        val countLabel = if (concerts.size == 1) "1 show" else "${concerts.size} shows"
        tvConcertCount.text = countLabel
        concertAdapter.updateData(concerts)
    }

    private fun showLoadingState() {
        rvConcerts.visibility = View.GONE
        layoutError.visibility = View.GONE
        layoutEmpty.visibility = View.GONE
        layoutLoading.visibility = View.VISIBLE
        tvConcertCount.text = ""
    }

    private fun showErrorState() {
        rvConcerts.visibility = View.GONE
        layoutLoading.visibility = View.GONE
        layoutEmpty.visibility = View.GONE
        layoutError.visibility = View.VISIBLE
        tvConcertCount.text = ""
    }

    private fun showEmptyState() {
        rvConcerts.visibility = View.GONE
        layoutLoading.visibility = View.GONE
        layoutError.visibility = View.GONE
        layoutEmpty.visibility = View.VISIBLE
        tvConcertCount.text = ""
    }

    override fun onDestroyView() {
        requestQueue.cancelAll(REQUEST_TAG)
        super.onDestroyView()
    }

    companion object {
        private const val REQUEST_TAG = "concertx_fetch"
        private const val CONCERTS_API_URL =
            "https://gist.githubusercontent.com/axelkrnwn/31139c9cfee4aca4acee3a36907a8c7e/raw/f4be1d6783d4331363e92b1bc450bf77259ea07c/concertx.json"
    }
}
