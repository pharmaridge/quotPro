// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.remote

import com.example.data.local.DEFAULT_VERTICALS_CSV
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LoginRpcRequest(
    @Json(name = "p_email") val email: String,
    @Json(name = "p_password") val password: String,
    @Json(name = "p_device_id") val deviceId: String = "default-device",
    @Json(name = "p_device_name") val deviceName: String = ""
)

@JsonClass(generateAdapter = true)
data class BootstrapAdminRpcRequest(
    @Json(name = "p_email") val email: String,
    @Json(name = "p_password") val password: String,
    @Json(name = "p_full_name") val fullName: String,
    @Json(name = "p_business_name") val businessName: String,
    @Json(name = "p_business_phone") val businessPhone: String,
    @Json(name = "p_business_address") val businessAddress: String,
    @Json(name = "p_device_id") val deviceId: String = "owner-primary",
    @Json(name = "p_device_name") val deviceName: String = "Owner Device"
)

@JsonClass(generateAdapter = true)
data class RefreshProfileRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String
)

@JsonClass(generateAdapter = true)
data class UpdateBrandingRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_full_name") val fullName: String,
    @Json(name = "p_business_name") val businessName: String,
    @Json(name = "p_business_phone") val businessPhone: String,
    @Json(name = "p_business_address") val businessAddress: String
)

@JsonClass(generateAdapter = true)
data class ChangeMyPasswordRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_current_password") val currentPassword: String,
    @Json(name = "p_new_password") val newPassword: String
)

@JsonClass(generateAdapter = true)
data class AdminListUsersRpcRequest(
    @Json(name = "p_admin_id") val adminId: String,
    @Json(name = "p_session_token") val sessionToken: String
)

@JsonClass(generateAdapter = true)
data class AdminCreateUserRpcRequest(
    @Json(name = "p_admin_id") val adminId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_email") val email: String,
    @Json(name = "p_password") val password: String,
    @Json(name = "p_full_name") val fullName: String,
    @Json(name = "p_business_name") val businessName: String,
    @Json(name = "p_business_phone") val businessPhone: String,
    @Json(name = "p_business_address") val businessAddress: String,
    @Json(name = "p_role") val role: String,
    @Json(name = "p_subscription_end_iso") val subscriptionEndIso: String,
    @Json(name = "p_max_quotes") val maxQuotes: Int = -1,
    @Json(name = "p_allowed_verticals") val allowedVerticals: String = DEFAULT_VERTICALS_CSV,
    @Json(name = "p_max_devices") val maxDevices: Int = 1,
    @Json(name = "p_custom_plan_price_ngn") val customPlanPriceNgn: Double? = null,
    @Json(name = "p_admin_notes") val adminNotes: String = "",
    @Json(name = "p_quote_limit_period") val quoteLimitPeriod: String = "ENTIRE_PLAN",
    @Json(name = "p_quote_limit_custom_days") val quoteLimitCustomDays: Int = 30
)

@JsonClass(generateAdapter = true)
data class AdminUpdateSubscriptionRpcRequest(
    @Json(name = "p_admin_id") val adminId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_target_user_id") val targetUserId: String,
    @Json(name = "p_subscription_end_iso") val subscriptionEndIso: String,
    @Json(name = "p_max_quotes") val maxQuotes: Int = -1,
    @Json(name = "p_is_active") val isActive: Boolean,
    @Json(name = "p_allowed_verticals") val allowedVerticals: String = DEFAULT_VERTICALS_CSV,
    @Json(name = "p_reset_quotes_used") val resetQuotesUsed: Boolean = false,
    @Json(name = "p_max_devices") val maxDevices: Int? = null,
    @Json(name = "p_role") val role: String? = null,
    @Json(name = "p_full_name") val fullName: String? = null,
    @Json(name = "p_business_name") val businessName: String? = null,
    @Json(name = "p_business_phone") val businessPhone: String? = null,
    @Json(name = "p_business_address") val businessAddress: String? = null,
    @Json(name = "p_quotes_used_override") val quotesUsedOverride: Int? = null,
    @Json(name = "p_custom_plan_price_ngn") val customPlanPriceNgn: Double? = null,
    @Json(name = "p_clear_custom_plan_price") val clearCustomPlanPrice: Boolean = false,
    @Json(name = "p_admin_notes") val adminNotes: String? = null,
    @Json(name = "p_quote_limit_period") val quoteLimitPeriod: String? = null,
    @Json(name = "p_quote_limit_custom_days") val quoteLimitCustomDays: Int? = null
)

@JsonClass(generateAdapter = true)
data class AdminResetPasswordRpcRequest(
    @Json(name = "p_admin_id") val adminId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_target_user_id") val targetUserId: String,
    @Json(name = "p_new_password") val newPassword: String
)

@JsonClass(generateAdapter = true)
data class AdminRevokeDevicesRpcRequest(
    @Json(name = "p_admin_id") val adminId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_target_user_id") val targetUserId: String
)

