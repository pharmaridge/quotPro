package com.example

import com.example.data.repository.AdminAccountFilter
import com.example.data.repository.AdminAccountStatus
import com.example.data.repository.ManagedUserAccount
import com.example.data.repository.computeAdminDashboardStats
import com.example.data.repository.filterManagedAccounts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class AdminDashboardLogicTest {

    private val now = 1_765_000_000_000L

    private fun sampleUser(
        id: String,
        name: String,
        business: String,
        role: String = "ARTISAN",
        daysOffset: Long = 30L,
        maxQuotes: Int = 25,
        isActive: Boolean = true
    ) = ManagedUserAccount(
        id = id,
        email = "$id@quoteridge.test",
        fullName = name,
        businessName = business,
        businessPhone = "08012345678",
        businessAddress = "Lagos",
        role = role,
        subscriptionStartEpoch = now - TimeUnit.DAYS.toMillis(5),
        subscriptionEndEpoch = now + TimeUnit.DAYS.toMillis(daysOffset),
        maxQuotes = maxQuotes,
        isActive = isActive
    )

    @Test
    fun statusClassificationCoversOwnerActiveExpiringExpiredAndSuspended() {
        val owner = sampleUser("admin", "Owner", "Quote Ridge", role = "ADMIN", daysOffset = -10, isActive = true)
        val active = sampleUser("u1", "Tunde", "Tunde Metals", daysOffset = 20, isActive = true)
        val expiring = sampleUser("u2", "Chidi", "Chidi Aluminum", daysOffset = 3, isActive = true)
        val expired = sampleUser("u3", "Bola", "Bola Blocks", daysOffset = -2, isActive = true)
        val suspended = sampleUser("u4", "Musa", "Musa Roofing", daysOffset = 20, isActive = false)

        assertEquals(AdminAccountStatus.OWNER, owner.status(now))
        assertEquals(AdminAccountStatus.ACTIVE, active.status(now))
        assertEquals(AdminAccountStatus.EXPIRING_SOON, expiring.status(now))
        assertEquals(AdminAccountStatus.EXPIRED, expired.status(now))
        assertEquals(AdminAccountStatus.SUSPENDED, suspended.status(now))
        assertFalse(active.isExpired(now))
        assertTrue(expired.isExpired(now))
        assertEquals(4L, expiring.daysRemaining(now))
        assertEquals(0L, expired.daysRemaining(now))
    }

    @Test
    fun computeStatsExcludesAdminAndCountsRolesAndStatuses() {
        val accounts = listOf(
            sampleUser("admin", "Owner", "Quote Ridge", role = "ADMIN"),
            sampleUser("u1", "Ayo", "Ayo Fab", role = "ARTISAN", daysOffset = 25, isActive = true),
            sampleUser("u2", "Ngozi", "Ngozi Civil", role = "SITE_ENGINEER", daysOffset = 4, isActive = true),
            sampleUser("u3", "Kemi", "Kemi Steel", role = "ARTISAN", daysOffset = -1, isActive = true),
            sampleUser("u4", "Dapo", "Dapo Build", role = "SITE_ENGINEER", daysOffset = 15, isActive = false)
        )

        val stats = computeAdminDashboardStats(accounts, now)
        assertEquals(4, stats.totalRegistered)
        assertEquals(2, stats.activeCount)
        assertEquals(2, stats.expiringOrExpiredCount)
        assertEquals(1, stats.suspendedCount)
        assertEquals(2, stats.artisanCount)
        assertEquals(2, stats.engineerCount)
    }

    @Test
    fun filterManagedAccountsMatchesQueryAndRoleStatusFilters() {
        val accounts = listOf(
            sampleUser("admin", "Owner", "Quote Ridge", role = "ADMIN"),
            sampleUser("u1", "Ayo", "Ayo Aluminum Works", role = "ARTISAN", daysOffset = 25, isActive = true),
            sampleUser("u2", "Ngozi", "Ngozi Civil Eng", role = "SITE_ENGINEER", daysOffset = 4, isActive = true),
            sampleUser("u3", "Kemi", "Kemi Steel", role = "ARTISAN", daysOffset = -3, isActive = true),
            sampleUser("u4", "Dapo", "Dapo Build", role = "SITE_ENGINEER", daysOffset = 15, isActive = false)
        )

        assertEquals(4, filterManagedAccounts(accounts, "", AdminAccountFilter.ALL, now).size)
        assertEquals(listOf("u1", "u2"), filterManagedAccounts(accounts, "", AdminAccountFilter.ACTIVE, now).map { it.id })
        assertEquals(listOf("u4"), filterManagedAccounts(accounts, "", AdminAccountFilter.SUSPENDED, now).map { it.id })
        assertEquals(listOf("u2", "u3"), filterManagedAccounts(accounts, "", AdminAccountFilter.EXPIRING_OR_EXPIRED, now).map { it.id })
        assertEquals(listOf("u1", "u3"), filterManagedAccounts(accounts, "", AdminAccountFilter.ARTISANS, now).map { it.id })
        assertEquals(listOf("u2", "u4"), filterManagedAccounts(accounts, "", AdminAccountFilter.ENGINEERS, now).map { it.id })
        assertEquals(listOf("u1"), filterManagedAccounts(accounts, "aluminum", AdminAccountFilter.ALL, now).map { it.id })
    }
}
