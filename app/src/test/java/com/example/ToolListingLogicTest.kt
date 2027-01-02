// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example

import com.example.data.remote.DeleteToolListingRpcRequest
import com.example.data.remote.ListMyToolListingsRpcRequest
import com.example.data.remote.PublicBrowseToolListingsRpcRequest
import com.example.data.remote.PublicToolListingDto
import com.example.data.remote.ToolListingDto
import com.example.data.remote.UpsertToolListingRpcRequest
import com.example.data.repository.PublicToolListingItem
import com.example.data.repository.ToolListingDraft
import com.example.data.repository.filterPublicToolListings
import com.example.data.repository.validateToolListingDraft
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolListingLogicTest {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val mapAdapter = moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
    )

    private fun sampleItem(
        uid: String,
        name: String,
        category: String = "Power Tools",
        listingType: String = "LEASE",
        state: String = "Lagos",
        lga: String = "Ikeja",
        area: String = "Computer Village",
        ownerName: String = "Chidi Works",
        available: Boolean = true,
        qty: Int = 2,
        updatedAt: Long = 1000L
    ) = PublicToolListingItem(
        listingUid = uid,
        ownerUserId = "owner-$uid",
        ownerBusinessName = ownerName,
        ownerFullName = "Chidi Okonkwo",
        ownerRole = "ARTISAN",
        ownerPhone = "08030000000",
        ownerEmail = "chidi@example.com",
        ownerMarketOrPlaza = area,
        ownerLatitude = 6.6018,
        ownerLongitude = 3.3515,
        toolName = name,
        category = category,
        listingType = listingType,
        toolCondition = "GOOD",
        leaseRateNgn = 5000.0,
        leasePeriod = "DAY",
        salePriceNgn = 85000.0,
        depositNgn = 10000.0,
        quantityAvailable = qty,
        isAvailable = available,
        isNegotiable = true,
        description = "Heavy duty site equipment",
        locationState = state,
        locationLga = lga,
        locationArea = area,
        contactPhone = "08030000000",
        updatedAtEpoch = updatedAt
    )

    @Test
    fun validateToolListingDraftEnforcesNamePricingAndNonNegativeFields() {
        assertNotNull(validateToolListingDraft(ToolListingDraft(toolName = "   ", leaseRateNgn = 5000.0)))
        assertNotNull(
            validateToolListingDraft(
                ToolListingDraft(toolName = "Rotary Hammer", listingType = "LEASE", leaseRateNgn = 0.0)
            )
        )
        assertNotNull(
            validateToolListingDraft(
                ToolListingDraft(toolName = "Rotary Hammer", listingType = "SALE", salePriceNgn = 0.0)
            )
        )
        assertNotNull(
            validateToolListingDraft(
                ToolListingDraft(
                    toolName = "Concrete Mixer",
                    listingType = "LEASE_OR_SALE",
                    leaseRateNgn = 15000.0,
                    salePriceNgn = 0.0
                )
            )
        )
        assertNotNull(
            validateToolListingDraft(
                ToolListingDraft(
                    toolName = "Concrete Mixer",
                    listingType = "LEASE_OR_SALE",
                    leaseRateNgn = 0.0,
                    salePriceNgn = 450000.0
                )
            )
        )
        assertNotNull(
            validateToolListingDraft(
                ToolListingDraft(toolName = "Jackhammer", listingType = "LEASE", leaseRateNgn = 10000.0, quantityAvailable = -1)
            )
        )
        assertNotNull(
            validateToolListingDraft(
                ToolListingDraft(toolName = "Jackhammer", listingType = "LEASE", leaseRateNgn = 10000.0, depositNgn = -500.0)
            )
        )

        assertNull(
            validateToolListingDraft(
                ToolListingDraft(toolName = "Jackhammer", listingType = "LEASE", leaseRateNgn = 10000.0, quantityAvailable = 2)
            )
        )
        assertNull(
            validateToolListingDraft(
                ToolListingDraft(toolName = "Laser Level", listingType = "SALE", salePriceNgn = 120000.0, quantityAvailable = 1)
            )
        )
        assertNull(
            validateToolListingDraft(
                ToolListingDraft(
                    toolName = "Concrete Mixer",
                    listingType = "LEASE_OR_SALE",
                    leaseRateNgn = 20000.0,
                    salePriceNgn = 600000.0,
                    depositNgn = 50000.0,
                    quantityAvailable = 1
                )
            )
        )
    }

    @Test
    fun filterPublicToolListingsMatchesTypeIncludingLeaseOrSaleAndLocationAndSearch() {
        val items = listOf(
            sampleItem("1", "Bosch Rotary Hammer", category = "Power Tools", listingType = "LEASE", state = "Lagos", lga = "Ikeja", updatedAt = 3000L),
            sampleItem("2", "DeWalt Angle Grinder", category = "Power Tools", listingType = "SALE", state = "Lagos", lga = "Surulere", updatedAt = 4000L),
            sampleItem("3", "Diesel Concrete Mixer", category = "Concrete & Masonry", listingType = "LEASE_OR_SALE", state = "Abuja (FCT)", lga = "Garki", area = "Wuse Zone 5", ownerName = "Apex Civil", updatedAt = 5000L),
            sampleItem("4", "Unavailable Welder", category = "Welding & Fabrication", listingType = "LEASE", state = "Lagos", lga = "Ikeja", available = false, qty = 0, updatedAt = 6000L)
        )

        // Available only hides unavailable/zero-qty
        assertEquals(listOf("3", "2", "1"), filterPublicToolListings(items, availableOnly = true).map { it.listingUid })
        // Showing all puts available first, then unavailable
        assertEquals(4, filterPublicToolListings(items, availableOnly = false).size)

        // LEASE filter includes LEASE_OR_SALE
        assertEquals(listOf("3", "1"), filterPublicToolListings(items, listingTypeFilter = "LEASE").map { it.listingUid })
        // SALE filter includes LEASE_OR_SALE
        assertEquals(listOf("3", "2"), filterPublicToolListings(items, listingTypeFilter = "SALE").map { it.listingUid })

        // Category + State + LGA filters
        assertEquals(
            listOf("2"),
            filterPublicToolListings(items, stateFilter = "Lagos", lgaFilter = "Surulere").map { it.listingUid }
        )
        assertEquals(
            listOf("3"),
            filterPublicToolListings(items, categoryFilter = "Concrete & Masonry").map { it.listingUid }
        )

        // Search across tool name, owner, and area
        assertEquals(listOf("1"), filterPublicToolListings(items, query = "bosch").map { it.listingUid })
        assertEquals(listOf("3"), filterPublicToolListings(items, query = "apex civil").map { it.listingUid })
        assertEquals(listOf("3"), filterPublicToolListings(items, query = "wuse zone").map { it.listingUid })
    }

    @Test
    fun toolListingRpcRequestsAndDtosMatchSupabaseSchemaParameterNames() {
        val upsertJson = moshi.adapter(UpsertToolListingRpcRequest::class.java).toJson(
            UpsertToolListingRpcRequest(
                userId = "u-1",
                sessionToken = "tok-1",
                listingUid = "tool-1",
                toolName = "Makita Drill",
                category = "Power Tools",
                listingType = "LEASE_OR_SALE",
                toolCondition = "LIKE_NEW",
                leaseRateNgn = 4500.0,
                leasePeriod = "DAY",
                salePriceNgn = 95000.0,
                depositNgn = 10000.0,
                quantityAvailable = 3,
                isAvailable = true,
                isNegotiable = true,
                description = "With battery pack",
                locationState = "Lagos",
                locationLga = "Ikeja",
                locationArea = "Allen Avenue",
                contactPhone = "08031234567"
            )
        )
        val upsertMap = mapAdapter.fromJson(upsertJson)!!
        assertEquals(
            setOf(
                "p_user_id",
                "p_session_token",
                "p_listing_uid",
                "p_tool_name",
                "p_category",
                "p_listing_type",
                "p_tool_condition",
                "p_lease_rate_ngn",
                "p_lease_period",
                "p_sale_price_ngn",
                "p_deposit_ngn",
                "p_quantity_available",
                "p_is_available",
                "p_is_negotiable",
                "p_description",
                "p_location_state",
                "p_location_lga",
                "p_location_area",
                "p_contact_phone"
            ),
            upsertMap.keys
        )

        val listMap = mapAdapter.fromJson(
            moshi.adapter(ListMyToolListingsRpcRequest::class.java).toJson(
                ListMyToolListingsRpcRequest(userId = "u-1", sessionToken = "tok-1")
            )
        )!!
        assertEquals(setOf("p_user_id", "p_session_token"), listMap.keys)

        val deleteMap = mapAdapter.fromJson(
            moshi.adapter(DeleteToolListingRpcRequest::class.java).toJson(
                DeleteToolListingRpcRequest(userId = "u-1", sessionToken = "tok-1", listingUid = "tool-1")
            )
        )!!
        assertEquals(setOf("p_user_id", "p_session_token", "p_listing_uid"), deleteMap.keys)

        val browseMap = mapAdapter.fromJson(
            moshi.adapter(PublicBrowseToolListingsRpcRequest::class.java).toJson(
                PublicBrowseToolListingsRpcRequest(
                    listingType = "LEASE",
                    category = "Power Tools",
                    state = "Lagos",
                    lga = "Ikeja",
                    availableOnly = true,
                    search = "drill"
                )
            )
        )!!
        assertEquals(
            setOf("p_listing_type", "p_category", "p_state", "p_lga", "p_available_only", "p_search"),
            browseMap.keys
        )

        val toolDto = moshi.adapter(ToolListingDto::class.java).fromJson(
            """
            {
              "listing_uid": "tool-1",
              "owner_user_id": "u-1",
              "tool_name": "Makita Drill",
              "category": "Power Tools",
              "listing_type": "LEASE_OR_SALE",
              "tool_condition": "LIKE_NEW",
              "lease_rate_ngn": 4500.0,
              "lease_period": "DAY",
              "sale_price_ngn": 95000.0,
              "deposit_ngn": 10000.0,
              "quantity_available": 3,
              "is_available": true,
              "is_negotiable": true,
              "description": "With battery pack",
              "location_state": "Lagos",
              "location_lga": "Ikeja",
              "location_area": "Allen Avenue",
              "contact_phone": "08031234567",
              "created_at": "2026-12-29T00:00:00Z",
              "updated_at": "2026-12-29T01:00:00Z"
            }
            """.trimIndent()
        )!!
        assertEquals("tool-1", toolDto.listingUid)
        assertEquals("LEASE_OR_SALE", toolDto.listingType)
        assertTrue(toolDto.isNegotiable)

        val publicDto = moshi.adapter(PublicToolListingDto::class.java).fromJson(
            """
            {
              "listing_uid": "tool-1",
              "owner_user_id": "u-1",
              "owner_business_name": "Chidi Works",
              "owner_full_name": "Chidi O",
              "owner_role": "SITE_ENGINEER",
              "owner_phone": "08030000000",
              "owner_email": "chidi@example.com",
              "owner_market_or_plaza": "Allen",
              "owner_latitude": 6.6018,
              "owner_longitude": 3.3515,
              "tool_name": "Makita Drill",
              "category": "Power Tools",
              "listing_type": "LEASE",
              "tool_condition": "GOOD",
              "lease_rate_ngn": 4500.0,
              "lease_period": "DAY",
              "sale_price_ngn": 0.0,
              "deposit_ngn": 10000.0,
              "quantity_available": 3,
              "is_available": true,
              "is_negotiable": false,
              "description": "Ready",
              "location_state": "Lagos",
              "location_lga": "Ikeja",
              "location_area": "Allen",
              "contact_phone": "08031234567",
              "updated_at": "2026-12-29T01:00:00Z"
            }
            """.trimIndent()
        )!!
        assertEquals("SITE_ENGINEER", publicDto.ownerRole)
        assertEquals(6.6018, publicDto.ownerLatitude ?: 0.0, 0.0001)
    }
}
