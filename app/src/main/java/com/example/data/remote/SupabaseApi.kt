// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface SupabaseApi {

    @POST("rest/v1/rpc/has_any_admin")
    suspend fun hasAnyAdmin(@Body emptyBody: Map<String, String> = emptyMap()): Response<Boolean>

    @POST("rest/v1/rpc/bootstrap_first_admin")
    suspend fun bootstrapFirstAdmin(@Body request: BootstrapAdminRpcRequest): Response<List<SupabaseUserDto>>

    @POST("rest/v1/rpc/bootstrap_first_admin")
    suspend fun bootstrapFirstAdminWithParams(@Body params: Map<String, String>): Response<List<SupabaseUserDto>>

    @POST("rest/v1/rpc/login_user")
    suspend fun loginUser(@Body request: LoginRpcRequest): Response<List<SupabaseUserDto>>

    @POST("rest/v1/rpc/login_user")
    suspend fun loginUserWithParams(@Body params: Map<String, String>): Response<List<SupabaseUserDto>>

    @POST("rest/v1/rpc/refresh_my_profile")
    suspend fun refreshMyProfile(@Body request: RefreshProfileRpcRequest): Response<List<SupabaseUserDto>>

    @POST("rest/v1/rpc/update_my_branding")
    suspend fun updateMyBranding(@Body request: UpdateBrandingRpcRequest): Response<List<SupabaseUserDto>>

    @POST("rest/v1/rpc/update_my_branding")
    suspend fun updateMyBrandingWithParams(@Body params: Map<String, @JvmSuppressWildcards Any?>): Response<List<SupabaseUserDto>>

    @POST("rest/v1/rpc/change_my_password")
    suspend fun changeMyPassword(@Body request: ChangeMyPasswordRpcRequest): Response<Boolean>

    @POST("rest/v1/rpc/admin_list_users")
    suspend fun adminListUsers(@Body request: AdminListUsersRpcRequest): Response<List<SupabaseUserDto>>

    @POST("rest/v1/rpc/admin_create_user")
    suspend fun adminCreateUser(@Body request: AdminCreateUserRpcRequest): Response<List<SupabaseUserDto>>

    @POST("rest/v1/rpc/admin_create_user")
    suspend fun adminCreateUserWithParams(@Body params: Map<String, @JvmSuppressWildcards Any?>): Response<List<SupabaseUserDto>>

    @POST("rest/v1/rpc/admin_update_subscription")
    suspend fun adminUpdateSubscription(@Body request: AdminUpdateSubscriptionRpcRequest): Response<List<SupabaseUserDto>>

    @POST("rest/v1/rpc/admin_update_subscription")
    suspend fun adminUpdateSubscriptionWithParams(@Body params: Map<String, @JvmSuppressWildcards Any?>): Response<List<SupabaseUserDto>>

    @POST("rest/v1/rpc/admin_reset_user_password")
    suspend fun adminResetUserPassword(@Body request: AdminResetPasswordRpcRequest): Response<Boolean>

    @POST("rest/v1/rpc/admin_revoke_user_devices")
    suspend fun adminRevokeUserDevices(@Body request: AdminRevokeDevicesRpcRequest): Response<Boolean>

    @POST("rest/v1/rpc/increment_my_quote_usage")
    suspend fun incrementMyQuoteUsage(@Body request: IncrementQuoteUsageRpcRequest): Response<List<SupabaseUserDto>>

    @POST("rest/v1/rpc/get_subscription_payment_settings")
    suspend fun getSubscriptionPaymentSettings(
        @Body emptyBody: Map<String, String> = emptyMap()
    ): Response<List<PlatformSubscriptionSettingsDto>>

    @POST("rest/v1/rpc/admin_update_subscription_settings")
    suspend fun adminUpdateSubscriptionSettings(
        @Body request: AdminUpdateSubscriptionSettingsRpcRequest
    ): Response<List<PlatformSubscriptionSettingsDto>>

    @POST("rest/v1/rpc/admin_update_subscription_settings")
    suspend fun adminUpdateSubscriptionSettingsWithParams(
        @Body params: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<PlatformSubscriptionSettingsDto>>

    @POST("rest/v1/rpc/list_my_seller_products")
    suspend fun listMySellerProducts(
        @Body request: ListSellerProductsRpcRequest
    ): Response<List<SellerProductDto>>

    @POST("rest/v1/rpc/upsert_my_seller_product")
    suspend fun upsertMySellerProduct(
        @Body request: UpsertSellerProductRpcRequest
    ): Response<List<SellerProductDto>>

    @POST("rest/v1/rpc/delete_my_seller_product")
    suspend fun deleteMySellerProduct(
        @Body request: DeleteSellerProductRpcRequest
    ): Response<Boolean>

    @POST("rest/v1/rpc/public_directory_providers")
    suspend fun publicDirectoryProviders(
        @Body request: PublicDirectoryProvidersRpcRequest
    ): Response<List<PublicDirectoryProviderDto>>

    @POST("rest/v1/rpc/public_directory_products")
    suspend fun publicDirectoryProducts(
        @Body request: PublicDirectoryProductsRpcRequest
    ): Response<List<PublicDirectoryProductDto>>

    @POST("rest/v1/rpc/public_directory_products")
    suspend fun publicDirectoryProductsWithParams(
        @Body params: Map<String, @JvmSuppressWildcards Any?>
    ): Response<List<PublicDirectoryProductDto>>

    @POST("rest/v1/rpc/get_device_rater_profile")
    suspend fun getDeviceRaterProfile(
        @Body request: GetDeviceRaterProfileRpcRequest
    ): Response<List<DeviceRaterProfileDto>>

    @POST("rest/v1/rpc/get_my_directory_rating")
    suspend fun getMyDirectoryRating(
        @Body request: GetMyDirectoryRatingRpcRequest
    ): Response<List<MyDirectoryRatingDto>>

    @POST("rest/v1/rpc/submit_directory_rating")
    suspend fun submitDirectoryRating(
        @Body request: SubmitDirectoryRatingRpcRequest
    ): Response<List<SubmitDirectoryRatingResponseDto>>

    @POST("rest/v1/rpc/list_directory_ratings")
    suspend fun listDirectoryRatings(
        @Body request: ListDirectoryRatingsRpcRequest
    ): Response<List<DirectoryRatingDto>>

    @POST("rest/v1/rpc/list_my_tool_listings")
    suspend fun listMyToolListings(
        @Body request: ListMyToolListingsRpcRequest
    ): Response<List<ToolListingDto>>

    @POST("rest/v1/rpc/upsert_tool_listing")
    suspend fun upsertToolListing(
        @Body request: UpsertToolListingRpcRequest
    ): Response<List<ToolListingDto>>

    @POST("rest/v1/rpc/delete_tool_listing")
    suspend fun deleteToolListing(
        @Body request: DeleteToolListingRpcRequest
    ): Response<Boolean>

    @POST("rest/v1/rpc/public_browse_tool_listings")
    suspend fun publicBrowseToolListings(
        @Body request: PublicBrowseToolListingsRpcRequest
    ): Response<List<PublicToolListingDto>>

    @POST("rest/v1/rpc/admin_set_user_plan_tier")
    suspend fun adminSetUserPlanTier(
        @Body request: AdminSetUserPlanTierRpcRequest
    ): Response<List<SupabaseUserDto>>

    @POST("rest/v1/rpc/update_my_logo")
    suspend fun updateMyLogo(
        @Body request: UpdateMyLogoRpcRequest
    ): Response<List<SupabaseUserDto>>

    @POST("rest/v1/rpc/update_seller_product_image")
    suspend fun updateSellerProductImage(
        @Body request: UpdateSellerProductImageRpcRequest
    ): Response<List<SellerProductDto>>

    @POST("rest/v1/rpc/update_tool_listing_image")
    suspend fun updateToolListingImage(
        @Body request: UpdateToolListingImageRpcRequest
    ): Response<List<ToolListingDto>>

    @POST("rest/v1/rpc/admin_list_adverts")
    suspend fun adminListAdverts(
        @Body request: AdminListAdvertsRpcRequest
    ): Response<List<AdvertSubscriptionDto>>

    @POST("rest/v1/rpc/admin_upsert_advert")
    suspend fun adminUpsertAdvert(
        @Body request: AdminUpsertAdvertRpcRequest
    ): Response<List<AdvertSubscriptionDto>>

    @POST("rest/v1/rpc/admin_delete_advert")
    suspend fun adminDeleteAdvert(
        @Body request: AdminDeleteAdvertRpcRequest
    ): Response<Boolean>

    @POST("rest/v1/rpc/public_list_active_adverts")
    suspend fun publicListActiveAdverts(
        @Body request: PublicListActiveAdvertsRpcRequest
    ): Response<List<AdvertSubscriptionDto>>

    @POST("rest/v1/rpc/update_my_whatsapp_number")
    suspend fun updateMyWhatsappNumber(
        @Body request: UpdateMyWhatsappRpcRequest
    ): Response<String>

    @POST("rest/v1/rpc/bulk_upsert_seller_products")
    suspend fun bulkUpsertSellerProducts(
        @Body request: BulkUpsertSellerProductsRpcRequest
    ): Response<List<BulkUpsertSellerProductsResponseDto>>

    @POST("rest/v1/rpc/upsert_price_alert")
    suspend fun upsertPriceAlert(
        @Body request: UpsertPriceAlertRpcRequest
    ): Response<List<PriceAlertDto>>

    @POST("rest/v1/rpc/list_my_price_alerts")
    suspend fun listMyPriceAlerts(
        @Body request: ListMyPriceAlertsRpcRequest
    ): Response<List<PriceAlertDto>>

    @POST("rest/v1/rpc/delete_price_alert")
    suspend fun deletePriceAlert(
        @Body request: DeletePriceAlertRpcRequest
    ): Response<Boolean>

    @POST("rest/v1/rpc/list_matching_price_changes")
    suspend fun listMatchingPriceChanges(
        @Body request: ListMatchingPriceChangesRpcRequest
    ): Response<List<PriceChangeEventDto>>

    @POST("rest/v1/rpc/upsert_flash_deal")
    suspend fun upsertFlashDeal(
        @Body request: UpsertFlashDealRpcRequest
    ): Response<List<FlashDealDto>>

    @POST("rest/v1/rpc/list_my_flash_deals")
    suspend fun listMyFlashDeals(
        @Body request: ListMyFlashDealsRpcRequest
    ): Response<List<FlashDealDto>>

    @POST("rest/v1/rpc/delete_flash_deal")
    suspend fun deleteFlashDeal(
        @Body request: DeleteFlashDealRpcRequest
    ): Response<Boolean>

    @POST("rest/v1/rpc/public_list_active_flash_deals")
    suspend fun publicListActiveFlashDeals(
        @Body request: PublicListActiveFlashDealsRpcRequest
    ): Response<List<FlashDealDto>>

    // Section 24: Admin-Configurable Subscription Plans, Portfolio Samples, About Us CMS & Advert Packages
    @POST("rest/v1/rpc/list_subscription_plans")
    suspend fun listSubscriptionPlans(
        @Body request: ListSubscriptionPlansRpcRequest
    ): Response<List<SubscriptionPlanDto>>

    @POST("rest/v1/rpc/admin_upsert_subscription_plan")
    suspend fun adminUpsertSubscriptionPlan(
        @Body request: AdminUpsertSubscriptionPlanRpcRequest
    ): Response<List<SubscriptionPlanDto>>

    @POST("rest/v1/rpc/admin_delete_subscription_plan")
    suspend fun adminDeleteSubscriptionPlan(
        @Body request: AdminDeleteSubscriptionPlanRpcRequest
    ): Response<Boolean>

    @POST("rest/v1/rpc/list_public_portfolio_samples")
    suspend fun listPublicPortfolioSamples(
        @Body request: ListPublicPortfolioSamplesRpcRequest
    ): Response<List<PortfolioSampleDto>>

    @POST("rest/v1/rpc/list_my_portfolio_samples")
    suspend fun listMyPortfolioSamples(
        @Body request: ListMyPortfolioSamplesRpcRequest
    ): Response<List<PortfolioSampleDto>>

    @POST("rest/v1/rpc/add_portfolio_sample")
    suspend fun addPortfolioSample(
        @Body request: AddPortfolioSampleRpcRequest
    ): Response<List<PortfolioSampleDto>>

    @POST("rest/v1/rpc/delete_portfolio_sample")
    suspend fun deletePortfolioSample(
        @Body request: DeletePortfolioSampleRpcRequest
    ): Response<Boolean>

    @POST("rest/v1/rpc/get_about_page_content")
    suspend fun getAboutPageContent(
        @Body emptyBody: Map<String, String> = emptyMap()
    ): Response<List<AboutPageContentDto>>

    @POST("rest/v1/rpc/admin_update_about_page_content")
    suspend fun adminUpdateAboutPageContent(
        @Body request: AdminUpdateAboutPageContentRpcRequest
    ): Response<List<AboutPageContentDto>>

    @POST("rest/v1/rpc/list_advert_packages")
    suspend fun listAdvertPackages(
        @Body request: ListAdvertPackagesRpcRequest
    ): Response<List<AdvertPackageDto>>

    @POST("rest/v1/rpc/admin_upsert_advert_package")
    suspend fun adminUpsertAdvertPackage(
        @Body request: AdminUpsertAdvertPackageRpcRequest
    ): Response<List<AdvertPackageDto>>

    @POST("rest/v1/rpc/admin_delete_advert_package")
    suspend fun adminDeleteAdvertPackage(
        @Body request: AdminDeleteAdvertPackageRpcRequest
    ): Response<Boolean>

    @POST("rest/v1/rpc/public_directory_locations")
    suspend fun publicDirectoryLocations(
        @Body request: PublicDirectoryLocationsRpcRequest
    ): Response<List<DirectoryLocationSummaryDto>>
}
