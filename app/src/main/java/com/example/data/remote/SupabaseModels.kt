// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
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
    @Json(name = "p_device_name") val deviceName: String = "Owner Device",
    @Json(name = "p_contact_numbers") val contactNumbers: String = "",
    @Json(name = "p_contact_email") val contactEmail: String = "",
    @Json(name = "p_state") val state: String = "",
    @Json(name = "p_lga") val lga: String = "",
    @Json(name = "p_market_or_plaza") val marketOrPlaza: String = "",
    @Json(name = "p_latitude") val latitude: Double? = null,
    @Json(name = "p_longitude") val longitude: Double? = null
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
    @Json(name = "p_business_address") val businessAddress: String,
    @Json(name = "p_attendant_name") val attendantName: String = "",
    @Json(name = "p_contact_numbers") val contactNumbers: String = "",
    @Json(name = "p_contact_email") val contactEmail: String = "",
    @Json(name = "p_shop_number") val shopNumber: String = "",
    @Json(name = "p_state") val state: String = "",
    @Json(name = "p_lga") val lga: String = "",
    @Json(name = "p_market_or_plaza") val marketOrPlaza: String = "",
    @Json(name = "p_product_categories") val productCategories: String = "",
    @Json(name = "p_latitude") val latitude: Double? = null,
    @Json(name = "p_longitude") val longitude: Double? = null,
    @Json(name = "p_clear_location_coordinates") val clearLocationCoordinates: Boolean = false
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
    @Json(name = "p_quote_limit_custom_days") val quoteLimitCustomDays: Int = 30,
    @Json(name = "p_attendant_name") val attendantName: String = "",
    @Json(name = "p_contact_numbers") val contactNumbers: String = "",
    @Json(name = "p_contact_email") val contactEmail: String = "",
    @Json(name = "p_shop_number") val shopNumber: String = "",
    @Json(name = "p_state") val state: String = "",
    @Json(name = "p_lga") val lga: String = "",
    @Json(name = "p_market_or_plaza") val marketOrPlaza: String = "",
    @Json(name = "p_product_categories") val productCategories: String = "",
    @Json(name = "p_latitude") val latitude: Double? = null,
    @Json(name = "p_longitude") val longitude: Double? = null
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
    @Json(name = "p_quote_limit_custom_days") val quoteLimitCustomDays: Int? = null,
    @Json(name = "p_attendant_name") val attendantName: String? = null,
    @Json(name = "p_contact_numbers") val contactNumbers: String? = null,
    @Json(name = "p_contact_email") val contactEmail: String? = null,
    @Json(name = "p_shop_number") val shopNumber: String? = null,
    @Json(name = "p_state") val state: String? = null,
    @Json(name = "p_lga") val lga: String? = null,
    @Json(name = "p_market_or_plaza") val marketOrPlaza: String? = null,
    @Json(name = "p_product_categories") val productCategories: String? = null,
    @Json(name = "p_latitude") val latitude: Double? = null,
    @Json(name = "p_longitude") val longitude: Double? = null,
    @Json(name = "p_clear_location_coordinates") val clearLocationCoordinates: Boolean = false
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
    @Json(name = "quote_window_start") val quoteWindowStartIso: String? = null,
    @Json(name = "attendant_name") val attendantName: String? = "",
    @Json(name = "contact_numbers") val contactNumbers: String? = "",
    @Json(name = "contact_email") val contactEmail: String? = "",
    @Json(name = "shop_number") val shopNumber: String? = "",
    @Json(name = "state") val state: String? = "",
    @Json(name = "lga") val lga: String? = "",
    @Json(name = "market_or_plaza") val marketOrPlaza: String? = "",
    @Json(name = "product_categories") val productCategories: String? = "",
    @Json(name = "latitude") val latitude: Double? = null,
    @Json(name = "longitude") val longitude: Double? = null,
    @Json(name = "location_updated_at") val locationUpdatedAtIso: String? = null,
    @Json(name = "plan_tier") val planTier: String? = "FREE",
    @Json(name = "logo_url") val logoUrl: String? = "",
    @Json(name = "whatsapp_number") val whatsappNumber: String? = ""
)

@JsonClass(generateAdapter = true)
data class ListSellerProductsRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String
)

@JsonClass(generateAdapter = true)
data class UpsertSellerProductRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_product_uid") val productUid: String,
    @Json(name = "p_name") val name: String,
    @Json(name = "p_category") val category: String,
    @Json(name = "p_brand_or_spec") val brandOrSpec: String = "",
    @Json(name = "p_sku_code") val skuCode: String = "",
    @Json(name = "p_description") val description: String = "",
    @Json(name = "p_unit_label") val unitLabel: String = "piece",
    @Json(name = "p_price_ngn") val priceNgn: Double = 0.0,
    @Json(name = "p_stock_quantity") val stockQuantity: Int = 0,
    @Json(name = "p_is_available") val isAvailable: Boolean = true,
    @Json(name = "p_is_negotiable") val isNegotiable: Boolean = false,
    @Json(name = "p_min_order_quantity") val minOrderQuantity: Int = 1
)

@JsonClass(generateAdapter = true)
data class DeleteSellerProductRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_product_uid") val productUid: String
)

