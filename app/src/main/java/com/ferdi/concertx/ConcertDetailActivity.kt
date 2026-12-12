package com.ferdi.concertx

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.ferdi.concertx.data.ConcertXDbHelper
import com.ferdi.concertx.model.Concert
import com.ferdi.concertx.util.FormatUtils
import com.ferdi.concertx.util.SessionManager
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

class ConcertDetailActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var dbHelper: ConcertXDbHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var mMap: GoogleMap

    private lateinit var ivPoster: ImageView
    private lateinit var tvArtist: TextView
    private lateinit var tvTitle: TextView
    private lateinit var tvPrice: TextView
    private lateinit var tvVenueCity: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvStock: TextView
    private lateinit var tvDescription: TextView
    private lateinit var tvMapVenueLabel: TextView
    private lateinit var etQuantity: EditText
    private lateinit var btnBuyTicket: Button

    private var concertId: Int = -1
    private var currentConcert: Concert? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_concert_detail)

        val rootView = findViewById<LinearLayout>(R.id.detailRoot)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        dbHelper = ConcertXDbHelper(this)
        sessionManager = SessionManager(this)

        concertId = intent.getIntExtra(EXTRA_CONCERT_ID, -1)
        if (concertId == -1) {
            finish()
            return
        }

        val btnBack = findViewById<ImageButton>(R.id.btnDetailBack)
        btnBack.setOnClickListener { finish() }

        ivPoster = findViewById(R.id.ivDetailPoster)
        tvArtist = findViewById(R.id.tvDetailArtist)
        tvTitle = findViewById(R.id.tvDetailTitle)
        tvPrice = findViewById(R.id.tvDetailPrice)
        tvVenueCity = findViewById(R.id.tvDetailVenueCity)
        tvDate = findViewById(R.id.tvDetailDate)
        tvStock = findViewById(R.id.tvDetailStock)
        tvDescription = findViewById(R.id.tvDetailDescription)
        tvMapVenueLabel = findViewById(R.id.tvMapVenueLabel)
        etQuantity = findViewById(R.id.etTicketQuantity)
        btnBuyTicket = findViewById(R.id.btnBuyTicket)

        btnBuyTicket.isEnabled = false

        loadConcertData()
        if (currentConcert == null) {
            Toast.makeText(this, "Concert not found.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupQuantityInputWatcher()
        btnBuyTicket.setOnClickListener {
            handleBuyTicket()
        }

        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.mapContainer) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }

    private fun loadConcertData() {
        val concert = dbHelper.getConcertById(concertId)
        currentConcert = concert
        if (concert == null) return

        ivPoster.setImageResource(FormatUtils.getPosterDrawableRes(this, concert.image))
        ivPoster.contentDescription = concert.title
        tvArtist.text = concert.artist
        tvTitle.text = concert.title
        tvPrice.text = FormatUtils.formatRupiah(concert.price)
        tvVenueCity.text = "${concert.venue}, ${concert.city}"
        tvDate.text = FormatUtils.formatDate(concert.date)
        tvStock.text = "Available tickets: ${concert.stock}"
        tvDescription.text = concert.description
        tvMapVenueLabel.text = "${concert.venue}, ${concert.city}"
    }

    private fun setupQuantityInputWatcher() {
        etQuantity.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val qty = s?.toString()?.trim()?.toIntOrNull()
                btnBuyTicket.isEnabled = qty != null && qty > 0
            }
        })
    }

    private fun handleBuyTicket() {
        val concert = dbHelper.getConcertById(concertId)
        currentConcert = concert
        if (concert == null) {
            Toast.makeText(this, "Concert data unavailable.", Toast.LENGTH_SHORT).show()
            return
        }

        val rawQuantity = etQuantity.text.toString().trim()
        if (rawQuantity.isEmpty()) {
            Toast.makeText(this, "Quantity must be filled.", Toast.LENGTH_SHORT).show()
            return
        }

        val quantity = rawQuantity.toIntOrNull()
        if (quantity == null || quantity <= 0) {
            Toast.makeText(this, "Quantity must be a number greater than 0.", Toast.LENGTH_SHORT).show()
            return
        }

        if (quantity > concert.stock) {
            Toast.makeText(
                this,
                "Quantity cannot exceed available stock (${concert.stock}).",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val userId = sessionManager.getUserId()
        if (userId == -1) {
            Toast.makeText(this, "Please log in again.", Toast.LENGTH_SHORT).show()
            return
        }

        val success = dbHelper.purchaseTicket(userId, concert.concertId, quantity)
        if (!success) {
            Toast.makeText(this, "Purchase failed. Please try again.", Toast.LENGTH_SHORT).show()
            return
        }

        loadConcertData()
        etQuantity.setText("")
        btnBuyTicket.isEnabled = false
        Toast.makeText(this, "Ticket purchased successfully.", Toast.LENGTH_SHORT).show()
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        val concert = currentConcert ?: return

        val venueLatLng = LatLng(concert.latitude, concert.longitude)
        mMap.addMarker(
            MarkerOptions()
                .position(venueLatLng)
                .title(concert.venue)
                .snippet(concert.city)
        )
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(venueLatLng, 15f))
        mMap.uiSettings.isZoomControlsEnabled = true
    }

    companion object {
        const val EXTRA_CONCERT_ID = "com.ferdi.concertx.EXTRA_CONCERT_ID"
    }
}
