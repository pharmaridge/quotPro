// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.pdf

enum class PdfHeaderStyle {
    TOP_RULE,
    SOLID_BANNER,
    LEFT_ACCENT_BAR,
    MINIMAL_HAIRLINE,
    DOUBLE_RULE_FORMAL
}

enum class PdfTableStyle {
    BOXED_ZEBRA,
    CLEAN_LINES,
    FULL_GRID,
    SOFT_PILL_ROWS
}

enum class PdfTotalBannerStyle {
    OUTLINED_WHITE,
    SOLID_PRIMARY,
    DOUBLE_BORDER_LIGHT,
    LEFT_ACCENT_CARD
}

/**
 * Seven distinct, print-ready A4 PDF formats/styles for Quote Ridge quotations and merged bills.
 * All hex strings are stored as plain Kotlin Strings so pure-JVM unit tests never touch Android Color.
 */
enum class PdfStylePreset(
    val label: String,
    val shortLabel: String,
    val description: String,
    val primaryHex: String,
    val tableHeaderHex: String,
    val accentHex: String,
    val inkHex: String,
    val mutedHex: String,
    val borderHex: String,
    val borderStrongHex: String,
    val surfaceSubtleHex: String,
    val subtotalFillHex: String,
    val deductHex: String,
    val headerStyle: PdfHeaderStyle,
    val tableStyle: PdfTableStyle,
    val totalBannerStyle: PdfTotalBannerStyle
) {
    CLASSIC_SLATE(
        label = "Classic Slate",
        shortLabel = "Classic",
        description = "Monochrome executive letterhead with crisp slate table headers.",
        primaryHex = "#1C2127",
        tableHeaderHex = "#2B323B",
        accentHex = "#4B5563",
        inkHex = "#111418",
        mutedHex = "#555D66",
        borderHex = "#D4D9DF",
        borderStrongHex = "#9AA3AE",
        surfaceSubtleHex = "#F6F7F9",
        subtotalFillHex = "#ECEFF3",
        deductHex = "#7A2E2E",
        headerStyle = PdfHeaderStyle.TOP_RULE,
        tableStyle = PdfTableStyle.BOXED_ZEBRA,
        totalBannerStyle = PdfTotalBannerStyle.OUTLINED_WHITE
    ),
    EMERALD_EXECUTIVE(
        label = "Emerald Executive",
        shortLabel = "Emerald",
        description = "Signature deep emerald header band with warm brass accents.",
        primaryHex = "#094A32",
        tableHeaderHex = "#126A49",
        accentHex = "#D6951C",
        inkHex = "#102119",
        mutedHex = "#465C52",
        borderHex = "#C8DFD4",
        borderStrongHex = "#6EA88D",
        surfaceSubtleHex = "#F2F9F5",
        subtotalFillHex = "#E4F2EB",
        deductHex = "#8C2D23",
        headerStyle = PdfHeaderStyle.SOLID_BANNER,
        tableStyle = PdfTableStyle.BOXED_ZEBRA,
        totalBannerStyle = PdfTotalBannerStyle.SOLID_PRIMARY
    ),
    NAVY_BLUEPRINT(
        label = "Navy Blueprint",
        shortLabel = "Blueprint",
        description = "Architectural navy engineering sheet with full structured grid lines.",
        primaryHex = "#0F2F57",
        tableHeaderHex = "#1A467A",
        accentHex = "#0284C7",
        inkHex = "#0F172A",
        mutedHex = "#475569",
        borderHex = "#C8D7E8",
        borderStrongHex = "#6C8EB5",
        surfaceSubtleHex = "#F2F7FC",
        subtotalFillHex = "#E3EEF9",
        deductHex = "#991B1B",
        headerStyle = PdfHeaderStyle.DOUBLE_RULE_FORMAL,
        tableStyle = PdfTableStyle.FULL_GRID,
        totalBannerStyle = PdfTotalBannerStyle.DOUBLE_BORDER_LIGHT
    ),
    ROYAL_CHARCOAL(
        label = "Royal Charcoal & Gold",
        shortLabel = "Gold",
        description = "Luxury dark obsidian banner paired with refined brass-gold trim.",
        primaryHex = "#18181B",
        tableHeaderHex = "#27272A",
        accentHex = "#B4831D",
        inkHex = "#18181B",
        mutedHex = "#52525B",
        borderHex = "#E4E4E7",
        borderStrongHex = "#A1A1AA",
        surfaceSubtleHex = "#FAF9F5",
        subtotalFillHex = "#F3EFE2",
        deductHex = "#7F1D1D",
        headerStyle = PdfHeaderStyle.SOLID_BANNER,
        tableStyle = PdfTableStyle.CLEAN_LINES,
        totalBannerStyle = PdfTotalBannerStyle.SOLID_PRIMARY
    ),
    TERRACOTTA_CRAFT(
        label = "Terracotta Craft",
        shortLabel = "Craft",
        description = "Warm sandstone and terracotta builder format with soft row accents.",
        primaryHex = "#8A3520",
        tableHeaderHex = "#A8442B",
        accentHex = "#C97D32",
        inkHex = "#2B1914",
        mutedHex = "#6B4F47",
        borderHex = "#E9D2C8",
        borderStrongHex = "#C49582",
        surfaceSubtleHex = "#FDF7F4",
        subtotalFillHex = "#F7E9E2",
        deductHex = "#6D1A1A",
        headerStyle = PdfHeaderStyle.LEFT_ACCENT_BAR,
        tableStyle = PdfTableStyle.SOFT_PILL_ROWS,
        totalBannerStyle = PdfTotalBannerStyle.LEFT_ACCENT_CARD
    ),
    MINIMAL_LINE(
        label = "Minimalist Line",
        shortLabel = "Minimal",
        description = "Ultra-clean ink-saving white layout with crisp horizontal rules.",
        primaryHex = "#111827",
        tableHeaderHex = "#374151",
        accentHex = "#6B7280",
        inkHex = "#111827",
        mutedHex = "#6B7280",
        borderHex = "#E5E7EB",
        borderStrongHex = "#9CA3AF",
        surfaceSubtleHex = "#FFFFFF",
        subtotalFillHex = "#F9FAFB",
        deductHex = "#7F1D1D",
        headerStyle = PdfHeaderStyle.MINIMAL_HAIRLINE,
        tableStyle = PdfTableStyle.CLEAN_LINES,
        totalBannerStyle = PdfTotalBannerStyle.DOUBLE_BORDER_LIGHT
    ),
    BOLD_MODERN(
        label = "Modern Indigo Studio",
        shortLabel = "Modern",
        description = "Contemporary indigo left-bar header with bold modern summary card.",
        primaryHex = "#312E81",
        tableHeaderHex = "#4338CA",
        accentHex = "#0EA5E9",
        inkHex = "#1E1B4B",
        mutedHex = "#4C4A78",
        borderHex = "#D7D6F5",
        borderStrongHex = "#818CF8",
        surfaceSubtleHex = "#F5F5FF",
        subtotalFillHex = "#EAEAFE",
        deductHex = "#991B1B",
        headerStyle = PdfHeaderStyle.LEFT_ACCENT_BAR,
        tableStyle = PdfTableStyle.SOFT_PILL_ROWS,
        totalBannerStyle = PdfTotalBannerStyle.SOLID_PRIMARY
    )
}