@JsonClass(generateAdapter = true)
data class SellerProductDto(
    @Json(name = "product_uid") val productUid: String,
    @Json(name = "seller_user_id") val sellerUserId: String,
    @Json(name = "name") val name: String,
    @Json(name = "category") val category: String,
    @Json(name = "brand_or_spec") val brandOrSpec: String? = "",
    @Json(name = "sku_code") val skuCode: String? = "",
    @Json(name = "description") val description: String? = "",
    @Json(name = "unit_label") val unitLabel: String? = "piece",
    @Json(name = "price_ngn") val priceNgn: Double = 0.0,
    @Json(name = "stock_quantity") val stockQuantity: Int = 0,
    @Json(name = "is_available") val isAvailable: Boolean = true,
    @Json(name = "is_negotiable") val isNegotiable: Boolean = false,
    @Json(name = "min_order_quantity") val minOrderQuantity: Int = 1,
    @Json(name = "image_url") val imageUrl: String? = "",
    @Json(name = "created_at") val createdAtIso: String? = null,
    @Json(name = "updated_at") val updatedAtIso: String? = null
)

@JsonClass(generateAdapter = true)
data class PublicDirectoryProvidersRpcRequest(
    @Json(name = "p_role") val role: String? = null,
    @Json(name = "p_state") val state: String? = null,
    @Json(name = "p_lga") val lga: String? = null,
    @Json(name = "p_market_or_plaza") val marketOrPlaza: String? = null,
    @Json(name = "p_category") val category: String? = null,
    @Json(name = "p_search") val search: String? = null
)

@JsonClass(generateAdapter = true)
data class PublicDirectoryProviderDto(
    @Json(name = "id") val id: String,
    @Json(name = "role") val role: String,
    @Json(name = "full_name") val fullName: String? = "",
    @Json(name = "attendant_name") val attendantName: String? = "",
    @Json(name = "business_name") val businessName: String? = "",
    @Json(name = "shop_number") val shopNumber: String? = "",
    @Json(name = "business_phone") val businessPhone: String? = "",
    @Json(name = "contact_numbers") val contactNumbers: String? = "",
    @Json(name = "contact_email") val contactEmail: String? = "",
    @Json(name = "business_address") val businessAddress: String? = "",
    @Json(name = "state") val state: String? = "",
    @Json(name = "lga") val lga: String? = "",
    @Json(name = "market_or_plaza") val marketOrPlaza: String? = "",
    @Json(name = "allowed_verticals") val allowedVerticals: String? = "",
    @Json(name = "product_categories") val productCategories: String? = "",
    @Json(name = "latitude") val latitude: Double? = null,
    @Json(name = "longitude") val longitude: Double? = null,
    @Json(name = "location_updated_at") val locationUpdatedAtIso: String? = null,
    @Json(name = "product_count") val productCount: Int = 0,
    @Json(name = "available_product_count") val availableProductCount: Int = 0,
    @Json(name = "avg_rating") val avgRating: Double = 0.0,
    @Json(name = "rating_count") val ratingCount: Int = 0,
    @Json(name = "updated_at") val updatedAtIso: String? = null,
    @Json(name = "plan_tier") val planTier: String? = "FREE",
    @Json(name = "logo_url") val logoUrl: String? = "",
    @Json(name = "whatsapp_number") val whatsappNumber: String? = ""
)

@JsonClass(generateAdapter = true)
data class PublicDirectoryProductsRpcRequest(
    @Json(name = "p_state") val state: String? = null,
    @Json(name = "p_lga") val lga: String? = null,
    @Json(name = "p_market_or_plaza") val marketOrPlaza: String? = null,
    @Json(name = "p_category") val category: String? = null,
    @Json(name = "p_available_only") val availableOnly: Boolean = false,
    @Json(name = "p_negotiable_only") val negotiableOnly: Boolean = false,
    @Json(name = "p_search") val search: String? = null,
    @Json(name = "p_seller_user_id") val sellerUserId: String? = null,
    @Json(name = "p_sort_by") val sortBy: String = "BEST"
)

@JsonClass(generateAdapter = true)
data class PublicDirectoryProductDto(
    @Json(name = "product_uid") val productUid: String,
    @Json(name = "seller_user_id") val sellerUserId: String,
    @Json(name = "seller_business_name") val sellerBusinessName: String? = "",
    @Json(name = "attendant_name") val attendantName: String? = "",
    @Json(name = "shop_number") val shopNumber: String? = "",
    @Json(name = "business_phone") val businessPhone: String? = "",
    @Json(name = "contact_numbers") val contactNumbers: String? = "",
    @Json(name = "contact_email") val contactEmail: String? = "",
    @Json(name = "business_address") val businessAddress: String? = "",
    @Json(name = "state") val state: String? = "",
    @Json(name = "lga") val lga: String? = "",
    @Json(name = "market_or_plaza") val marketOrPlaza: String? = "",
    @Json(name = "latitude") val latitude: Double? = null,
    @Json(name = "longitude") val longitude: Double? = null,
    @Json(name = "location_updated_at") val locationUpdatedAtIso: String? = null,
    @Json(name = "name") val name: String,
    @Json(name = "category") val category: String,
    @Json(name = "brand_or_spec") val brandOrSpec: String? = "",
    @Json(name = "sku_code") val skuCode: String? = "",
    @Json(name = "description") val description: String? = "",
    @Json(name = "unit_label") val unitLabel: String? = "unit",
    @Json(name = "price_ngn") val priceNgn: Double = 0.0,
    @Json(name = "stock_quantity") val stockQuantity: Int = 0,
    @Json(name = "is_available") val isAvailable: Boolean = true,
    @Json(name = "is_negotiable") val isNegotiable: Boolean = false,
    @Json(name = "min_order_quantity") val minOrderQuantity: Int = 1,
    @Json(name = "product_avg_rating") val productAvgRating: Double = 0.0,
    @Json(name = "product_rating_count") val productRatingCount: Int = 0,
    @Json(name = "seller_avg_rating") val sellerAvgRating: Double = 0.0,
    @Json(name = "seller_rating_count") val sellerRatingCount: Int = 0,
    @Json(name = "updated_at") val updatedAtIso: String? = null,
    @Json(name = "plan_tier") val planTier: String? = "FREE",
    @Json(name = "seller_logo_url") val sellerLogoUrl: String? = "",
    @Json(name = "image_url") val imageUrl: String? = "",
    @Json(name = "whatsapp_number") val whatsappNumber: String? = ""
)

