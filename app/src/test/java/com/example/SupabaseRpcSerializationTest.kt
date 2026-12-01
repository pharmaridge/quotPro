package com.example

import com.example.data.remote.BootstrapAdminRpcRequest
import com.example.data.remote.LoginRpcRequest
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
        val req = LoginRpcRequest(email = "user@quoteridge.app", password = "pw123456")
        val json = moshi.adapter(LoginRpcRequest::class.java).toJson(req)
        val map = mapAdapter.fromJson(json)!!
        assertEquals("user@quoteridge.app", map["p_email"])
        assertEquals("pw123456", map["p_password"])
    }
}