@JsonClass(generateAdapter = true)
data class IncrementQuoteUsageRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_delta") val delta: Int = 1,
    @Json(name = "p_quote_uid") val quoteUid: String? = null,
    @Json(name = "p_device_id") val deviceId: String = "default-device"
)

@JsonClass(generateAdapter = true)
data class AdminUpdateSubscriptionSettingsRpcRequest(
    @Json(name = "p_admin_id") val adminId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_owner_contact_phone") val ownerContactPhone: String = "",
    @Json(name = "p_owner_whatsapp_number") val ownerWhatsAppNumber: String = "",
    @Json(name = "p_owner_bank_name") val ownerBankName: String = "",
    @Json(name = "p_owner_account_number") val ownerAccountNumber: String = "",
    @Json(name = "p_owner_account_name") val ownerAccountName: String = "",
    @Json(name = "p_owner_payment_instructions") val ownerPaymentInstructions: String = "",
    @Json(name = "p_rate_per_day_ngn") val ratePerDayNgn: Double = 0.0,
    @Json(name = "p_rate_per_vertical_ngn") val ratePerVerticalNgn: Double = 0.0,
    @Json(name = "p_rate_per_quote_ngn") val ratePerQuoteNgn: Double = 0.0,
    @Json(name = "p_quotes_per_rate_unit") val quotesPerRateUnit: Int = 1,
    @Json(name = "p_rate_time_unit") val rateTimeUnit: String = "PER_DAY",
    @Json(name = "p_rate_time_custom_days") val rateTimeCustomDays: Int = 1,
    @Json(name = "p_rate_time_amount_ngn") val rateTimeAmountNgn: Double = 0.0,
    @Json(name = "p_rate_quote_period") val rateQuotePeriod: String = "ENTIRE_PLAN",
    @Json(name = "p_rate_quote_custom_days") val rateQuoteCustomDays: Int = 30
)

@JsonClass(generateAdapter = true)
data class PlatformSubscriptionSettingsDto(
    @Json(name = "owner_contact_phone") val ownerContactPhone: String? = "",
    @Json(name = "owner_whatsapp_number") val ownerWhatsAppNumber: String? = "",
    @Json(name = "owner_bank_name") val ownerBankName: String? = "",
    @Json(name = "owner_account_number") val ownerAccountNumber: String? = "",
    @Json(name = "owner_account_name") val ownerAccountName: String? = "",
    @Json(name = "owner_payment_instructions") val ownerPaymentInstructions: String? = "",
    @Json(name = "rate_per_day_ngn") val ratePerDayNgn: Double = 0.0,
    @Json(name = "rate_per_vertical_ngn") val ratePerVerticalNgn: Double = 0.0,
    @Json(name = "rate_per_quote_ngn") val ratePerQuoteNgn: Double = 0.0,
    @Json(name = "quotes_per_rate_unit") val quotesPerRateUnit: Int = 1,
    @Json(name = "updated_at") val updatedAtIso: String? = null,
    @Json(name = "rate_time_unit") val rateTimeUnit: String? = "PER_DAY",
    @Json(name = "rate_time_custom_days") val rateTimeCustomDays: Int = 1,
    @Json(name = "rate_time_amount_ngn") val rateTimeAmountNgn: Double = 0.0,
    @Json(name = "rate_quote_period") val rateQuotePeriod: String? = "ENTIRE_PLAN",
    @Json(name = "rate_quote_custom_days") val rateQuoteCustomDays: Int = 30
)

@JsonClass(generateAdapter = true)
data class SupabaseUserDto(
    @Json(name = "id") val id: String,
    @Json(name = "email") val email: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "business_name") val businessName: String,
    @Json(name = "business_phone") val businessPhone: String? = "",
    @Json(name = "business_address") val businessAddress: String? = "",
    @Json(name = "role") val role: String,
    @Json(name = "subscription_start") val subscriptionStartIso: String? = null,
    @Json(name = "subscription_end") val subscriptionEndIso: String? = null,
    @Json(name = "max_quotes") val maxQuotes: Int = -1,
    @Json(name = "quotes_used") val quotesUsed: Int = 0,
    @Json(name = "max_devices") val maxDevices: Int = 1,
    @Json(name = "active_devices_count") val activeDevicesCount: Int = 1,
    @Json(name = "allowed_verticals") val allowedVerticals: String? = DEFAULT_VERTICALS_CSV,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "session_token") val sessionToken: String? = null,
    @Json(name = "server_now") val serverNowIso: String? = null,
    @Json(name = "custom_plan_price_ngn") val customPlanPriceNgn: Double? = null,
    @Json(name = "admin_notes") val adminNotes: String? = "",
    @Json(name = "quote_limit_period") val quoteLimitPeriod: String? = "ENTIRE_PLAN",
    @Json(name = "quote_limit_custom_days") val quoteLimitCustomDays: Int = 30,
    @Json(name = "quote_window_start") val quoteWindowStartIso: String? = null
)
