package com.ferdi.concertx.util

import android.content.Context
import android.os.Build
import android.telephony.SmsManager
import java.security.SecureRandom

object OtpSmsHelper {

    private val secureRandom = SecureRandom()

    fun generateOtpCode(): String {
        val code = 100000 + secureRandom.nextInt(900000)
        return code.toString()
    }

    @Suppress("DEPRECATION")
    fun sendOtpSms(context: Context, phoneNumber: String, otpCode: String): Boolean {
        return try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                SmsManager.getDefault()
            }
            val message = "Your ConcertX verification code is $otpCode. Valid for 3 minutes."
            smsManager.sendTextMessage(phoneNumber, null, message, null, null)
            true
        } catch (_: Exception) {
            false
        }
    }
}