@JsonClass(generateAdapter = true)
data class GetDeviceRaterProfileRpcRequest(
    @Json(name = "p_device_id") val deviceId: String
)

@JsonClass(generateAdapter = true)
data class DeviceRaterProfileDto(
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "display_name") val displayName: String,
    @Json(name = "last_role") val lastRole: String? = "GUEST",
    @Json(name = "ratings_count") val ratingsCount: Int = 0,
    @Json(name = "updated_at") val updatedAtIso: String? = null
)

@JsonClass(generateAdapter = true)
data class GetMyDirectoryRatingRpcRequest(
    @Json(name = "p_device_id") val deviceId: String,
    @Json(name = "p_target_type") val targetType: String,
    @Json(name = "p_target_id") val targetId: String,
    @Json(name = "p_user_id") val userId: String? = null,
    @Json(name = "p_session_token") val sessionToken: String? = null
)

@JsonClass(generateAdapter = true)
data class MyDirectoryRatingDto(
    @Json(name = "rating_id") val ratingId: String,
    @Json(name = "target_type") val targetType: String,
    @Json(name = "target_id") val targetId: String,
    @Json(name = "rater_device_id") val raterDeviceId: String = "",
    @Json(name = "rater_user_id") val raterUserId: String? = null,
    @Json(name = "rater_name") val raterName: String,
    @Json(name = "rater_role") val raterRole: String? = "GUEST",
    @Json(name = "rating") val rating: Int,
    @Json(name = "comment") val comment: String? = "",
    @Json(name = "updated_at") val updatedAtIso: String? = null,
    @Json(name = "is_account_locked") val isAccountLocked: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SubmitDirectoryRatingRpcRequest(
    @Json(name = "p_device_id") val deviceId: String,
    @Json(name = "p_rater_name") val raterName: String,
    @Json(name = "p_target_type") val targetType: String,
    @Json(name = "p_target_id") val targetId: String,
    @Json(name = "p_rating") val rating: Int,
    @Json(name = "p_comment") val comment: String = "",
    @Json(name = "p_user_id") val userId: String? = null,
    @Json(name = "p_session_token") val sessionToken: String? = null,
    @Json(name = "p_target_label") val targetLabel: String = ""
)

@JsonClass(generateAdapter = true)
data class SubmitDirectoryRatingResponseDto(
    @Json(name = "rating_id") val ratingId: String,
    @Json(name = "target_type") val targetType: String,
    @Json(name = "target_id") val targetId: String,
    @Json(name = "rater_device_id") val raterDeviceId: String,
    @Json(name = "rater_name") val raterName: String,
    @Json(name = "rater_role") val raterRole: String? = "GUEST",
    @Json(name = "rating") val rating: Int,
    @Json(name = "comment") val comment: String? = "",
    @Json(name = "avg_rating") val avgRating: Double = 0.0,
    @Json(name = "rating_count") val ratingCount: Int = 0,
    @Json(name = "updated_at") val updatedAtIso: String? = null,
    @Json(name = "is_updated") val isUpdated: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ListDirectoryRatingsRpcRequest(
    @Json(name = "p_target_type") val targetType: String,
    @Json(name = "p_target_id") val targetId: String,
    @Json(name = "p_limit") val limit: Int = 30
)

@JsonClass(generateAdapter = true)
data class DirectoryRatingDto(
    @Json(name = "id") val id: String,
    @Json(name = "target_type") val targetType: String,
    @Json(name = "target_id") val targetId: String,
    @Json(name = "rater_name") val raterName: String,
    @Json(name = "rater_role") val raterRole: String? = "GUEST",
    @Json(name = "rater_device_hint") val raterDeviceHint: String? = "",
    @Json(name = "rating") val rating: Int,
    @Json(name = "comment") val comment: String? = "",
    @Json(name = "avg_rating") val avgRating: Double = 0.0,
    @Json(name = "rating_count") val ratingCount: Int = 0,
    @Json(name = "updated_at") val updatedAtIso: String? = null
)

@JsonClass(generateAdapter = true)
data class ListMyToolListingsRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String
)

@JsonClass(generateAdapter = true)
data class UpsertToolListingRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_listing_uid") val listingUid: String,
    @Json(name = "p_tool_name") val toolName: String,
    @Json(name = "p_category") val category: String = "Tools & Hardware",
    @Json(name = "p_listing_type") val listingType: String = "LEASE",
    @Json(name = "p_tool_condition") val toolCondition: String = "GOOD",
    @Json(name = "p_lease_rate_ngn") val leaseRateNgn: Double = 0.0,
    @Json(name = "p_lease_period") val leasePeriod: String = "DAY",
    @Json(name = "p_sale_price_ngn") val salePriceNgn: Double = 0.0,
    @Json(name = "p_deposit_ngn") val depositNgn: Double = 0.0,
    @Json(name = "p_quantity_available") val quantityAvailable: Int = 1,
    @Json(name = "p_is_available") val isAvailable: Boolean = true,
    @Json(name = "p_is_negotiable") val isNegotiable: Boolean = false,
    @Json(name = "p_description") val description: String = "",
    @Json(name = "p_location_state") val locationState: String = "",
    @Json(name = "p_location_lga") val locationLga: String = "",
    @Json(name = "p_location_area") val locationArea: String = "",
    @Json(name = "p_contact_phone") val contactPhone: String = ""
)

