// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example

import com.example.data.repository.SubscriptionPlanTier
import com.example.domain.calculator.QuotationCalculator
import com.example.domain.model.CalculatedQuoteDraft
import com.example.domain.model.LineItemCategory
import com.example.domain.model.LineItemDraft
import com.example.domain.model.QuoteExecutionMode
import com.example.domain.model.SiteSabiPlanEntitlements
import com.example.domain.model.StageEstimateDraft
import com.example.domain.model.TradeType
import com.example.util.WhatsAppFlowHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteSabiGrowthLogicTest {

    private val dayMs = 86_400_000L
    private val baseTime = 1_767_000_000_000L

    @Test
    fun materialsOnlyConversion_dropsLaborAndSetsLaborFeeZero() {
        val draft = CalculatedQuoteDraft(
            tradeType = TradeType.ELECTRICAL,
            executionMode = QuoteExecutionMode.FULL_SUPPLY_AND_WORK,
            scopeSummary = "2-Bedroom Wiring",
            dimensionSummary = "Standard layout",
            lineItems = listOf(
                LineItemDraft(
                    category = LineItemCategory.MATERIAL,
                    name = "2.5mm Cable",
                    specification = "Copper",
                    quantity = 10.0,
                    unit = "coil",
                    unitPrice = 35000.0,
                    stageOrder = 1,
                    stageName = "First Fix"
                ),
                LineItemDraft(
                    category = LineItemCategory.LABOR,
                    name = "Workmanship",
                    specification = "Electricians",
                    quantity = 1.0,
                    unit = "lot",
                    unitPrice = 120000.0,
                    stageOrder = 2,
                    stageName = "Termination"
                )
            ),
            stages = listOf(
                StageEstimateDraft(stageOrder = 1, stageName = "First Fix", durationDays = 2, milestonePercent = 60, estimatedCompletionEpoch = baseTime),
                StageEstimateDraft(stageOrder = 2, stageName = "Termination", durationDays = 1, milestonePercent = 40, estimatedCompletionEpoch = baseTime + dayMs)
            ),
            workerCount = 3,
            laborFee = 120000.0,
            logisticsFee = 15000.0
        )

        val result = QuotationCalculator.convertToMaterialsOnly(draft)
        assertEquals(QuoteExecutionMode.MATERIALS_ONLY, result.executionMode)
        assertEquals(0.0, result.laborFee, 0.001)
        assertEquals(0, result.workerCount)
        assertTrue(result.lineItems.none { it.category == LineItemCategory.LABOR })
        assertEquals(1, result.lineItems.size)
        assertTrue(result.scopeSummary.contains("MATERIALS ONLY"))
    }

    @Test
    fun freeTrialLasts30DaysThenAutoFallsBackToFreemium() {
        val start = baseTime
        val day15 = start + 15L * dayMs
        val day31 = start + 31L * dayMs

        // Active 1-month trial unlocks PAID features, Edit DP, and sharp portfolio images
        assertTrue(SiteSabiPlanEntitlements.isIn30DayTrial("ARTISAN", "FREE", start, day15))
        assertEquals(SubscriptionPlanTier.PAID, SiteSabiPlanEntitlements.effectivePlanTier("ARTISAN", "FREE", start, Long.MAX_VALUE, day15))
        assertTrue(SiteSabiPlanEntitlements.canEditDisplayPicture("ARTISAN", "FREE", start, Long.MAX_VALUE, day15))
        assertFalse(SiteSabiPlanEntitlements.shouldBlurPortfolioImages("ARTISAN", "FREE", start, Long.MAX_VALUE, day15))

        // Day 31 auto-falls back to Freemium: DP stays visible without Edit button, samples blurred
        assertFalse(SiteSabiPlanEntitlements.isIn30DayTrial("ARTISAN", "FREE", start, day31))
        assertEquals(SubscriptionPlanTier.FREE, SiteSabiPlanEntitlements.effectivePlanTier("ARTISAN", "FREE", start, Long.MAX_VALUE, day31))
        assertFalse(SiteSabiPlanEntitlements.canEditDisplayPicture("ARTISAN", "FREE", start, Long.MAX_VALUE, day31))
        assertTrue(SiteSabiPlanEntitlements.shouldBlurPortfolioImages("ARTISAN", "FREE", start, Long.MAX_VALUE, day31))
    }

    @Test
    fun paidAccountAutoFallsBackToFreemiumOnExpiryOrLimitHit() {
        val start = baseTime
        val expiredEnd = baseTime + 10L * dayMs
        val nowAfterExpiry = baseTime + 12L * dayMs

        // Expired paid plan -> Freemium fallback
        assertTrue(SiteSabiPlanEntitlements.isAutoFallbackFreemium("SELLER", "PAID", start, expiredEnd, nowAfterExpiry))
        assertFalse(SiteSabiPlanEntitlements.canEditDisplayPicture("SELLER", "PAID", start, expiredEnd, nowAfterExpiry))
        assertTrue(SiteSabiPlanEntitlements.shouldBlurPortfolioImages("SELLER", "PAID", start, expiredEnd, nowAfterExpiry))

        // Active paid plan that hit its subscription quota limit -> Freemium fallback
        val futureEnd = baseTime + 30L * dayMs
        assertTrue(SiteSabiPlanEntitlements.isAutoFallbackFreemium("ARTISAN", "PAID", start, futureEnd, baseTime + dayMs, limitReached = true))
        assertFalse(SiteSabiPlanEntitlements.canEditDisplayPicture("ARTISAN", "PAID", start, futureEnd, baseTime + dayMs, limitReached = true))
        assertTrue(SiteSabiPlanEntitlements.shouldBlurPortfolioImages("ARTISAN", "PAID", start, futureEnd, baseTime + dayMs, limitReached = true))
    }

    @Test
    fun whatsappFlowHelperBuildsContextualMessagesAndOfficialNumbers() {
        assertEquals("07043979846", WhatsAppFlowHelper.OFFICIAL_WHATSAPP_NUMBER)
        assertEquals("07019923947", WhatsAppFlowHelper.OFFICIAL_CALL_NUMBER)
        assertEquals("2347043979846", WhatsAppFlowHelper.normalizeNigeriaWhatsappDigits("07043979846"))

        val sampleMsg = WhatsAppFlowHelper.providerRequestSamplesMessage(
            providerName = "Emeka Electricals",
            roleLabel = "Artisan",
            verticalLabel = "Electrical",
            location = "Wuse II, Abuja",
            clientName = "Chinedu"
        )
        assertTrue(sampleMsg.contains("SAMPLE IMAGES"))
        assertTrue(sampleMsg.contains("Emeka Electricals"))

        val catalogMsg = WhatsAppFlowHelper.sellerCatalogPhotosMessage(
            shopName = "Kano Steel Depot",
            productName = "12mm Iron Rod",
            category = "Reinforcement",
            priceNgn = 11500.0,
            skuCode = "ROD-12"
        )
        assertTrue(catalogMsg.contains("CATALOG IMAGES"))
        assertTrue(catalogMsg.contains("12mm Iron Rod"))
        assertTrue(catalogMsg.contains("ROD-12"))

        val subMsg = WhatsAppFlowHelper.subscriptionPlanMessage(
            userName = "Musa Ibrahim",
            businessName = "Musa Builds",
            userRole = "ARTISAN",
            userPhone = "08012345678",
            userId = "usr-123",
            planName = "Pro Artisan / Engineer",
            planTier = "PAID",
            priceNgn = 5000.0,
            durationDays = 30,
            benefits = listOf("Unlimited quotes", "Edit DP + 10 sample slots")
        )
        assertTrue(subMsg.contains("acknowledge"))
        assertTrue(subMsg.contains("receipt"))
        assertTrue(subMsg.contains("Pro Artisan / Engineer"))

        val url = WhatsAppFlowHelper.buildWhatsAppUrl("07043979846", "Hello SiteSabi")
        assertTrue(url.startsWith("https://wa.me/2347043979846?text="))
    }

    @Test
    fun supabaseClientKeyRules_acceptsPublishableAndBlocksSecretKeys() {
        assertFalse(com.example.data.remote.SupabaseClient.isLegacyJwtKey("sb_publishable_exampleKey_1234567890"))
        assertTrue(com.example.data.remote.SupabaseClient.isLegacyJwtKey("eyJhbGciOiJIUzI1NiJ9.eyJyb2xlIjoiYW5vbiJ9.sig"))
        assertTrue(com.example.data.remote.SupabaseClient.isForbiddenSecretKey("sb_secret_do_not_expose"))
        assertFalse(com.example.data.remote.SupabaseClient.isForbiddenSecretKey("sb_publishable_exampleKey_1234567890"))
    }
}
