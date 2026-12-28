// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example

import com.example.data.remote.AdminCreateUserRpcRequest
import com.example.data.remote.AdminListUsersRpcRequest
import com.example.data.remote.AdminResetPasswordRpcRequest
import com.example.data.remote.AdminRevokeDevicesRpcRequest
import com.example.data.remote.AdminUpdateSubscriptionRpcRequest
import com.example.data.remote.AdminUpdateSubscriptionSettingsRpcRequest
import com.example.data.remote.BootstrapAdminRpcRequest
import com.example.data.remote.ChangeMyPasswordRpcRequest
import com.example.data.remote.DeleteSellerProductRpcRequest
import com.example.data.remote.DeviceRaterProfileDto
import com.example.data.remote.DirectoryRatingDto
import com.example.data.remote.GetDeviceRaterProfileRpcRequest
import com.example.data.remote.GetMyDirectoryRatingRpcRequest
import com.example.data.remote.IncrementQuoteUsageRpcRequest
import com.example.data.remote.ListDirectoryRatingsRpcRequest
import com.example.data.remote.ListSellerProductsRpcRequest
import com.example.data.remote.LoginRpcRequest
import com.example.data.remote.MyDirectoryRatingDto
import com.example.data.remote.PlatformSubscriptionSettingsDto
import com.example.data.remote.PublicDirectoryProductDto
import com.example.data.remote.PublicDirectoryProductsRpcRequest
import com.example.data.remote.PublicDirectoryProviderDto
import com.example.data.remote.RefreshProfileRpcRequest
import com.example.data.remote.SellerProductDto
import com.example.data.remote.SubmitDirectoryRatingResponseDto
import com.example.data.remote.SubmitDirectoryRatingRpcRequest
import com.example.data.remote.SupabaseUserDto
import com.example.data.remote.UpdateBrandingRpcRequest
import com.example.data.remote.UpsertSellerProductRpcRequest
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseRpcSerializationTest {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val mapAdapter = moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

    @Test
    fun bootstrapAdminRequestSerializesAllSixSupabaseRpcParameters() {
        val req = BootstrapAdminRpcRequest(
            email = "owner@quoteridge.app",
            password = "secretPassword123",
            fullName = "Ada Owner",
            businessName = "Quote Ridge",
            businessPhone = "+2348012345678",
            businessAddress = "Lagos"
        )
        val json = moshi.adapter(BootstrapAdminRpcRequest::class.java).toJson(req)
        val map = mapAdapter.fromJson(json)!!

        assertTrue(map.containsKey("p_email"))
        assertTrue(map.containsKey("p_password"))
        assertTrue(map.containsKey("p_full_name"))
        assertTrue(map.containsKey("p_business_name"))
        assertTrue(map.containsKey("p_business_phone"))
        assertTrue(map.containsKey("p_business_address"))
        assertEquals("owner@quoteridge.app", map["p_email"])
        assertEquals("Quote Ridge", map["p_business_name"])
        assertEquals("+2348012345678", map["p_business_phone"])
        assertEquals("Lagos", map["p_business_address"])
    }

    @Test
    fun loginRequestSerializesExpectedSupabaseRpcParameters() {
        val req = LoginRpcRequest(
            email = "user@quoteridge.app",
            password = "pw123456",
            deviceId = "dev-uuid-1",
            deviceName = "Samsung SM-A546E"
        )
        val json = moshi.adapter(LoginRpcRequest::class.java).toJson(req)
        val map = mapAdapter.fromJson(json)!!
        assertEquals("user@quoteridge.app", map["p_email"])
        assertEquals("pw123456", map["p_password"])
        assertEquals("dev-uuid-1", map["p_device_id"])
        assertEquals("Samsung SM-A546E", map["p_device_name"])
    }

    @Test
    fun loginFallbackMapPayloadMatchesLegacyTwoAndThreeParamSignatures() {
        val stringMapAdapter = moshi.adapter<Map<String, String>>(
            Types.newParameterizedType(Map::class.java, String::class.java, String::class.java)
        )
        val twoParamMap = stringMapAdapter.fromJson(
            stringMapAdapter.toJson(
                mapOf("p_email" to "owner@quoteridge.app", "p_password" to "pw123456")
            )
        )!!
        assertEquals(setOf("p_email", "p_password"), twoParamMap.keys)
        assertEquals("owner@quoteridge.app", twoParamMap["p_email"])

        val threeParamMap = stringMapAdapter.fromJson(
            stringMapAdapter.toJson(
                mapOf(
                    "p_email" to "owner@quoteridge.app",
                    "p_password" to "pw123456",
                    "p_device_id" to "dev-uuid-1"
                )
            )
        )!!
        assertEquals(setOf("p_email", "p_password", "p_device_id"), threeParamMap.keys)
    }

    @Test
    fun adminAndProfileRpcRequestsMatchSchemaParameterNames() {
        val createJson = moshi.adapter(AdminCreateUserRpcRequest::class.java).toJson(
            AdminCreateUserRpcRequest(
                adminId = "admin-1",
                sessionToken = "tok-1",
                email = "artisan@quoteridge.app",
                password = "pw123456",
                fullName = "Chidi Workshop",
                businessName = "Chidi Aluminum Ltd",
                businessPhone = "+2348000000000",
                businessAddress = "Abuja",
                role = "ARTISAN",
                subscriptionEndIso = "2026-12-31T00:00:00Z",
                maxQuotes = 50,
                allowedVerticals = "ALUMINUM,WELDING"
            )
        )
        val createMap = mapAdapter.fromJson(createJson)!!
        assertEquals("admin-1", createMap["p_admin_id"])
        assertEquals("tok-1", createMap["p_session_token"])
        assertEquals("ARTISAN", createMap["p_role"])
        assertEquals("2026-12-31T00:00:00Z", createMap["p_subscription_end_iso"])
        assertEquals(50.0, createMap["p_max_quotes"])
        assertEquals("ALUMINUM,WELDING", createMap["p_allowed_verticals"])

        val subJson = moshi.adapter(AdminUpdateSubscriptionRpcRequest::class.java).toJson(
            AdminUpdateSubscriptionRpcRequest(
                adminId = "admin-1",
                sessionToken = "tok-1",
                targetUserId = "u-2",
                subscriptionEndIso = "2026-12-31T00:00:00Z",
                maxQuotes = -1,
                isActive = false,
                allowedVerticals = "BLOCKWORK",
                resetQuotesUsed = true
            )
        )
        val subMap = mapAdapter.fromJson(subJson)!!
        assertEquals("u-2", subMap["p_target_user_id"])
        assertEquals(false, subMap["p_is_active"])
        assertEquals("BLOCKWORK", subMap["p_allowed_verticals"])
        assertEquals(true, subMap["p_reset_quotes_used"])

        val brandMap = mapAdapter.fromJson(
            moshi.adapter(UpdateBrandingRpcRequest::class.java).toJson(
                UpdateBrandingRpcRequest("u-2", "tok-2", "Name", "Biz", "Phone", "Addr")
            )
        )!!
        assertEquals("u-2", brandMap["p_user_id"])
        assertEquals("tok-2", brandMap["p_session_token"])
        assertEquals("Biz", brandMap["p_business_name"])

        val refreshMap = mapAdapter.fromJson(
            moshi.adapter(RefreshProfileRpcRequest::class.java).toJson(
                RefreshProfileRpcRequest("u-2", "tok-2")
            )
        )!!
        assertEquals("u-2", refreshMap["p_user_id"])
        assertEquals("tok-2", refreshMap["p_session_token"])

        val listMap = mapAdapter.fromJson(
            moshi.adapter(AdminListUsersRpcRequest::class.java).toJson(
                AdminListUsersRpcRequest("admin-1", "tok-1")
            )
        )!!
        assertEquals("admin-1", listMap["p_admin_id"])
        assertEquals("tok-1", listMap["p_session_token"])

        val resetPwMap = mapAdapter.fromJson(
            moshi.adapter(AdminResetPasswordRpcRequest::class.java).toJson(
                AdminResetPasswordRpcRequest(
                    adminId = "admin-1",
                    sessionToken = "tok-1",
                    targetUserId = "u-2",
                    newPassword = "newSecurePassword99"
                )
            )
        )!!
        assertEquals("admin-1", resetPwMap["p_admin_id"])
        assertEquals("tok-1", resetPwMap["p_session_token"])
        assertEquals("u-2", resetPwMap["p_target_user_id"])
        assertEquals("newSecurePassword99", resetPwMap["p_new_password"])

        val incUsageMap = mapAdapter.fromJson(
            moshi.adapter(IncrementQuoteUsageRpcRequest::class.java).toJson(
                IncrementQuoteUsageRpcRequest(
                    userId = "u-2",
                    sessionToken = "tok-2",
                    delta = 1,
                    quoteUid = "quote-uid-999",
                    deviceId = "dev-1"
                )
            )
        )!!
        assertEquals("u-2", incUsageMap["p_user_id"])
        assertEquals("tok-2", incUsageMap["p_session_token"])
        assertEquals(1.0, incUsageMap["p_delta"])
        assertEquals("quote-uid-999", incUsageMap["p_quote_uid"])
        assertEquals("dev-1", incUsageMap["p_device_id"])

        val changePwMap = mapAdapter.fromJson(
            moshi.adapter(ChangeMyPasswordRpcRequest::class.java).toJson(
                ChangeMyPasswordRpcRequest(
                    userId = "u-2",
                    sessionToken = "tok-2",
                    currentPassword = "oldPassword1",
                    newPassword = "newPassword2"
                )
            )
        )!!
        assertEquals("u-2", changePwMap["p_user_id"])
        assertEquals("tok-2", changePwMap["p_session_token"])
        assertEquals("oldPassword1", changePwMap["p_current_password"])
        assertEquals("newPassword2", changePwMap["p_new_password"])

        val revokeMap = mapAdapter.fromJson(
            moshi.adapter(AdminRevokeDevicesRpcRequest::class.java).toJson(
                AdminRevokeDevicesRpcRequest(
                    adminId = "admin-1",
                    sessionToken = "tok-1",
                    targetUserId = "u-2"
                )
            )
        )!!
        assertEquals("admin-1", revokeMap["p_admin_id"])
        assertEquals("tok-1", revokeMap["p_session_token"])
        assertEquals("u-2", revokeMap["p_target_user_id"])
    }

    @Test
    fun supabaseUserDtoDeserializesAllSchemaColumns() {
        val raw = """
            {
              "id": "uuid-123",
              "email": "eng@quoteridge.app",
              "full_name": "Tunde Civil",
              "business_name": "Tunde Site Works",
              "business_phone": "08011112222",
              "business_address": "Ikeja",
              "role": "SITE_ENGINEER",
              "subscription_start": "2026-01-01T00:00:00Z",
              "subscription_end": "2026-06-01T00:00:00Z",
              "max_quotes": 100,
              "quotes_used": 14,
              "max_devices": 2,
              "active_devices_count": 1,
              "server_now": "2026-05-01T12:00:00Z",
              "allowed_verticals": "BLOCKWORK,ROOFING_WOOD",
              "is_active": true,
              "session_token": "hex-token"
            }
        """.trimIndent()
        val dto = moshi.adapter(SupabaseUserDto::class.java).fromJson(raw)!!
        assertEquals("uuid-123", dto.id)
        assertEquals("SITE_ENGINEER", dto.role)
        assertEquals("Tunde Site Works", dto.businessName)
        assertEquals(100, dto.maxQuotes)
        assertEquals(14, dto.quotesUsed)
        assertEquals(2, dto.maxDevices)
        assertEquals(1, dto.activeDevicesCount)
        assertEquals("2026-05-01T12:00:00Z", dto.serverNowIso)
        assertEquals("BLOCKWORK,ROOFING_WOOD", dto.allowedVerticals)
        assertEquals("hex-token", dto.sessionToken)
    }

    @Test
    fun defaultVerticalsPropagateAcrossSupabaseRequestsAndDtos() {
        val createReq = AdminCreateUserRpcRequest(
            adminId = "a1",
            sessionToken = "t1",
            email = "tile@quoteridge.app",
            password = "pw123456",
            fullName = "Musa Tiler",
            businessName = "Musa Finishes",
            businessPhone = "08012345678",
            businessAddress = "Abuja",
            role = "ARTISAN",
            subscriptionEndIso = "2026-12-31T00:00:00Z"
        )
        assertTrue(createReq.allowedVerticals.contains("IRON_BENDING"))
        assertTrue(createReq.allowedVerticals.contains("EXCAVATION_CONCRETE"))
        assertTrue(createReq.allowedVerticals.contains("PLASTERING"))
        assertTrue(createReq.allowedVerticals.contains("CABINETRY_JOINERY"))
        assertTrue(createReq.allowedVerticals.contains("GLASS_CUBICLES"))
        assertTrue(createReq.allowedVerticals.contains("BOREHOLE_WATER"))
        assertTrue(createReq.allowedVerticals.contains("LANDSCAPING"))
        assertTrue(createReq.allowedVerticals.contains("SMART_ACCESS"))
        assertTrue(createReq.allowedVerticals.contains("SCAFFOLD_RENTAL"))
        assertTrue(createReq.allowedVerticals.contains("SECURITY_CCTV"))
        assertTrue(createReq.allowedVerticals.contains("ARCHITECTURE"))
        assertTrue(createReq.allowedVerticals.contains("SITE_ENGINEERING"))
        assertTrue(createReq.allowedVerticals.contains("SURVEY_GEOTECH"))

        val updateReq = AdminUpdateSubscriptionRpcRequest(
            adminId = "a1",
            sessionToken = "t1",
            targetUserId = "u1",
            subscriptionEndIso = "2026-12-31T00:00:00Z",
            maxQuotes = 30,
            isActive = true
        )
        assertTrue(updateReq.allowedVerticals.contains("EXCAVATION_CONCRETE"))
        assertTrue(updateReq.allowedVerticals.contains("PLASTERING"))
        assertTrue(updateReq.allowedVerticals.contains("CABINETRY_JOINERY"))
        assertTrue(updateReq.allowedVerticals.contains("GLASS_CUBICLES"))
        assertTrue(updateReq.allowedVerticals.contains("BOREHOLE_WATER"))
        assertTrue(updateReq.allowedVerticals.contains("LANDSCAPING"))
        assertTrue(updateReq.allowedVerticals.contains("SMART_ACCESS"))
        assertTrue(updateReq.allowedVerticals.contains("SCAFFOLD_RENTAL"))
        assertTrue(updateReq.allowedVerticals.contains("SECURITY_CCTV"))
        assertTrue(updateReq.allowedVerticals.contains("ARCHITECTURE"))
        assertTrue(updateReq.allowedVerticals.contains("SITE_ENGINEERING"))
        assertTrue(updateReq.allowedVerticals.contains("SURVEY_GEOTECH"))
    }

    @Test
    fun adminUpdateSubscriptionSerializesOptionalRoleProfileAndCycleOverrideFields() {
        val req = AdminUpdateSubscriptionRpcRequest(
            adminId = "admin-1",
            sessionToken = "tok-1",
            targetUserId = "u-9",
            subscriptionEndIso = "2027-01-15T00:00:00Z",
            maxQuotes = 60,
            isActive = true,
            allowedVerticals = "BLOCKWORK,TILING",
            resetQuotesUsed = false,
            maxDevices = 3,
            role = "SITE_ENGINEER",
            fullName = "Engr. Musa",
            businessName = "Musa Build Ltd",
            businessPhone = "+2348099990000",
            businessAddress = "Wuse II, Abuja",
            quotesUsedOverride = 4
        )
        val json = moshi.adapter(AdminUpdateSubscriptionRpcRequest::class.java).toJson(req)
        val map = mapAdapter.fromJson(json)!!

        assertEquals("SITE_ENGINEER", map["p_role"])
        assertEquals("Engr. Musa", map["p_full_name"])
        assertEquals("Musa Build Ltd", map["p_business_name"])
        assertEquals("+2348099990000", map["p_business_phone"])
        assertEquals("Wuse II, Abuja", map["p_business_address"])
        assertEquals(3.0, map["p_max_devices"])
        assertEquals(4.0, map["p_quotes_used_override"])
    }

    @Test
    fun ownerPaymentSettingsAndSubscriberNotesSerializeAndDeserializeAccurately() {
        val req = AdminUpdateSubscriptionSettingsRpcRequest(
            adminId = "admin-1",
            sessionToken = "tok-1",
            ownerContactPhone = "+2348012345678",
            ownerWhatsAppNumber = "+2348098765432",
            ownerBankName = "GTBank",
            ownerAccountNumber = "0123456789",
            ownerAccountName = "Quote Ridge Nig Ltd",
            ownerPaymentInstructions = "1. Calculate fee\n2. Pay & send receipt",
            ratePerDayNgn = 250.0,
            ratePerVerticalNgn = 1500.0,
            ratePerQuoteNgn = 2000.0,
            quotesPerRateUnit = 10
        )
        val reqJson = moshi.adapter(AdminUpdateSubscriptionSettingsRpcRequest::class.java).toJson(req)
        val reqMap = mapAdapter.fromJson(reqJson)!!
        assertEquals("+2348012345678", reqMap["p_owner_contact_phone"])
        assertEquals("+2348098765432", reqMap["p_owner_whatsapp_number"])
        assertEquals("GTBank", reqMap["p_owner_bank_name"])
        assertEquals("0123456789", reqMap["p_owner_account_number"])
        assertEquals("Quote Ridge Nig Ltd", reqMap["p_owner_account_name"])
        assertEquals(250.0, reqMap["p_rate_per_day_ngn"])
        assertEquals(1500.0, reqMap["p_rate_per_vertical_ngn"])
        assertEquals(2000.0, reqMap["p_rate_per_quote_ngn"])
        assertEquals(10.0, reqMap["p_quotes_per_rate_unit"])

        val dtoRaw = """
            {
              "owner_contact_phone": "+2348012345678",
              "owner_whatsapp_number": "+2348098765432",
              "owner_bank_name": "GTBank",
              "owner_account_number": "0123456789",
              "owner_account_name": "Quote Ridge Nig Ltd",
              "owner_payment_instructions": "1. Transfer\n2. WhatsApp receipt",
              "rate_per_day_ngn": 250.0,
              "rate_per_vertical_ngn": 1500.0,
              "rate_per_quote_ngn": 2000.0,
              "quotes_per_rate_unit": 10,
              "updated_at": "2026-12-14T10:00:00Z"
            }
        """.trimIndent()
        val settingsDto = moshi.adapter(PlatformSubscriptionSettingsDto::class.java).fromJson(dtoRaw)!!
        assertEquals("0123456789", settingsDto.ownerAccountNumber)
        assertEquals(250.0, settingsDto.ratePerDayNgn, 0.01)
        assertEquals(10, settingsDto.quotesPerRateUnit)

        val userRaw = """
            {
              "id": "u-55",
              "email": "chidi@quoteridge.app",
              "full_name": "Chidi",
              "business_name": "Chidi Works",
              "role": "ARTISAN",
              "custom_plan_price_ngn": 15500.0,
              "admin_notes": "Paid 3 months bank transfer"
            }
        """.trimIndent()
        val userDto = moshi.adapter(SupabaseUserDto::class.java).fromJson(userRaw)!!
        assertEquals(15500.0, userDto.customPlanPriceNgn!!, 0.01)
        assertEquals("Paid 3 months bank transfer", userDto.adminNotes)

        val updateSubReq = AdminUpdateSubscriptionRpcRequest(
            adminId = "admin-1",
            sessionToken = "tok-1",
            targetUserId = "u-55",
            subscriptionEndIso = "2027-03-01T00:00:00Z",
            maxQuotes = 50,
            isActive = true,
            customPlanPriceNgn = 15500.0,
            clearCustomPlanPrice = false,
            adminNotes = "Paid via GTBank"
        )
        val updateMap = mapAdapter.fromJson(
            moshi.adapter(AdminUpdateSubscriptionRpcRequest::class.java).toJson(updateSubReq)
        )!!
        assertEquals(15500.0, updateMap["p_custom_plan_price_ngn"])
        assertEquals(false, updateMap["p_clear_custom_plan_price"])
        assertEquals("Paid via GTBank", updateMap["p_admin_notes"])
    }

    @Test
    fun flexibleLimitPeriodAndRateTimeUnitFieldsSerializeAndDeserializeAcrossRpcs() {
        val createJson = moshi.adapter(AdminCreateUserRpcRequest::class.java).toJson(
            AdminCreateUserRpcRequest(
                adminId = "admin-1",
                sessionToken = "tok-1",
                email = "eng@quoteridge.app",
                password = "pw123456",
                fullName = "Engr. Tunde",
                businessName = "Tunde Civil Ltd",
                businessPhone = "08012345678",
                businessAddress = "Abuja",
                role = "SITE_ENGINEER",
                subscriptionEndIso = "2027-06-01T00:00:00Z",
                maxQuotes = 15,
                maxDevices = 3,
                quoteLimitPeriod = "PER_MONTH",
                quoteLimitCustomDays = 30
            )
        )
        val createMap = mapAdapter.fromJson(createJson)!!
        assertEquals("PER_MONTH", createMap["p_quote_limit_period"])
        assertEquals(30.0, createMap["p_quote_limit_custom_days"])
        assertEquals(3.0, createMap["p_max_devices"])

        val updateJson = moshi.adapter(AdminUpdateSubscriptionRpcRequest::class.java).toJson(
            AdminUpdateSubscriptionRpcRequest(
                adminId = "admin-1",
                sessionToken = "tok-1",
                targetUserId = "u-77",
                subscriptionEndIso = "2027-06-01T00:00:00Z",
                maxQuotes = 20,
                isActive = true,
                quoteLimitPeriod = "CUSTOM_DAYS",
                quoteLimitCustomDays = 14
            )
        )
        val updateMap = mapAdapter.fromJson(updateJson)!!
        assertEquals("CUSTOM_DAYS", updateMap["p_quote_limit_period"])
        assertEquals(14.0, updateMap["p_quote_limit_custom_days"])

        val settingsJson = moshi.adapter(AdminUpdateSubscriptionSettingsRpcRequest::class.java).toJson(
            AdminUpdateSubscriptionSettingsRpcRequest(
                adminId = "admin-1",
                sessionToken = "tok-1",
                ownerContactPhone = "07019923947",
                ownerWhatsAppNumber = "07043979846",
                rateTimeUnit = "PER_WEEK",
                rateTimeCustomDays = 7,
                rateTimeAmountNgn = 2100.0,
                rateQuotePeriod = "PER_MONTH",
                rateQuoteCustomDays = 30
            )
        )
        val settingsMap = mapAdapter.fromJson(settingsJson)!!
        assertEquals("PER_WEEK", settingsMap["p_rate_time_unit"])
        assertEquals(7.0, settingsMap["p_rate_time_custom_days"])
        assertEquals(2100.0, settingsMap["p_rate_time_amount_ngn"])
        assertEquals("PER_MONTH", settingsMap["p_rate_quote_period"])
        assertEquals(30.0, settingsMap["p_rate_quote_custom_days"])

        val dtoRaw = """
            {
              "owner_contact_phone": "07019923947",
              "owner_whatsapp_number": "07043979846",
              "rate_time_unit": "PER_YEAR",
              "rate_time_custom_days": 365,
              "rate_time_amount_ngn": 50000.0,
              "rate_quote_period": "CUSTOM_DAYS",
              "rate_quote_custom_days": 21
            }
        """.trimIndent()
        val settingsDto = moshi.adapter(PlatformSubscriptionSettingsDto::class.java).fromJson(dtoRaw)!!
        assertEquals("PER_YEAR", settingsDto.rateTimeUnit)
        assertEquals(365, settingsDto.rateTimeCustomDays)
        assertEquals(50000.0, settingsDto.rateTimeAmountNgn, 0.01)
        assertEquals("CUSTOM_DAYS", settingsDto.rateQuotePeriod)
        assertEquals(21, settingsDto.rateQuoteCustomDays)

        val userRaw = """
            {
              "id": "u-88",
              "email": "user@quoteridge.app",
              "full_name": "Tunde Civil",
              "business_name": "Tunde Works",
              "role": "SITE_ENGINEER",
              "quote_limit_period": "PER_WEEK",
              "quote_limit_custom_days": 7,
              "quote_window_start": "2026-12-01T00:00:00Z"
            }
        """.trimIndent()
        val userDto = moshi.adapter(SupabaseUserDto::class.java).fromJson(userRaw)!!
        assertEquals("PER_WEEK", userDto.quoteLimitPeriod)
        assertEquals(7, userDto.quoteLimitCustomDays)
        assertEquals("2026-12-01T00:00:00Z", userDto.quoteWindowStartIso)
    }

    @Test
    fun sellerProductAndLocationDirectoryFieldsSerializeAndDeserializeAccurately() {
        val bootstrapMap = mapAdapter.fromJson(
            moshi.adapter(BootstrapAdminRpcRequest::class.java).toJson(
                BootstrapAdminRpcRequest(
                    email = "owner@quoteridge.app",
                    password = "pw123456",
                    fullName = "Ada",
                    businessName = "Quote Ridge",
                    businessPhone = "0801",
                    businessAddress = "Abuja",
                    contactNumbers = "0802,0803",
                    contactEmail = "support@quoteridge.app",
                    state = "FCT (Abuja)",
                    lga = "Bwari",
                    marketOrPlaza = "Dei-Dei Market"
                )
            )
        )!!
        assertEquals("0802,0803", bootstrapMap["p_contact_numbers"])
        assertEquals("support@quoteridge.app", bootstrapMap["p_contact_email"])
        assertEquals("FCT (Abuja)", bootstrapMap["p_state"])
        assertEquals("Bwari", bootstrapMap["p_lga"])
        assertEquals("Dei-Dei Market", bootstrapMap["p_market_or_plaza"])

        val userRaw = """
            {
              "id": "sel-99",
              "email": "bala@shop.ng",
              "full_name": "Alhaji Bala",
              "business_name": "Bala Supplies",
              "role": "SELLER",
              "attendant_name": "Sadiq",
              "contact_numbers": "08030001111,08030002222",
              "contact_email": "sales@bala.ng",
              "shop_number": "A-14B",
              "state": "Lagos",
              "lga": "Ikeja",
              "market_or_plaza": "Alaba Plaza",
              "product_categories": "Plumbing,Electrical"
            }
        """.trimIndent()
        val sellerDto = moshi.adapter(SupabaseUserDto::class.java).fromJson(userRaw)!!
        assertEquals("SELLER", sellerDto.role)
        assertEquals("Sadiq", sellerDto.attendantName)
        assertEquals("A-14B", sellerDto.shopNumber)
        assertEquals("sales@bala.ng", sellerDto.contactEmail)
        assertEquals("Lagos", sellerDto.state)
        assertEquals("Ikeja", sellerDto.lga)
        assertEquals("Alaba Plaza", sellerDto.marketOrPlaza)
        assertEquals("Plumbing,Electrical", sellerDto.productCategories)

        val upsertMap = mapAdapter.fromJson(
            moshi.adapter(UpsertSellerProductRpcRequest::class.java).toJson(
                UpsertSellerProductRpcRequest(
                    userId = "sel-99",
                    sessionToken = "tok-99",
                    productUid = "prod-1",
                    name = "PVC Pipe 4 inch",
                    category = "Plumbing",
                    brandOrSpec = "Tiger",
                    skuCode = "PL-4",
                    description = "Heavy duty",
                    unitLabel = "length",
                    priceNgn = 4800.0,
                    stockQuantity = 40,
                    isAvailable = true,
                    isNegotiable = true,
                    minOrderQuantity = 2
                )
            )
        )!!
        assertEquals("prod-1", upsertMap["p_product_uid"])
        assertEquals("PVC Pipe 4 inch", upsertMap["p_name"])
        assertEquals(4800.0, upsertMap["p_price_ngn"])
        assertEquals(40.0, upsertMap["p_stock_quantity"])
        assertEquals(true, upsertMap["p_is_available"])
        assertEquals(true, upsertMap["p_is_negotiable"])
        assertEquals(2.0, upsertMap["p_min_order_quantity"])

        val prodRaw = """
            {
              "product_uid": "prod-1",
              "seller_user_id": "sel-99",
              "name": "PVC Pipe 4 inch",
              "category": "Plumbing",
              "unit_label": "length",
              "price_ngn": 4800.0,
              "stock_quantity": 40,
              "is_available": true,
              "is_negotiable": true,
              "min_order_quantity": 2
            }
        """.trimIndent()
        val prodDto = moshi.adapter(SellerProductDto::class.java).fromJson(prodRaw)!!
        assertEquals("prod-1", prodDto.productUid)
        assertEquals(4800.0, prodDto.priceNgn, 0.01)
        assertEquals(true, prodDto.isNegotiable)

        val listMap = mapAdapter.fromJson(
            moshi.adapter(ListSellerProductsRpcRequest::class.java).toJson(
                ListSellerProductsRpcRequest("sel-99", "tok-99")
            )
        )!!
        assertEquals("sel-99", listMap["p_user_id"])

        val delMap = mapAdapter.fromJson(
            moshi.adapter(DeleteSellerProductRpcRequest::class.java).toJson(
                DeleteSellerProductRpcRequest("sel-99", "tok-99", "prod-1")
            )
        )!!
        assertEquals("prod-1", delMap["p_product_uid"])
    }

    @Test
    fun locationCoordinatesAndClearFlagSerializeAndDeserializeAcrossRpcs() {
        val bootstrapMap = mapAdapter.fromJson(
            moshi.adapter(BootstrapAdminRpcRequest::class.java).toJson(
                BootstrapAdminRpcRequest(
                    email = "owner@quoteridge.app",
                    password = "pw123456",
                    fullName = "Ada",
                    businessName = "Quote Ridge",
                    businessPhone = "0801",
                    businessAddress = "Abuja",
                    latitude = 9.076479,
                    longitude = 7.398574
                )
            )
        )!!
        assertEquals(9.076479, bootstrapMap["p_latitude"] as Double, 0.000001)
        assertEquals(7.398574, bootstrapMap["p_longitude"] as Double, 0.000001)

        val brandingMap = mapAdapter.fromJson(
            moshi.adapter(UpdateBrandingRpcRequest::class.java).toJson(
                UpdateBrandingRpcRequest(
                    userId = "u-1",
                    sessionToken = "tok-1",
                    fullName = "Bala",
                    businessName = "Bala Supplies",
                    businessPhone = "0803",
                    businessAddress = "Line C",
                    latitude = 6.524379,
                    longitude = 3.379206,
                    clearLocationCoordinates = true
                )
            )
        )!!
        assertEquals(6.524379, brandingMap["p_latitude"] as Double, 0.000001)
        assertEquals(3.379206, brandingMap["p_longitude"] as Double, 0.000001)
        assertEquals(true, brandingMap["p_clear_location_coordinates"])

        val createMap = mapAdapter.fromJson(
            moshi.adapter(AdminCreateUserRpcRequest::class.java).toJson(
                AdminCreateUserRpcRequest(
                    adminId = "admin-1",
                    sessionToken = "tok-1",
                    email = "seller@quoteridge.app",
                    password = "pw123456",
                    fullName = "Bala",
                    businessName = "Bala Plaza",
                    businessPhone = "0803",
                    businessAddress = "Dei-Dei",
                    role = "SELLER",
                    subscriptionEndIso = "2027-01-01T00:00:00Z",
                    latitude = 9.1045,
                    longitude = 7.2842
                )
            )
        )!!
        assertEquals(9.1045, createMap["p_latitude"] as Double, 0.0001)
        assertEquals(7.2842, createMap["p_longitude"] as Double, 0.0001)

        val updateMap = mapAdapter.fromJson(
            moshi.adapter(AdminUpdateSubscriptionRpcRequest::class.java).toJson(
                AdminUpdateSubscriptionRpcRequest(
                    adminId = "admin-1",
                    sessionToken = "tok-1",
                    targetUserId = "u-2",
                    subscriptionEndIso = "2027-06-01T00:00:00Z",
                    maxQuotes = 20,
                    isActive = true,
                    latitude = 4.8156,
                    longitude = 7.0498,
                    clearLocationCoordinates = false
                )
            )
        )!!
        assertEquals(4.8156, updateMap["p_latitude"] as Double, 0.0001)
        assertEquals(7.0498, updateMap["p_longitude"] as Double, 0.0001)
        assertEquals(false, updateMap["p_clear_location_coordinates"])

        val userRaw = """
            {
              "id": "sel-50",
              "email": "pin@shop.ng",
              "full_name": "Pinned Seller",
              "business_name": "Pinned Shop",
              "role": "SELLER",
              "latitude": 9.076479,
              "longitude": 7.398574,
              "location_updated_at": "2026-12-25T09:00:00Z"
            }
        """.trimIndent()
        val userDto = moshi.adapter(SupabaseUserDto::class.java).fromJson(userRaw)!!
        assertEquals(9.076479, userDto.latitude!!, 0.000001)
        assertEquals(7.398574, userDto.longitude!!, 0.000001)
        assertEquals("2026-12-25T09:00:00Z", userDto.locationUpdatedAtIso)
    }

    @Test
    fun directoryRatingsAndBestSortRpcsSerializeAndDeserializeAccurately() {
        val profileReqMap = mapAdapter.fromJson(
            moshi.adapter(GetDeviceRaterProfileRpcRequest::class.java).toJson(
                GetDeviceRaterProfileRpcRequest(deviceId = "dev-guest-123456")
            )
        )!!
        assertEquals("dev-guest-123456", profileReqMap["p_device_id"])

        val profileDto = moshi.adapter(DeviceRaterProfileDto::class.java).fromJson(
            """
            {
              "device_id": "dev-guest-123456",
              "display_name": "Chinedu O.",
              "last_role": "GUEST",
              "ratings_count": 3,
              "updated_at": "2026-12-28T08:00:00Z"
            }
            """.trimIndent()
        )!!
        assertEquals("Chinedu O.", profileDto.displayName)
        assertEquals(3, profileDto.ratingsCount)

        val submitMap = mapAdapter.fromJson(
            moshi.adapter(SubmitDirectoryRatingRpcRequest::class.java).toJson(
                SubmitDirectoryRatingRpcRequest(
                    deviceId = "dev-guest-123456",
                    raterName = "Chinedu O.",
                    targetType = "PRODUCT",
                    targetId = "prod-cement-1",
                    rating = 5,
                    comment = "Fast delivery and original bags",
                    userId = null,
                    sessionToken = null,
                    targetLabel = "Dangote Cement 50kg"
                )
            )
        )!!
        assertEquals("dev-guest-123456", submitMap["p_device_id"])
        assertEquals("Chinedu O.", submitMap["p_rater_name"])
        assertEquals("PRODUCT", submitMap["p_target_type"])
        assertEquals("prod-cement-1", submitMap["p_target_id"])
        assertEquals(5.0, submitMap["p_rating"])
        assertEquals("Dangote Cement 50kg", submitMap["p_target_label"])

        val submitResp = moshi.adapter(SubmitDirectoryRatingResponseDto::class.java).fromJson(
            """
            {
              "rating_id": "r-1",
              "target_type": "PRODUCT",
              "target_id": "prod-cement-1",
              "rater_device_id": "dev-guest-123456",
              "rater_name": "Chinedu O.",
              "rater_role": "GUEST",
              "rating": 5,
              "comment": "Fast delivery",
              "avg_rating": 4.8,
              "rating_count": 6,
              "updated_at": "2026-12-28T08:10:00Z",
              "is_updated": true
            }
            """.trimIndent()
        )!!
        assertEquals(4.8, submitResp.avgRating, 0.01)
        assertEquals(6, submitResp.ratingCount)
        assertTrue(submitResp.isUpdated)

        val myRatingReqMap = mapAdapter.fromJson(
            moshi.adapter(GetMyDirectoryRatingRpcRequest::class.java).toJson(
                GetMyDirectoryRatingRpcRequest(
                    deviceId = "dev-guest-123456",
                    targetType = "PROVIDER",
                    targetId = "pro-42",
                    userId = "u-1",
                    sessionToken = "tok-1"
                )
            )
        )!!
        assertEquals("dev-guest-123456", myRatingReqMap["p_device_id"])
        assertEquals("PROVIDER", myRatingReqMap["p_target_type"])
        assertEquals("pro-42", myRatingReqMap["p_target_id"])
        assertEquals("u-1", myRatingReqMap["p_user_id"])
        assertEquals("tok-1", myRatingReqMap["p_session_token"])

        val myRatingDto = moshi.adapter(MyDirectoryRatingDto::class.java).fromJson(
            """
            {
              "rating_id": "mr-7",
              "target_type": "PROVIDER",
              "target_id": "pro-42",
              "rater_device_id": "dev-guest-123456",
              "rater_user_id": "u-1",
              "rater_name": "Ada O.",
              "rater_role": "ARTISAN",
              "rating": 4,
              "comment": "Very neat work",
              "updated_at": "2026-12-28T08:15:00Z",
              "is_account_locked": false
            }
            """.trimIndent()
        )!!
        assertEquals("mr-7", myRatingDto.ratingId)
        assertEquals(4, myRatingDto.rating)
        assertEquals("u-1", myRatingDto.raterUserId)
        assertEquals(false, myRatingDto.isAccountLocked)

        val listReqMap = mapAdapter.fromJson(
            moshi.adapter(ListDirectoryRatingsRpcRequest::class.java).toJson(
                ListDirectoryRatingsRpcRequest(targetType = "SELLER", targetId = "sel-1", limit = 25)
            )
        )!!
        assertEquals("SELLER", listReqMap["p_target_type"])
        assertEquals(25.0, listReqMap["p_limit"])

        val reviewDto = moshi.adapter(DirectoryRatingDto::class.java).fromJson(
            """
            {
              "id": "rev-1",
              "target_type": "SELLER",
              "target_id": "sel-1",
              "rater_name": "Engr. Musa",
              "rater_role": "SITE_ENGINEER",
              "rater_device_hint": "ab12…cd34",
              "rating": 4,
              "comment": "Fair negotiable price",
              "avg_rating": 4.5,
              "rating_count": 2
            }
            """.trimIndent()
        )!!
        assertEquals("SITE_ENGINEER", reviewDto.raterRole)
        assertEquals("ab12…cd34", reviewDto.raterDeviceHint)

        val prodReqMap = mapAdapter.fromJson(
            moshi.adapter(PublicDirectoryProductsRpcRequest::class.java).toJson(
                PublicDirectoryProductsRpcRequest(search = "cement", sortBy = "BEST")
            )
        )!!
        assertEquals("BEST", prodReqMap["p_sort_by"])
        assertEquals("cement", prodReqMap["p_search"])

        val dirProvider = moshi.adapter(PublicDirectoryProviderDto::class.java).fromJson(
            """
            {
              "id": "pro-1",
              "role": "SITE_ENGINEER",
              "business_name": "Apex Civil",
              "avg_rating": 4.9,
              "rating_count": 11
            }
            """.trimIndent()
        )!!
        assertEquals(4.9, dirProvider.avgRating, 0.01)
        assertEquals(11, dirProvider.ratingCount)

        val dirProduct = moshi.adapter(PublicDirectoryProductDto::class.java).fromJson(
            """
            {
              "product_uid": "p-9",
              "seller_user_id": "s-9",
              "name": "PPR Pipe 25mm",
              "category": "Plumbing",
              "price_ngn": 2400.0,
              "is_negotiable": true,
              "product_avg_rating": 4.7,
              "product_rating_count": 5,
              "seller_avg_rating": 4.3,
              "seller_rating_count": 8
            }
            """.trimIndent()
        )!!
        assertEquals(4.7, dirProduct.productAvgRating, 0.01)
        assertEquals(5, dirProduct.productRatingCount)
        assertEquals(4.3, dirProduct.sellerAvgRating, 0.01)
        assertEquals(8, dirProduct.sellerRatingCount)
    }
}