@JsonClass(generateAdapter = true)
data class DeleteToolListingRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_listing_uid") val listingUid: String
)

@JsonClass(generateAdapter = true)
data class PublicBrowseToolListingsRpcRequest(
    @Json(name = "p_listing_type") val listingType: String? = null,
    @Json(name = "p_category") val category: String? = null,
    @Json(name = "p_state") val state: String? = null,
    @Json(name = "p_lga") val lga: String? = null,
    @Json(name = "p_available_only") val availableOnly: Boolean = true,
    @Json(name = "p_search") val search: String? = null
)

@JsonClass(generateAdapter = true)
data class ToolListingDto(
    @Json(name = "listing_uid") val listingUid: String,
    @Json(name = "owner_user_id") val ownerUserId: String,
    @Json(name = "tool_name") val toolName: String,
    @Json(name = "category") val category: String? = "Tools & Hardware",
    @Json(name = "listing_type") val listingType: String? = "LEASE",
    @Json(name = "tool_condition") val toolCondition: String? = "GOOD",
    @Json(name = "lease_rate_ngn") val leaseRateNgn: Double = 0.0,
    @Json(name = "lease_period") val leasePeriod: String? = "DAY",
    @Json(name = "sale_price_ngn") val salePriceNgn: Double = 0.0,
    @Json(name = "deposit_ngn") val depositNgn: Double = 0.0,
    @Json(name = "quantity_available") val quantityAvailable: Int = 1,
    @Json(name = "is_available") val isAvailable: Boolean = true,
    @Json(name = "is_negotiable") val isNegotiable: Boolean = false,
    @Json(name = "description") val description: String? = "",
    @Json(name = "location_state") val locationState: String? = "",
    @Json(name = "location_lga") val locationLga: String? = "",
    @Json(name = "location_area") val locationArea: String? = "",
    @Json(name = "contact_phone") val contactPhone: String? = "",
    @Json(name = "image_url") val imageUrl: String? = "",
    @Json(name = "created_at") val createdAtIso: String? = null,
    @Json(name = "updated_at") val updatedAtIso: String? = null
)

@JsonClass(generateAdapter = true)
data class PublicToolListingDto(
    @Json(name = "listing_uid") val listingUid: String,
    @Json(name = "owner_user_id") val ownerUserId: String,
    @Json(name = "owner_business_name") val ownerBusinessName: String? = "",
    @Json(name = "owner_full_name") val ownerFullName: String? = "",
    @Json(name = "owner_role") val ownerRole: String? = "ARTISAN",
    @Json(name = "owner_phone") val ownerPhone: String? = "",
    @Json(name = "owner_email") val ownerEmail: String? = "",
    @Json(name = "owner_market_or_plaza") val ownerMarketOrPlaza: String? = "",
    @Json(name = "owner_latitude") val ownerLatitude: Double? = null,
    @Json(name = "owner_longitude") val ownerLongitude: Double? = null,
    @Json(name = "tool_name") val toolName: String,
    @Json(name = "category") val category: String? = "Tools & Hardware",
    @Json(name = "listing_type") val listingType: String? = "LEASE",
    @Json(name = "tool_condition") val toolCondition: String? = "GOOD",
    @Json(name = "lease_rate_ngn") val leaseRateNgn: Double = 0.0,
    @Json(name = "lease_period") val leasePeriod: String? = "DAY",
    @Json(name = "sale_price_ngn") val salePriceNgn: Double = 0.0,
    @Json(name = "deposit_ngn") val depositNgn: Double = 0.0,
    @Json(name = "quantity_available") val quantityAvailable: Int = 1,
    @Json(name = "is_available") val isAvailable: Boolean = true,
    @Json(name = "is_negotiable") val isNegotiable: Boolean = false,
    @Json(name = "description") val description: String? = "",
    @Json(name = "location_state") val locationState: String? = "",
    @Json(name = "location_lga") val locationLga: String? = "",
    @Json(name = "location_area") val locationArea: String? = "",
    @Json(name = "contact_phone") val contactPhone: String? = "",
    @Json(name = "updated_at") val updatedAtIso: String? = null,
    @Json(name = "plan_tier") val planTier: String? = "FREE",
    @Json(name = "owner_logo_url") val ownerLogoUrl: String? = "",
    @Json(name = "image_url") val imageUrl: String? = "",
    @Json(name = "owner_whatsapp") val ownerWhatsapp: String? = ""
)

