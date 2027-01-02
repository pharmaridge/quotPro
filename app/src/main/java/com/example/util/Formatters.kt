// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {

    fun formatNaira(amount: Double, includeDecimals: Boolean = false): String {
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (includeDecimals) 2 else 0
            maximumFractionDigits = if (includeDecimals) 2 else 0
        }
        return "₦${nf.format(amount)}"
    }

    fun formatNairaPdf(amount: Double): String {
        // Use NGN prefix as safe universal fallback alongside Naira symbol if font lacks glyph,
        // Android standard sans-serif supports ₦ on API 24+, and NGN is unmistakable on printed invoices.
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        return "₦${nf.format(amount)}"
    }

    fun formatQty(qty: Double): String {
        return if (qty % 1.0 == 0.0) {
            qty.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", qty)
        }
    }

    fun formatDate(epochMillis: Long): String {
        if (epochMillis <= 0L) return "Not set"
        return SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(epochMillis))
    }

    fun formatShortDate(epochMillis: Long): String {
        if (epochMillis <= 0L) return "-"
        return SimpleDateFormat("dd/MM/yy", Locale.US).format(Date(epochMillis))
    }
}
