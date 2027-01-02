// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.domain.model

const val GENERAL_ENGINEERING_CATEGORY = "General Engineering"

fun TradeType.catalogCategory(): String = when (this) {
    TradeType.ALUMINUM -> "Aluminum"
    TradeType.WELDING -> "Welding"
    TradeType.BLOCKWORK -> "Blockwork & Masonry"
    TradeType.IRON_BENDING -> "Iron Bending"
    TradeType.ROOFING_WOOD -> "Woodwork & Roofing"
    TradeType.EXCAVATION_CONCRETE -> "Excavation & Concrete"
    TradeType.PLASTERING -> "Plastering & Rendering"
    TradeType.PAINTING -> "Painting"
    TradeType.CABINETRY_JOINERY -> "Cabinetry & Joinery"
    TradeType.GLASS_CUBICLES -> "Glass & Cubicles"
    TradeType.ELECTRICAL -> "Electrical"
    TradeType.PLUMBING -> "Plumbing"
    TradeType.BOREHOLE_WATER -> "Borehole & Water"
    TradeType.SOLAR -> "Solar & Power"
    TradeType.TILING -> "Tiling"
    TradeType.POP -> "P.O.P. & Ceilings"
    TradeType.INTERLOCK -> "Interlocking & Paving"
    TradeType.LANDSCAPING -> "Landscaping & Garden"
    TradeType.HVAC_AC -> "HVAC & AC"
    TradeType.SECURITY_CCTV -> "CCTV & Security"
    TradeType.SMART_ACCESS -> "Smart & Access"
    TradeType.SCAFFOLD_RENTAL -> "Scaffolding & Hire"
    TradeType.ARCHITECTURE -> "Architecture"
    TradeType.SITE_ENGINEERING -> "Site Engineering"
    TradeType.SURVEY_GEOTECH -> "Survey & Geotech"
}

val ALL_MATERIAL_CATALOG_CATEGORIES: List<String> = TradeType.entries.map { it.catalogCategory() }

val ALL_SERVICE_CATALOG_CATEGORIES: List<String> = ALL_MATERIAL_CATALOG_CATEGORIES + GENERAL_ENGINEERING_CATEGORY

fun tradeForCatalogCategory(rawCategory: String): TradeType? {
    val clean = rawCategory.trim()
    if (clean.isEmpty()) return null
    return TradeType.entries.firstOrNull { trade ->
        trade.catalogCategory().equals(clean, ignoreCase = true) ||
            trade.name.equals(clean, ignoreCase = true) ||
            trade.shortTitle.equals(clean, ignoreCase = true)
    }
}

fun normalizeCatalogCategory(rawCategory: String): String {
    val clean = rawCategory.trim()
    if (clean.equals(GENERAL_ENGINEERING_CATEGORY, ignoreCase = true)) {
        return GENERAL_ENGINEERING_CATEGORY
    }
    return tradeForCatalogCategory(clean)?.catalogCategory() ?: clean
}

fun allowedMaterialCategoriesFor(enabledTrades: List<TradeType>): List<String> {
    val source = enabledTrades.ifEmpty { TradeType.entries }
    return source.map { it.catalogCategory() }.distinct()
}

fun allowedServiceCategoriesFor(
    enabledTrades: List<TradeType>,
    includeGeneralEngineering: Boolean
): List<String> {
    val base = allowedMaterialCategoriesFor(enabledTrades)
    return if (includeGeneralEngineering) base + GENERAL_ENGINEERING_CATEGORY else base
}

fun isMaterialCategoryAllowed(
    rawCategory: String,
    enabledTrades: List<TradeType>,
    isUserCustomUnscoped: Boolean = false
): Boolean {
    val matchedTrade = tradeForCatalogCategory(rawCategory)
    if (matchedTrade != null) {
        return matchedTrade in enabledTrades
    }
    return isUserCustomUnscoped && !rawCategory.equals(GENERAL_ENGINEERING_CATEGORY, ignoreCase = true)
}

fun isServiceCategoryAllowed(
    rawCategory: String,
    enabledTrades: List<TradeType>,
    includeGeneralEngineering: Boolean,
    isUserCustomUnscoped: Boolean = false
): Boolean {
    val clean = rawCategory.trim()
    if (clean.equals(GENERAL_ENGINEERING_CATEGORY, ignoreCase = true)) {
        return includeGeneralEngineering
    }
    val matchedTrade = tradeForCatalogCategory(clean)
    if (matchedTrade != null) {
        return matchedTrade in enabledTrades
    }
    return isUserCustomUnscoped
}