@JsonClass(generateAdapter = true)
data class AdminSetUserPlanTierRpcRequest(
    @Json(name = "p_admin_id") val adminId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_target_user_id") val targetUserId: String,
    @Json(name = "p_plan_tier") val planTier: String
)

@JsonClass(generateAdapter = true)
data class UpdateMyLogoRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_logo_url") val logoUrl: String
)

@JsonClass(generateAdapter = true)
data class UpdateMyWhatsappRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_whatsapp_number") val whatsappNumber: String
)

@JsonClass(generateAdapter = true)
data class UpdateSellerProductImageRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_product_uid") val productUid: String,
    @Json(name = "p_image_url") val imageUrl: String
)

@JsonClass(generateAdapter = true)
data class UpdateToolListingImageRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_listing_uid") val listingUid: String,
    @Json(name = "p_image_url") val imageUrl: String
)

@JsonClass(generateAdapter = true)
data class AdminListAdvertsRpcRequest(
    @Json(name = "p_admin_id") val adminId: String,
    @Json(name = "p_session_token") val sessionToken: String
)

@JsonClass(generateAdapter = true)
data class AdminUpsertAdvertRpcRequest(
    @Json(name = "p_admin_id") val adminId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_advert_uid") val id: String,
    @Json(name = "p_owner_user_id") val advertiserUserId: String? = null,
    @Json(name = "p_business_name") val advertiserBusinessName: String = "",
    @Json(name = "p_title") val title: String,
    @Json(name = "p_subtitle") val subtitle: String = "",
    @Json(name = "p_placement") val placement: String = "ALL",
    @Json(name = "p_banner_image_url") val bannerImageUrl: String = "",
    @Json(name = "p_target_url") val targetUrl: String = "",
    @Json(name = "p_contact_phone") val contactPhone: String = "",
    @Json(name = "p_plan_price_ngn") val priceNgn: Double = 0.0,
    @Json(name = "p_start_iso") val startIso: String,
    @Json(name = "p_end_iso") val endIso: String,
    @Json(name = "p_priority") val priority: Int = 0,
    @Json(name = "p_is_active") val isActive: Boolean = true,
    @Json(name = "p_notes") val notes: String = "",
    @Json(name = "p_ad_tier") val adTier: String = "ALL_USERS",
    @Json(name = "p_target_audience") val targetAudience: String = "ALL",
    @Json(name = "p_target_vertical") val targetVertical: String = "",
    @Json(name = "p_target_state") val targetState: String = "",
    @Json(name = "p_target_lga") val targetLga: String = "",
    @Json(name = "p_target_place") val targetPlace: String = "",
    @Json(name = "p_contact_whatsapp") val contactWhatsapp: String = ""
)

@JsonClass(generateAdapter = true)
data class AdminDeleteAdvertRpcRequest(
    @Json(name = "p_admin_id") val adminId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_advert_uid") val id: String
)

@JsonClass(generateAdapter = true)
data class PublicListActiveAdvertsRpcRequest(
    @Json(name = "p_placement") val placement: String? = null,
    @Json(name = "p_is_registered") val isRegistered: Boolean = false,
    @Json(name = "p_viewer_role") val viewerRole: String? = null,
    @Json(name = "p_vertical") val vertical: String? = null,
    @Json(name = "p_state") val state: String? = null,
    @Json(name = "p_lga") val lga: String? = null,
    @Json(name = "p_place") val place: String? = null
)

@JsonClass(generateAdapter = true)
data class AdvertSubscriptionDto(
    @Json(name = "advert_uid") val id: String,
    @Json(name = "owner_user_id") val advertiserUserId: String? = null,
    @Json(name = "business_name") val advertiserBusinessName: String? = "",
    @Json(name = "title") val title: String,
    @Json(name = "subtitle") val subtitle: String? = "",
    @Json(name = "placement") val placement: String? = "ALL",
    @Json(name = "ad_tier") val adTier: String? = "ALL_USERS",
    @Json(name = "target_audience") val targetAudience: String? = "ALL",
    @Json(name = "target_vertical") val targetVertical: String? = "",
    @Json(name = "target_state") val targetState: String? = "",
    @Json(name = "target_lga") val targetLga: String? = "",
    @Json(name = "target_place") val targetPlace: String? = "",
    @Json(name = "banner_image_url") val bannerImageUrl: String? = "",
    @Json(name = "target_url") val targetUrl: String? = "",
    @Json(name = "contact_phone") val contactPhone: String? = "",
    @Json(name = "contact_whatsapp") val contactWhatsapp: String? = "",
    @Json(name = "plan_price_ngn") val priceNgn: Double = 0.0,
    @Json(name = "start_at") val startIso: String? = null,
    @Json(name = "end_at") val endIso: String? = null,
    @Json(name = "priority") val priority: Int = 0,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "notes") val notes: String? = "",
    @Json(name = "updated_at") val updatedAtIso: String? = null
)

// Section 23: Role-Based Plans (Bulk CSV Import, Price Alerts, Flash Deals — NO instant replies)

@JsonClass(generateAdapter = true)
data class BulkSellerProductItemDto(
    @Json(name = "product_uid") val productUid: String = "",
    @Json(name = "name") val name: String,
    @Json(name = "category") val category: String = "General Building Materials",
    @Json(name = "brand_or_spec") val brandOrSpec: String = "",
    @Json(name = "sku_code") val skuCode: String = "",
    @Json(name = "unit_label") val unitLabel: String = "piece",
    @Json(name = "price_ngn") val priceNgn: Double = 0.0,
    @Json(name = "stock_quantity") val stockQuantity: Int = 0,
    @Json(name = "is_available") val isAvailable: Boolean = true,
    @Json(name = "is_negotiable") val isNegotiable: Boolean = false
)

