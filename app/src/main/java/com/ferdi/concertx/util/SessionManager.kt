package com.ferdi.concertx.util

import android.content.Context
import com.ferdi.concertx.model.User

class SessionManager(context: Context) {

    private val sharedPref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun saveSession(user: User) {
        with(sharedPref.edit()) {
            putBoolean(KEY_IS_LOGGED_IN, true)
            putInt(KEY_USER_ID, user.userId)
            putString(KEY_USERNAME, user.username)
            putString(KEY_EMAIL, user.email)
            putString(KEY_PHONE_NUMBER, user.phoneNumber)
            apply()
        }
    }

    fun isLoggedIn(): Boolean {
        return sharedPref.getBoolean(KEY_IS_LOGGED_IN, false) && getUserId() != -1
    }

    fun getUserId(): Int {
        return sharedPref.getInt(KEY_USER_ID, -1)
    }

    fun getUsername(): String {
        return sharedPref.getString(KEY_USERNAME, "") ?: ""
    }

    fun getEmail(): String {
        return sharedPref.getString(KEY_EMAIL, "") ?: ""
    }

    fun getPhoneNumber(): String {
        return sharedPref.getString(KEY_PHONE_NUMBER, "") ?: ""
    }

    fun clearSession() {
        with(sharedPref.edit()) {
            clear()
            apply()
        }
    }

    companion object {
        private const val PREF_NAME = "concertx_session"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USERNAME = "username"
        private const val KEY_EMAIL = "email"
        private const val KEY_PHONE_NUMBER = "phone_number"
    }
}
