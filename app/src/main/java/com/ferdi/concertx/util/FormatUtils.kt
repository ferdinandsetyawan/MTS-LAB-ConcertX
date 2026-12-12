package com.ferdi.concertx.util

import android.content.Context
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import androidx.core.content.ContextCompat
import com.ferdi.concertx.R
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

object FormatUtils {

    fun formatRupiah(amount: Int): String {
        val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
        return "Rp ${formatter.format(amount)}"
    }

    fun formatDate(rawDate: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
            val parsed = inputFormat.parse(rawDate)
            if (parsed != null) outputFormat.format(parsed) else rawDate
        } catch (_: Exception) {
            rawDate
        }
    }

    fun getPosterDrawableRes(context: Context, imageName: String): Int {
        val cleaned = imageName.trim().lowercase(Locale.US)
        val byName = context.resources.getIdentifier(cleaned, "drawable", context.packageName)
        if (byName != 0) return byName
        return when (cleaned) {
            "lany" -> R.drawable.lany
            "niki" -> R.drawable.niki
            "tulus" -> R.drawable.tulus
            else -> R.drawable.lany
        }
    }

    fun buildWordmark(context: Context): SpannableString {
        val text = "ConcertX"
        val spannable = SpannableString(text)
        val inkColor = ContextCompat.getColor(context, R.color.ink_primary)
        val accentColor = ContextCompat.getColor(context, R.color.accent_stage_red)
        spannable.setSpan(
            ForegroundColorSpan(inkColor),
            0,
            text.length - 1,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        spannable.setSpan(
            ForegroundColorSpan(accentColor),
            text.length - 1,
            text.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        return spannable
    }
}
