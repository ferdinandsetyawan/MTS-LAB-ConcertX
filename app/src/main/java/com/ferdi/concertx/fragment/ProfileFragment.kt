package com.ferdi.concertx.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.ferdi.concertx.LoginActivity
import com.ferdi.concertx.R
import com.ferdi.concertx.data.ConcertXDbHelper
import com.ferdi.concertx.util.SessionManager

class ProfileFragment : Fragment() {

    private lateinit var dbHelper: ConcertXDbHelper
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = ConcertXDbHelper(requireContext())
        sessionManager = SessionManager(requireContext())

        val tvUsername = view.findViewById<TextView>(R.id.tvProfileUsername)
        val tvEmail = view.findViewById<TextView>(R.id.tvProfileEmail)
        val tvPhone = view.findViewById<TextView>(R.id.tvProfilePhone)
        val btnLogout = view.findViewById<Button>(R.id.btnLogout)

        val user = dbHelper.getUserById(sessionManager.getUserId())
        tvUsername.text = user?.username ?: sessionManager.getUsername()
        tvEmail.text = user?.email ?: sessionManager.getEmail()
        tvPhone.text = user?.phoneNumber ?: sessionManager.getPhoneNumber()

        btnLogout.setOnClickListener {
            showLogoutConfirmationDialog()
        }
    }

    private fun showLogoutConfirmationDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Log Out")
            .setMessage("Are you sure you want to log out of ConcertX?")
            .setPositiveButton("Log Out") { _, _ ->
                sessionManager.clearSession()
                val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                requireActivity().finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