@JsonClass(generateAdapter = true)
data class BulkUpsertSellerProductsRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_items") val items: List<BulkSellerProductItemDto>
)

@JsonClass(generateAdapter = true)
data class BulkUpsertSellerProductsResponseDto(
    @Json(name = "imported_count") val importedCount: Int = 0,
    @Json(name = "updated_count") val updatedCount: Int = 0,
    @Json(name = "price_changes_logged") val priceChangesLogged: Int = 0
)

@JsonClass(generateAdapter = true)
data class UpsertPriceAlertRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_alert_uid") val alertUid: String = "",
    @Json(name = "p_material_keyword") val materialKeyword: String,
    @Json(name = "p_category") val category: String = "",
    @Json(name = "p_state") val state: String = "",
    @Json(name = "p_lga") val lga: String = "",
    @Json(name = "p_target_max_price_ngn") val targetMaxPriceNgn: Double? = null,
    @Json(name = "p_is_active") val isActive: Boolean = true
)

@JsonClass(generateAdapter = true)
data class ListMyPriceAlertsRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String
)

@JsonClass(generateAdapter = true)
data class DeletePriceAlertRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_alert_uid") val alertUid: String
)

@JsonClass(generateAdapter = true)
data class ListMatchingPriceChangesRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_limit") val limit: Int = 30
)

@JsonClass(generateAdapter = true)
data class PriceAlertDto(
    @Json(name = "alert_uid") val alertUid: String,
    @Json(name = "material_keyword") val materialKeyword: String? = "",
    @Json(name = "category") val category: String? = "",
    @Json(name = "state") val state: String? = "",
    @Json(name = "lga") val lga: String? = "",
    @Json(name = "target_max_price_ngn") val targetMaxPriceNgn: Double? = null,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "updated_at") val updatedAtIso: String? = null
)

@JsonClass(generateAdapter = true)
data class PriceChangeEventDto(
    @Json(name = "id") val id: String,
    @Json(name = "product_uid") val productUid: String,
    @Json(name = "seller_user_id") val sellerUserId: String,
    @Json(name = "seller_business_name") val sellerBusinessName: String? = "",
    @Json(name = "product_name") val productName: String,
    @Json(name = "category") val category: String? = "",
    @Json(name = "state") val state: String? = "",
    @Json(name = "lga") val lga: String? = "",
    @Json(name = "old_price_ngn") val oldPriceNgn: Double = 0.0,
    @Json(name = "new_price_ngn") val newPriceNgn: Double = 0.0,
    @Json(name = "unit_label") val unitLabel: String? = "piece",
    @Json(name = "changed_at") val changedAtIso: String? = null
)

@JsonClass(generateAdapter = true)
data class UpsertFlashDealRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_deal_uid") val dealUid: String = "",
    @Json(name = "p_title") val title: String,
    @Json(name = "p_category") val category: String = "General Building Materials",
    @Json(name = "p_original_price_ngn") val originalPriceNgn: Double = 0.0,
    @Json(name = "p_promo_price_ngn") val promoPriceNgn: Double = 0.0,
    @Json(name = "p_unit_label") val unitLabel: String = "unit",
    @Json(name = "p_description") val description: String = "",
    @Json(name = "p_image_url") val imageUrl: String = "",
    @Json(name = "p_duration_days") val durationDays: Int = 7,
    @Json(name = "p_is_active") val isActive: Boolean = true
)

@JsonClass(generateAdapter = true)
data class ListMyFlashDealsRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String
)

@JsonClass(generateAdapter = true)
data class DeleteFlashDealRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_deal_uid") val dealUid: String
)

@JsonClass(generateAdapter = true)
data class PublicListActiveFlashDealsRpcRequest(
    @Json(name = "p_state") val state: String? = null,
    @Json(name = "p_category") val category: String? = null,
    @Json(name = "p_seller_user_id") val sellerUserId: String? = null
)

@JsonClass(generateAdapter = true)
data class FlashDealDto(
    @Json(name = "deal_uid") val dealUid: String,
    @Json(name = "seller_user_id") val sellerUserId: String,
    @Json(name = "seller_business_name") val sellerBusinessName: String? = "",
    @Json(name = "seller_phone") val sellerPhone: String? = "",
    @Json(name = "seller_whatsapp") val sellerWhatsapp: String? = "",
    @Json(name = "state") val state: String? = "",
    @Json(name = "lga") val lga: String? = "",
    @Json(name = "market_or_plaza") val marketOrPlaza: String? = "",
    @Json(name = "plan_tier") val planTier: String? = "FREE",
    @Json(name = "seller_logo_url") val sellerLogoUrl: String? = "",
    @Json(name = "title") val title: String,
    @Json(name = "category") val category: String? = "General Building Materials",
    @Json(name = "original_price_ngn") val originalPriceNgn: Double = 0.0,
    @Json(name = "promo_price_ngn") val promoPriceNgn: Double = 0.0,
    @Json(name = "unit_label") val unitLabel: String? = "unit",
    @Json(name = "description") val description: String? = "",
    @Json(name = "image_url") val imageUrl: String? = "",
    @Json(name = "start_at") val startAtIso: String? = null,
    @Json(name = "end_at") val endAtIso: String? = null,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "updated_at") val updatedAtIso: String? = null
)

