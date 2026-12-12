package com.ferdi.concertx

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.ferdi.concertx.data.ConcertXDbHelper
import com.ferdi.concertx.util.FormatUtils

class RegisterActivity : AppCompatActivity() {

    private lateinit var dbHelper: ConcertXDbHelper

    private lateinit var etUsername: EditText
    private lateinit var etPassword: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPhone: EditText
    private lateinit var btnRegister: Button
    private lateinit var tvGoToLogin: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_register)

        val rootView = findViewById<ScrollView>(R.id.registerRoot)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        dbHelper = ConcertXDbHelper(this)

        val tvWordmark = findViewById<TextView>(R.id.tvRegisterWordmark)
        tvWordmark.text = FormatUtils.buildWordmark(this)

        etUsername = findViewById(R.id.etRegisterUsername)
        etPassword = findViewById(R.id.etRegisterPassword)
        etEmail = findViewById(R.id.etRegisterEmail)
        etPhone = findViewById(R.id.etRegisterPhone)
        btnRegister = findViewById(R.id.btnRegister)
        tvGoToLogin = findViewById(R.id.tvGoToLogin)

        btnRegister.setOnClickListener {
            handleRegister()
        }

        tvGoToLogin.setOnClickListener {
            navigateToLogin()
        }
    }

    private fun handleRegister() {
        val username = etUsername.text.toString().trim()
        val password = etPassword.text.toString()
        val email = etEmail.text.toString().trim()
        val phone = etPhone.text.toString().trim()

        if (username.isEmpty() || password.isEmpty() || email.isEmpty() || phone.isEmpty()) {
            Toast.makeText(this, "All fields must be filled.", Toast.LENGTH_SHORT).show()
            return
        }

        if (dbHelper.isUsernameExists(username)) {
            Toast.makeText(this, "Username is already registered.", Toast.LENGTH_SHORT).show()
            return
        }

        if (password.length < 5) {
            Toast.makeText(this, "Password must be at least 5 characters.", Toast.LENGTH_SHORT).show()
            return
        }

        if (!isValidEmail(email)) {
            Toast.makeText(this, "Please enter a valid email address.", Toast.LENGTH_SHORT).show()
            return
        }

        if (!phone.all { it.isDigit() } || phone.length !in 10..13) {
            Toast.makeText(
                this,
                "Phone number must contain only digits and be 10 to 13 characters long.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val insertedId = dbHelper.insertUser(
            email = email,
            username = username,
            phoneNumber = phone,
            password = password
        )

        if (insertedId == -1L) {
            Toast.makeText(this, "Registration failed. Please try again.", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(this, "Account created. Please sign in.", Toast.LENGTH_SHORT).show()
        navigateToLogin()
    }

    private fun isValidEmail(email: String): Boolean {
        val parts = email.split("@")
        if (parts.size != 2) return false
        val localPart = parts[0]
        val domainPart = parts[1]
        if (localPart.isEmpty() || !domainPart.contains(".")) return false
        return Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        finish()
    }
}
