package com.ferdi.concertx

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.ferdi.concertx.data.ConcertXDbHelper
import com.ferdi.concertx.util.FormatUtils
import com.ferdi.concertx.util.OtpSmsHelper
import com.ferdi.concertx.util.SessionManager

class OtpActivity : AppCompatActivity() {

    private lateinit var dbHelper: ConcertXDbHelper
    private lateinit var sessionManager: SessionManager

    private lateinit var tvOtpSubtitle: TextView
    private lateinit var etOtpCode: EditText
    private lateinit var btnSubmitOtp: Button
    private lateinit var tvResendCode: TextView

    private var userId: Int = -1
    private var phoneNumber: String = ""
    private var currentOtpCode: String = ""
    private var otpSentAt: Long = 0L

    private var resendAttempts: Int = 0
    private var isCooldownActive: Boolean = false
    private var cooldownEndAt: Long = 0L
    private var cooldownTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_otp)

        val rootView = findViewById<ScrollView>(R.id.otpRoot)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        dbHelper = ConcertXDbHelper(this)
        sessionManager = SessionManager(this)

        userId = intent.getIntExtra(EXTRA_USER_ID, -1)
        phoneNumber = intent.getStringExtra(EXTRA_PHONE_NUMBER) ?: ""
        if (savedInstanceState != null) {
            currentOtpCode = savedInstanceState.getString(STATE_OTP_CODE, "")
            otpSentAt = savedInstanceState.getLong(STATE_OTP_SENT_AT, System.currentTimeMillis())
            resendAttempts = savedInstanceState.getInt(STATE_RESEND_ATTEMPTS, 0)
            cooldownEndAt = savedInstanceState.getLong(STATE_COOLDOWN_END_AT, 0L)
        } else {
            currentOtpCode = intent.getStringExtra(EXTRA_OTP_CODE) ?: ""
            otpSentAt = intent.getLongExtra(EXTRA_OTP_SENT_AT, System.currentTimeMillis())
        }

        if (userId == -1 || currentOtpCode.isEmpty()) {
            finish()
            return
        }

        val tvWordmark = findViewById<TextView>(R.id.tvOtpWordmark)
        tvWordmark.text = FormatUtils.buildWordmark(this)

        tvOtpSubtitle = findViewById(R.id.tvOtpSubtitle)
        etOtpCode = findViewById(R.id.etOtpCode)
        btnSubmitOtp = findViewById(R.id.btnSubmitOtp)
        tvResendCode = findViewById(R.id.tvResendCode)

        tvOtpSubtitle.text = getString(R.string.otp_subtitle_format, phoneNumber)

        btnSubmitOtp.setOnClickListener {
            handleSubmitOtp()
        }

        tvResendCode.setOnClickListener {
            handleResendOtp()
        }

        restoreResendUiState()
    }

    private fun handleSubmitOtp() {
        val typedOtp = etOtpCode.text.toString().trim()

        if (typedOtp.isEmpty()) {
            Toast.makeText(this, "OTP code must be filled.", Toast.LENGTH_SHORT).show()
            return
        }

        val elapsedMs = System.currentTimeMillis() - otpSentAt
        if (elapsedMs > OTP_EXPIRY_MS) {
            Toast.makeText(
                this,
                "OTP code has expired. Please tap Resend Code.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (typedOtp != currentOtpCode) {
            Toast.makeText(this, "Invalid OTP code.", Toast.LENGTH_SHORT).show()
            return
        }

        val user = dbHelper.getUserById(userId)
        if (user == null) {
            Toast.makeText(this, "User account not found.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        sessionManager.saveSession(user)
        Toast.makeText(this, "Welcome, ${user.username}.", Toast.LENGTH_SHORT).show()

        val intent = Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun handleResendOtp() {
        if (isCooldownActive) {
            return
        }

        if (resendAttempts >= MAX_RESEND_ATTEMPTS) {
            Toast.makeText(
                this,
                "Maximum resend attempts reached (3 per login).",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val hasPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            Toast.makeText(
                this,
                "SMS permission is required to resend OTP.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val newOtp = OtpSmsHelper.generateOtpCode()
        val sent = OtpSmsHelper.sendOtpSms(this, phoneNumber, newOtp)
        if (!sent) {
            Toast.makeText(this, "Failed to resend OTP via SMS.", Toast.LENGTH_SHORT).show()
            return
        }

        currentOtpCode = newOtp
        otpSentAt = System.currentTimeMillis()
        resendAttempts += 1

        Toast.makeText(
            this,
            "New OTP sent ($resendAttempts/$MAX_RESEND_ATTEMPTS).",
            Toast.LENGTH_SHORT
        ).show()

        startResendCooldown()
    }

    private fun restoreResendUiState() {
        val remainingCooldown = cooldownEndAt - System.currentTimeMillis()
        if (remainingCooldown > 0L) {
            startResendCooldown(remainingCooldown)
        } else if (resendAttempts >= MAX_RESEND_ATTEMPTS) {
            tvResendCode.isEnabled = false
            tvResendCode.text = getString(R.string.text_resend_limit_reached)
            tvResendCode.setTextColor(ContextCompat.getColor(this, R.color.ink_secondary))
        }
    }

    private fun startResendCooldown(durationMs: Long = RESEND_COOLDOWN_MS) {
        isCooldownActive = true
        cooldownEndAt = System.currentTimeMillis() + durationMs
        tvResendCode.isEnabled = false
        tvResendCode.setTextColor(ContextCompat.getColor(this, R.color.ink_secondary))

        cooldownTimer?.cancel()
        cooldownTimer = object : CountDownTimer(durationMs, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val secondsRemaining = ((millisUntilFinished + 999L) / 1000L).toInt()
                tvResendCode.text = getString(R.string.text_resend_cooldown, secondsRemaining)
            }

            override fun onFinish() {
                isCooldownActive = false
                cooldownEndAt = 0L
                if (resendAttempts >= MAX_RESEND_ATTEMPTS) {
                    tvResendCode.isEnabled = false
                    tvResendCode.text = getString(R.string.text_resend_limit_reached)
                    tvResendCode.setTextColor(ContextCompat.getColor(this@OtpActivity, R.color.ink_secondary))
                } else {
                    tvResendCode.isEnabled = true
                    tvResendCode.text = getString(R.string.text_resend_code)
                    tvResendCode.setTextColor(ContextCompat.getColor(this@OtpActivity, R.color.accent_stage_red))
                }
            }
        }.start()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_OTP_CODE, currentOtpCode)
        outState.putLong(STATE_OTP_SENT_AT, otpSentAt)
        outState.putInt(STATE_RESEND_ATTEMPTS, resendAttempts)
        outState.putLong(STATE_COOLDOWN_END_AT, cooldownEndAt)
    }

    override fun onDestroy() {
        cooldownTimer?.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_USER_ID = "com.ferdi.concertx.EXTRA_USER_ID"
        const val EXTRA_PHONE_NUMBER = "com.ferdi.concertx.EXTRA_PHONE_NUMBER"
        const val EXTRA_OTP_CODE = "com.ferdi.concertx.EXTRA_OTP_CODE"
        const val EXTRA_OTP_SENT_AT = "com.ferdi.concertx.EXTRA_OTP_SENT_AT"

        private const val STATE_OTP_CODE = "state_otp_code"
        private const val STATE_OTP_SENT_AT = "state_otp_sent_at"
        private const val STATE_RESEND_ATTEMPTS = "state_resend_attempts"
        private const val STATE_COOLDOWN_END_AT = "state_cooldown_end_at"

        private const val OTP_EXPIRY_MS = 3 * 60 * 1000L
        private const val RESEND_COOLDOWN_MS = 30 * 1000L
        private const val MAX_RESEND_ATTEMPTS = 3
    }
}