// Section 24: Admin-Configurable Plans, Blurred Portfolio Samples, About Us CMS & Advert Packages

@JsonClass(generateAdapter = true)
data class ListSubscriptionPlansRpcRequest(
    @Json(name = "p_include_inactive") val includeInactive: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SubscriptionPlanDto(
    @Json(name = "plan_uid") val planUid: String,
    @Json(name = "role_group") val roleGroup: String? = "ARTISAN_ENGINEER",
    @Json(name = "plan_tier") val planTier: String? = "FREE",
    @Json(name = "plan_name") val planName: String,
    @Json(name = "tagline") val tagline: String? = "",
    @Json(name = "price_ngn") val priceNgn: Double = 0.0,
    @Json(name = "duration_days") val durationDays: Int = 30,
    @Json(name = "max_quotes") val maxQuotes: Int = 2,
    @Json(name = "max_devices") val maxDevices: Int = 1,
    @Json(name = "can_edit_dp") val canEditDp: Boolean = false,
    @Json(name = "sample_image_slots") val sampleImageSlots: Int = 0,
    @Json(name = "can_bulk_csv") val canBulkCsv: Boolean = false,
    @Json(name = "can_flash_deals") val canFlashDeals: Boolean = false,
    @Json(name = "can_price_alerts") val canPriceAlerts: Boolean = false,
    @Json(name = "can_list_tools") val canListTools: Boolean = false,
    @Json(name = "search_priority_boost") val searchPriorityBoost: Int = 0,
    @Json(name = "verified_badge") val verifiedBadge: Boolean = false,
    @Json(name = "custom_pdf_logo") val customPdfLogo: Boolean = false,
    @Json(name = "benefits_text") val benefitsText: String? = "",
    @Json(name = "is_trial_plan") val isTrialPlan: Boolean = false,
    @Json(name = "is_default_free") val isDefaultFree: Boolean = false,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "sort_order") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class AdminUpsertSubscriptionPlanRpcRequest(
    @Json(name = "p_admin_id") val adminId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_plan_uid") val planUid: String,
    @Json(name = "p_role_group") val roleGroup: String,
    @Json(name = "p_plan_tier") val planTier: String,
    @Json(name = "p_plan_name") val planName: String,
    @Json(name = "p_tagline") val tagline: String = "",
    @Json(name = "p_price_ngn") val priceNgn: Double = 0.0,
    @Json(name = "p_duration_days") val durationDays: Int = 30,
    @Json(name = "p_max_quotes") val maxQuotes: Int = -1,
    @Json(name = "p_max_devices") val maxDevices: Int = 1,
    @Json(name = "p_can_edit_dp") val canEditDp: Boolean = false,
    @Json(name = "p_sample_image_slots") val sampleImageSlots: Int = 0,
    @Json(name = "p_can_bulk_csv") val canBulkCsv: Boolean = false,
    @Json(name = "p_can_flash_deals") val canFlashDeals: Boolean = false,
    @Json(name = "p_can_price_alerts") val canPriceAlerts: Boolean = false,
    @Json(name = "p_can_list_tools") val canListTools: Boolean = false,
    @Json(name = "p_search_priority_boost") val searchPriorityBoost: Int = 0,
    @Json(name = "p_verified_badge") val verifiedBadge: Boolean = false,
    @Json(name = "p_custom_pdf_logo") val customPdfLogo: Boolean = false,
    @Json(name = "p_benefits_text") val benefitsText: String = "",
    @Json(name = "p_is_trial_plan") val isTrialPlan: Boolean = false,
    @Json(name = "p_is_default_free") val isDefaultFree: Boolean = false,
    @Json(name = "p_is_active") val isActive: Boolean = true,
    @Json(name = "p_sort_order") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class AdminDeleteSubscriptionPlanRpcRequest(
    @Json(name = "p_admin_id") val adminId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_plan_uid") val planUid: String
)

@JsonClass(generateAdapter = true)
data class ListPublicPortfolioSamplesRpcRequest(
    @Json(name = "p_owner_user_id") val ownerUserId: String
)

@JsonClass(generateAdapter = true)
data class ListMyPortfolioSamplesRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String
)

@JsonClass(generateAdapter = true)
data class AddPortfolioSampleRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_title") val title: String,
    @Json(name = "p_image_url") val imageUrl: String,
    @Json(name = "p_category") val category: String = "WORK_SAMPLE",
    @Json(name = "p_caption") val caption: String = ""
)

@JsonClass(generateAdapter = true)
data class DeletePortfolioSampleRpcRequest(
    @Json(name = "p_user_id") val userId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_sample_uid") val sampleUid: String
)

