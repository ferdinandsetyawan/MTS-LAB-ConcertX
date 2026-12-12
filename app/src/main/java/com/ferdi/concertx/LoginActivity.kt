package com.ferdi.concertx

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.ferdi.concertx.data.ConcertXDbHelper
import com.ferdi.concertx.model.User
import com.ferdi.concertx.util.FormatUtils
import com.ferdi.concertx.util.OtpSmsHelper
import com.ferdi.concertx.util.SessionManager

class LoginActivity : AppCompatActivity() {

    private lateinit var dbHelper: ConcertXDbHelper
    private lateinit var sessionManager: SessionManager

    private lateinit var etUsername: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var tvGoToRegister: TextView

    private var pendingUserForOtp: User? = null

    private val smsPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val user = pendingUserForOtp
            pendingUserForOtp = null
            if (granted && user != null) {
                sendOtpAndOpenOtpPage(user)
            } else {
                Toast.makeText(
                    this,
                    "SMS permission is required to send the OTP verification code.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sessionManager = SessionManager(this)
        if (sessionManager.isLoggedIn()) {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
            return
        }

        enableEdgeToEdge()
        setContentView(R.layout.activity_login)

        val rootView = findViewById<ScrollView>(R.id.loginRoot)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        dbHelper = ConcertXDbHelper(this)

        val tvWordmark = findViewById<TextView>(R.id.tvWordmark)
        tvWordmark.text = FormatUtils.buildWordmark(this)

        etUsername = findViewById(R.id.etLoginUsername)
        etPassword = findViewById(R.id.etLoginPassword)
        btnLogin = findViewById(R.id.btnLogin)
        tvGoToRegister = findViewById(R.id.tvGoToRegister)

        btnLogin.setOnClickListener {
            handleLogin()
        }

        tvGoToRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun handleLogin() {
        val username = etUsername.text.toString().trim()
        val password = etPassword.text.toString()

        if (username.isEmpty()) {
            Toast.makeText(this, "Username must be filled.", Toast.LENGTH_SHORT).show()
            return
        }

        if (password.isEmpty()) {
            Toast.makeText(this, "Password must be filled.", Toast.LENGTH_SHORT).show()
            return
        }

        val user = dbHelper.authenticateUser(username, password)
        if (user == null) {
            Toast.makeText(this, "Invalid username or password.", Toast.LENGTH_SHORT).show()
            return
        }

        val hasSmsPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

        if (hasSmsPermission) {
            sendOtpAndOpenOtpPage(user)
        } else {
            pendingUserForOtp = user
            smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
        }
    }

    private fun sendOtpAndOpenOtpPage(user: User) {
        val otpCode = OtpSmsHelper.generateOtpCode()
        val sentAt = System.currentTimeMillis()
        val sent = OtpSmsHelper.sendOtpSms(this, user.phoneNumber, otpCode)

        if (!sent) {
            Toast.makeText(
                this,
                "Failed to send OTP via SMS. Check device telephony support.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        Toast.makeText(
            this,
            "OTP code sent to ${user.phoneNumber}.",
            Toast.LENGTH_SHORT
        ).show()

        val intent = Intent(this, OtpActivity::class.java).apply {
            putExtra(OtpActivity.EXTRA_USER_ID, user.userId)
            putExtra(OtpActivity.EXTRA_PHONE_NUMBER, user.phoneNumber)
            putExtra(OtpActivity.EXTRA_OTP_CODE, otpCode)
            putExtra(OtpActivity.EXTRA_OTP_SENT_AT, sentAt)
        }
        startActivity(intent)
    }
}
