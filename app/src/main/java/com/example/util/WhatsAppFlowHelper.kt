// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.domain.model.SiteSabiPlanEntitlements
import java.net.URLEncoder
import java.text.NumberFormat
import java.util.Locale

/**
 * Flow-specific WhatsApp message builders and safe Android Intent launchers for SiteSabi.
 *
 * Every CTA button opens WhatsApp with context describing the exact screen, user, item, plan,
 * advert package, or partnership request that triggered the chat.
 */
object WhatsAppFlowHelper {
    const val OFFICIAL_WHATSAPP_NUMBER = SiteSabiPlanEntitlements.DEFAULT_ADMIN_WHATSAPP
    const val OFFICIAL_CALL_NUMBER = SiteSabiPlanEntitlements.DEFAULT_ADMIN_PHONE

    fun normalizeNigeriaWhatsappDigits(raw: String?): String {
        val digits = raw?.filter { it.isDigit() }.orEmpty()
        if (digits.isEmpty()) return ""
        return when {
            digits.startsWith("234") && digits.length >= 13 -> digits
            digits.startsWith("0") && digits.length == 11 -> "234${digits.drop(1)}"
            digits.length == 10 -> "234$digits"
            else -> digits
        }
    }

    fun buildWhatsAppUrl(rawPhone: String?, message: String): String {
        val target = normalizeNigeriaWhatsappDigits(rawPhone)
        val encoded = try {
            URLEncoder.encode(message.trim(), "UTF-8").replace("+", "%20")
        } catch (_: Exception) {
            ""
        }
        return if (target.isNotEmpty()) {
            "https://wa.me/$target?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
    }

    fun openWhatsApp(context: Context, rawPhone: String?, message: String) {
        val url = SafeGuards.validateSafeWebUrl(buildWhatsAppUrl(rawPhone, message)) ?: run {
            Toast.makeText(context, "Could not open WhatsApp link safely.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Could not open WhatsApp on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    fun openDialer(context: Context, rawPhone: String?) {
        val safeTel = SafeGuards.buildSafeTelUri(rawPhone)
        if (safeTel == null) {
            Toast.makeText(context, "Phone number is not available.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse(safeTel)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Could not open phone dialer.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun naira(amount: Double): String {
        val fmt = NumberFormat.getNumberInstance(Locale.US).apply {
            maximumFractionDigits = 0
        }
        return "₦${fmt.format(amount.coerceAtLeast(0.0))}"
    }

    fun providerGeneralMessage(
        providerName: String,
        roleLabel: String,
        location: String,
        verticalLabel: String = "",
        clientName: String = ""
    ): String = buildString {
        appendLine("Hello $providerName,")
        appendLine("I found your $roleLabel profile on SiteSabi${if (verticalLabel.isNotBlank()) " ($verticalLabel)" else ""}${if (location.isNotBlank()) " in $location" else ""}.")
        if (clientName.isNotBlank()) appendLine("My name is $clientName.")
        append("Please let me know your availability and how we can discuss a job.")
    }

    fun providerRequestSamplesMessage(
        providerName: String,
        roleLabel: String,
        verticalLabel: String = "",
        location: String = "",
        clientName: String = ""
    ): String = buildString {
        appendLine("Hello $providerName,")
        appendLine("I viewed your profile on SiteSabi${if (verticalLabel.isNotBlank()) " under $verticalLabel" else ""}${if (location.isNotBlank()) " ($location)" else ""} and I would like to see MORE SAMPLE IMAGES / photos of your completed $roleLabel projects before booking.")
        if (clientName.isNotBlank()) appendLine("Requested by: $clientName")
        append("Please share your recent work samples and estimated timeline here on WhatsApp.")
    }

    fun providerHireQuoteMessage(
        providerName: String,
        roleLabel: String,
        verticalLabel: String = "",
        location: String = "",
        clientName: String = ""
    ): String = buildString {
        appendLine("Hello $providerName,")
        appendLine("I would like to request a formal quotation / hire you for a $roleLabel project via SiteSabi.")
        if (verticalLabel.isNotBlank()) appendLine("Service / Vertical: $verticalLabel")
        if (location.isNotBlank()) appendLine("Location: $location")
        if (clientName.isNotBlank()) appendLine("Client: $clientName")
        append("Kindly share your inspection fee, availability, and quotation details.")
    }

    fun sellerCatalogPhotosMessage(
        shopName: String,
        productName: String = "",
        category: String = "",
        priceNgn: Double? = null,
        skuCode: String = "",
        location: String = "",
        buyerName: String = ""
    ): String = buildString {
        appendLine("Hello $shopName,")
        if (productName.isNotBlank()) {
            appendLine("I saw \"$productName\" on SiteSabi Materials Market${if (category.isNotBlank()) " ($category)" else ""}.")
            if (priceNgn != null && priceNgn > 0.0) appendLine("Listed Price: ${naira(priceNgn)}")
            if (skuCode.isNotBlank()) appendLine("SKU / Code: $skuCode")
            appendLine("Please send CATALOG IMAGES / real stock photos of this material and confirm current price & availability.")
        } else {
            appendLine("I found your building materials shop on SiteSabi${if (location.isNotBlank()) " in $location" else ""}.")
            appendLine("Please send your material CATALOG IMAGES and current price list on WhatsApp.")
        }
        if (buyerName.isNotBlank()) append("From: $buyerName")
    }.trim()

    fun sellerBulkOrderMessage(
        shopName: String,
        productName: String,
        unitLabel: String = "",
        priceNgn: Double? = null,
        buyerName: String = "",
        location: String = ""
    ): String = buildString {
        appendLine("Hello $shopName,")
        appendLine("I want to inquire about availability & bulk/delivery pricing for \"$productName\"${if (unitLabel.isNotBlank()) " (per $unitLabel)" else ""} on SiteSabi.")
        if (priceNgn != null && priceNgn > 0.0) appendLine("Listed Unit Price: ${naira(priceNgn)}")
        if (location.isNotBlank()) appendLine("Delivery Location: $location")
        if (buyerName.isNotBlank()) appendLine("Buyer: $buyerName")
        append("Please confirm stock quantity, discount for bulk order, and delivery cost.")
    }

    /**
     * Subscription card contextual WhatsApp message embedding user details, plan benefits,
     * and the explicit 3-step receipt-confirmation workflow with the SiteSabi Admin.
     */
    fun subscriptionPlanMessage(
        userName: String,
        businessName: String,
        userRole: String,
        userPhone: String,
        userId: String,
        planName: String,
        planTier: String,
        priceNgn: Double,
        durationDays: Int,
        benefits: List<String>
    ): String = buildString {
        appendLine("Hello SiteSabi Admin,")
        appendLine("I want to subscribe / upgrade my SiteSabi account.")
        appendLine()
        appendLine("=== USER DETAILS ===")
        appendLine("Name: ${userName.ifBlank { "Not signed in" }}")
        if (businessName.isNotBlank()) appendLine("Business / Shop: $businessName")
        appendLine("Account Role: ${userRole.ifBlank { "USER" }}")
        if (userPhone.isNotBlank()) appendLine("Phone / WhatsApp: $userPhone")
        if (userId.isNotBlank()) appendLine("Account ID: $userId")
        appendLine()
        appendLine("=== SELECTED SUBSCRIPTION ===")
        appendLine("Plan: $planName ($planTier)")
        appendLine("Amount: ${if (priceNgn <= 0.0) "Free" else naira(priceNgn)}")
        appendLine("Duration: $durationDays day(s)")
        if (benefits.isNotEmpty()) {
            appendLine("Unlocked Benefits:")
            benefits.forEach { b ->
                val clean = b.trim()
                if (clean.isNotEmpty()) appendLine("- $clean")
            }
        }
        appendLine()
        appendLine("=== ACTIVATION FLOW ===")
        appendLine("1. Please acknowledge this subscription request here on WhatsApp and send payment details.")
        appendLine("2. I will post my payment receipt directly in this WhatsApp chat.")
        append("3. Please confirm the receipt and activate/update my SiteSabi plan.")
    }

    fun advertPackageMessage(
        advertiserName: String,
        businessName: String,
        advertiserPhone: String,
        packageName: String,
        adTier: String,
        targetAudience: String,
        scopeType: String,
        targetState: String,
        targetLga: String,
        targetMarketOrPlace: String,
        targetVertical: String,
        priceNgn: Double,
        durationDays: Int,
        maxSlots: Int = 1
    ): String = buildString {
        appendLine("Hello SiteSabi Admin,")
        appendLine("I would like to book an ADVERT SUBSCRIPTION campaign on SiteSabi.")
        appendLine()
        appendLine("=== ADVERTISER DETAILS ===")
        appendLine("Contact: ${advertiserName.ifBlank { "Prospective Advertiser" }}")
        if (businessName.isNotBlank()) appendLine("Business / Brand: $businessName")
        if (advertiserPhone.isNotBlank()) appendLine("Phone / WhatsApp: $advertiserPhone")
        appendLine()
        appendLine("=== CAMPAIGN SELECTION ===")
        appendLine("Package: $packageName ($adTier)")
        appendLine("Target Audience: $targetAudience")
        appendLine("Geo Scope: $scopeType")
        if (targetState.isNotBlank()) appendLine("Target State: $targetState")
        if (targetLga.isNotBlank()) appendLine("Target LGA: $targetLga")
        if (targetMarketOrPlace.isNotBlank()) appendLine("Target Market / Plaza: $targetMarketOrPlace")
        appendLine("Target Vertical(s): ${targetVertical.ifBlank { "ALL" }}")
        appendLine("Duration: $durationDays day(s) • Slots: $maxSlots")
        appendLine("Package Price: ${naira(priceNgn)}")
        appendLine()
        appendLine("1. Please acknowledge my advert request and share banner specs & payment details.")
        appendLine("2. I will send my ad banner (JPG/PNG/WebP) and payment receipt here on WhatsApp.")
        append("3. Please confirm receipt and publish my targeted campaign.")
    }

    fun partnershipInquiryMessage(
        senderName: String = "",
        organization: String = "",
        interestType: String = "Investor / Strategic Partner"
    ): String = buildString {
        appendLine("Hello SiteSabi Founder & Team,")
        appendLine("I just read the SiteSabi About Us brief and I am interested in partnering as: $interestType.")
        if (senderName.isNotBlank()) appendLine("Name: $senderName")
        if (organization.isNotBlank()) appendLine("Organization: $organization")
        append("Please share your partnership deck / schedule a call.")
    }
}