@JsonClass(generateAdapter = true)
data class PortfolioSampleDto(
    @Json(name = "sample_uid") val sampleUid: String,
    @Json(name = "owner_user_id") val ownerUserId: String,
    @Json(name = "title") val title: String? = "",
    @Json(name = "category") val category: String? = "WORK_SAMPLE",
    @Json(name = "image_url") val imageUrl: String,
    @Json(name = "caption") val caption: String? = "",
    @Json(name = "is_blurred") val isBlurred: Boolean = false,
    @Json(name = "sort_order") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class AboutPageContentDto(
    @Json(name = "company_name") val companyName: String? = "SiteSabi",
    @Json(name = "hero_headline") val heroHeadline: String? = "",
    @Json(name = "hero_subheadline") val heroSubheadline: String? = "",
    @Json(name = "mission") val mission: String? = "",
    @Json(name = "vision") val vision: String? = "",
    @Json(name = "executive_story") val executiveStory: String? = "",
    @Json(name = "market_opportunity") val marketOpportunity: String? = "",
    @Json(name = "goals_json") val goalsJson: String? = "[]",
    @Json(name = "core_values_json") val coreValuesJson: String? = "[]",
    @Json(name = "metrics_json") val metricsJson: String? = "[]",
    @Json(name = "team_json") val teamJson: String? = "[]",
    @Json(name = "investor_pitch") val investorPitch: String? = "",
    @Json(name = "partner_cta_headline") val partnerCtaHeadline: String? = "",
    @Json(name = "partner_cta_body") val partnerCtaBody: String? = "",
    @Json(name = "official_whatsapp") val officialWhatsapp: String? = "07043979846",
    @Json(name = "official_phone") val officialPhone: String? = "07019923947",
    @Json(name = "official_email") val officialEmail: String? = "",
    @Json(name = "headquarters") val headquarters: String? = "Nigeria"
)

@JsonClass(generateAdapter = true)
data class AdminUpdateAboutPageContentRpcRequest(
    @Json(name = "p_admin_id") val adminId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_company_name") val companyName: String,
    @Json(name = "p_hero_headline") val heroHeadline: String,
    @Json(name = "p_hero_subheadline") val heroSubheadline: String,
    @Json(name = "p_mission") val mission: String,
    @Json(name = "p_vision") val vision: String,
    @Json(name = "p_executive_story") val executiveStory: String,
    @Json(name = "p_market_opportunity") val marketOpportunity: String,
    @Json(name = "p_goals_json") val goalsJson: String,
    @Json(name = "p_core_values_json") val coreValuesJson: String,
    @Json(name = "p_metrics_json") val metricsJson: String,
    @Json(name = "p_team_json") val teamJson: String,
    @Json(name = "p_investor_pitch") val investorPitch: String,
    @Json(name = "p_partner_cta_headline") val partnerCtaHeadline: String,
    @Json(name = "p_partner_cta_body") val partnerCtaBody: String,
    @Json(name = "p_official_whatsapp") val officialWhatsapp: String,
    @Json(name = "p_official_phone") val officialPhone: String,
    @Json(name = "p_official_email") val officialEmail: String = "",
    @Json(name = "p_headquarters") val headquarters: String = "Nigeria"
)

@JsonClass(generateAdapter = true)
data class ListAdvertPackagesRpcRequest(
    @Json(name = "p_include_inactive") val includeInactive: Boolean = false
)

@JsonClass(generateAdapter = true)
data class AdvertPackageDto(
    @Json(name = "package_uid") val packageUid: String,
    @Json(name = "package_name") val packageName: String,
    @Json(name = "ad_tier") val adTier: String? = "ALL_USERS",
    @Json(name = "target_audience") val targetAudience: String? = "ALL",
    @Json(name = "scope_type") val scopeType: String? = "STATE",
    @Json(name = "target_vertical") val targetVertical: String? = "ALL",
    @Json(name = "description") val description: String? = "",
    @Json(name = "price_ngn") val priceNgn: Double = 0.0,
    @Json(name = "duration_days") val durationDays: Int = 30,
    @Json(name = "max_slots") val maxSlots: Int = 1,
    @Json(name = "benefits_text") val benefitsText: String? = "",
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "sort_order") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class AdminUpsertAdvertPackageRpcRequest(
    @Json(name = "p_admin_id") val adminId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_package_uid") val packageUid: String,
    @Json(name = "p_package_name") val packageName: String,
    @Json(name = "p_ad_tier") val adTier: String = "ALL_USERS",
    @Json(name = "p_target_audience") val targetAudience: String = "ALL",
    @Json(name = "p_scope_type") val scopeType: String = "STATE",
    @Json(name = "p_target_vertical") val targetVertical: String = "ALL",
    @Json(name = "p_description") val description: String = "",
    @Json(name = "p_price_ngn") val priceNgn: Double = 0.0,
    @Json(name = "p_duration_days") val durationDays: Int = 30,
    @Json(name = "p_max_slots") val maxSlots: Int = 1,
    @Json(name = "p_benefits_text") val benefitsText: String = "",
    @Json(name = "p_is_active") val isActive: Boolean = true,
    @Json(name = "p_sort_order") val sortOrder: Int = 0
)

@JsonClass(generateAdapter = true)
data class AdminDeleteAdvertPackageRpcRequest(
    @Json(name = "p_admin_id") val adminId: String,
    @Json(name = "p_session_token") val sessionToken: String,
    @Json(name = "p_package_uid") val packageUid: String
)

@JsonClass(generateAdapter = true)
data class PublicDirectoryLocationsRpcRequest(
    @Json(name = "p_state") val state: String? = null,
    @Json(name = "p_lga") val lga: String? = null
)

@JsonClass(generateAdapter = true)
data class DirectoryLocationSummaryDto(
    @Json(name = "state") val state: String? = "",
    @Json(name = "lga") val lga: String? = "",
    @Json(name = "market_or_plaza") val marketOrPlaza: String? = "",
    @Json(name = "provider_count") val providerCount: Int = 0
)



