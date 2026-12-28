# Module 3 — Quotation PDF & Print Reporting ("Back Office")

## 1. Scope & Ownership
- **PDF & Print Engines**:
  - `app/src/main/java/com/example/pdf/QuotePdfGenerator.kt`
  - `app/src/main/java/com/example/pdf/QuotationPdfPrintService.kt`
- **Public Marketing Assets**:
  - `public/Quote_Ridge_Marketing_Flyer.pdf` (Hand-held A5 Front & Back vector marketing flyer)
  - `scripts/generate_marketing_flyer.py`
- **UI**:
  - `app/src/main/java/com/example/ui/screens/QuoteDetailScreen.kt`
  - `app/src/main/java/com/example/ui/screens/MergeQuotationsScreen.kt`
  - `app/src/main/java/com/example/ui/components/QuoteLineItemDialogs.kt`
  - `app/src/main/java/com/example/ui/components/PdfPreviewComponents.kt`
- **Formatting & FileProvider**:
  - `app/src/main/java/com/example/util/Formatters.kt`
  - `app/src/main/res/xml/file_paths.xml`

## 2. Invariants & Layout Rules
1. **Monochrome Executive Styling**:
   - Mature monochrome-slate palette (`COLOR_CHARCOAL`, `COLOR_SLATE_DARK`, `COLOR_BORDER`, `COLOR_SURFACE_SUBTLE`) — minimal color, clear hierarchy, high-contrast typography.
2. **Stage Headings Above Tables**:
   - Each construction/trade stage renders its title, duration, target completion date, milestone %, and stage subtotal **strictly above** its line-item table (`drawStageHeadingAboveTable`), never inside table rows.
   - Multi-page overflows repeat `(Continued)` headings + table column headers cleanly above remaining rows.
3. **Zero Raw Bracket Artifacts (`[]`)**:
   - `stripBrackets(...)` strips any `[` or `]` artifacts from BOQ item descriptions/specs.
   - Client-Supplied Material Readiness Checklists draw crisp vector checkboxes via Android `Canvas` instead of literal `[]` text.
4. **Personal Business Branding Stamp**:
   - Stamped with the signed-in **Artisan / Engineer** `businessName`, `fullName`, `businessPhone`, `businessAddress` (never overwriting with App Owner/Admin identity unless no subscriber brand is present).
5. **Quote Lifecycle & Actions**:
   - `QuoteDetailScreen` supports native `PdfRenderer` multi-page preview, Android `PrintManager` print/save, `FileProvider` external PDF sharing, status transitions (`DRAFT`, `SENT`, `APPROVED`), inline item qty/price overrides, notes editing, and quote duplication (subject to remaining subscriber quota).

## 3. Change Register
| Date | Summary | Files Changed | Root Cause / Context | Verdict |
|---|---|---|---|---|
| 2026-12-08 | Added top-of-file Agent Protocol directives | `QuotePdfGenerator.kt`, `QuoteDetailScreen.kt` | Protocol rollout across M3 PDF generator & detail viewer | Worked |
| 2026-12-08 | Organized `QuoteDetailScreen` with Material 3 `PrimaryTabRow` (`Overview`, `Stage BOQ` + stage filters, `Timeline & Notes`) | `QuoteDetailScreen.kt` | Eliminate long vertical scrolling while keeping branding header, status chips, and PDF bottom bar accessible | Worked |
| 2026-12-09 | Upgraded `QuotePdfGenerator.drawFinancialSummary` grand total banner (`50f` height, pure black background `#000000` with crisp pure white bold typography `11.4f` label / `16.0f` monospace Naira total) | `QuotePdfGenerator.kt` | Ensure the final payable grand total prints in bold high-contrast white-on-black | Worked |
| 2026-12-09 | Upgraded `QuoteDetailScreen` for full post-save flexibility: TopBar `Revise quote in builder`, `EditSavedQuoteHeaderDialog` (title/client/crew/transport/start date), `AddCustomLineItemDialog` (`+ Add Item`), full `EditLineItemFlexibleDialog` (name/spec/qty/unit/rate/delete), `-`/`+` stage duration steppers recalculating milestone dates, & `PaymentTermsPresetStrip` on Notes | `QuoteDetailScreen.kt`, `QuoteLineItemDialogs.kt`, `QuoteViewModel.kt`, `QuotationRepository.kt`, `MainActivity.kt`, `QuotationCalculatorTest.kt` | Eliminate locked read-only fields on saved quotes while keeping totals and dates synchronized with Room & PDFs | Worked |
| 2026-12-10 | Completed post-save BOQ & schedule CRUD: saved line-item delete confirmation dialog, category (`MATERIAL`/`LABOR`/`SERVICE`/`DAMAGES_PLUS`/`DAMAGES_MINUS`) & work-stage reassignment with `zeroLaborWhenNoLaborItems` safeguard, clickable `EditSavedStageDialog` (`stageName`, `durationDays`, `milestonePercent`) syncing `QuotationItemEntity.stageName`, & `EditSavedQuoteHeaderDialog` project/client relinking + `scopeSummary`/`dimensionSummary` | `QuoteDetailScreen.kt`, `QuoteLineItemDialogs.kt`, `QuotationRepository.kt`, `QuoteViewModel.kt`, `MainActivity.kt`, `QuotationCalculatorTest.kt` | Expose every editable `QuotationEntity`, `QuotationItemEntity`, and `ProjectStageEntity` column post-save safely | Worked |
| 2026-12-10 | Enforced `minimumInteractiveComponentSize()` (>=48dp touch targets) on `PdfPreviewDialog` `Open` and `Share PDF` action buttons during UI accessibility audit | `QuoteDetailScreen.kt` | Accessibility audit flagged preview dialog footer buttons below 48dp floor | Worked |
| 2026-12-11 | Updated `QuotePdfGenerator` & `QuoteDetailScreen` via `QuotationRepository.parseQuoteClassification` to display Two-Level Supply + Category (`Materials + Labor • Construction/Maintenance` or `Labor • Construction/Maintenance`), client-supplied labels in Labor-Only Maintenance/Construction, while keeping bold white-on-black `FINAL GRAND TOTAL` | `QuotePdfGenerator.kt`, `QuoteDetailScreen.kt`, `QuotationRepository.kt` | Ensure saved/revised quotes and exported A4 PDFs stay consistent across Two-Level modes and legacy Maintenance rows | Worked |
| 2026-12-12 | Updated `QuotePdfGenerator.drawFinancialSummary` grand total banner to crisp **bold black ink (`#000000`) on pure white (`#FFFFFF`) background** (`2.2f` black border), added stitched PNG export (`renderPdfToStitchedPngFile`), zero-permission `MediaStore` save (`saveExportToDevicePublicFolder` to Downloads/Pictures), and `QuoteDetailScreen` Print / Save PDF / Save PNG / Share PDF / Share PNG bottom sheet & preview dialog buttons | `QuotePdfGenerator.kt`, `QuoteViewModel.kt`, `QuoteDetailScreen.kt`, `MainActivity.kt` | Ensure final payable figure prints sharply in black ink on white paper and users can save, print, or share both multi-page PDF and high-res PNG | Worked |
| 2026-12-15 | Removed the Save/Share as PNG export flow (`renderPdfToStitchedPngFile`, `generatedPng`, `generatePngForSelected`, `savePngToDevice`, and Save/Share PNG buttons) while keeping PDF Preview, Save PDF, Share PDF, Open, and Print intact | `QuotePdfGenerator.kt`, `QuoteDetailScreen.kt`, `QuoteViewModel.kt`, `MainActivity.kt` | Streamline quotation export directly around multi-page A4 PDF preview, print, save, and share | Worked |
| 2026-12-16 | Added sequential multi-quote `generateMergedPdf` + `computeMergedQuoteTotals` (`CONSOLIDATED FINAL BILL`) and minimal-color two-face executive A4 flyer `FlyerPdfGenerator.generateFlyerPdf` covering all 25 TradeType verticals, flexibility/advantages, 6-step guide, flexible plan periods, and WhatsApp `07043979846` / Call `07019923947` via shared `PdfPreviewDialog` & `AppFlyerActionCard` | `QuotePdfGenerator.kt`, `FlyerPdfGenerator.kt`, `PdfPreviewComponents.kt`, `MergeQuotationsScreen.kt`, `ProfileSettingsScreen.kt`, `AuthScreens.kt`, `QuoteViewModel.kt`, `MainActivity.kt`, `QuotationCalculatorTest.kt` | Enable ordered master multi-quote billing PDFs and give owners/artisans a clean 2-face monochrome marketing/onboarding PDF flyer | Superseded |
| 2026-12-16 | Removed all flyer UI/generation from inside the Android app (`FlyerPdfGenerator.kt` deleted; `AppFlyerActionCard` removed from `AuthScreens`, `ProfileSettingsScreen`, `PdfPreviewComponents`), and built a dedicated print-ready **hand-held A5 (`420 × 595 pt`) two-face marketing flyer** directly at `public/Quote_Ridge_Marketing_Flyer.pdf` via `scripts/generate_marketing_flyer.py` with persuasive subscriber benefits, 6-step guide, all 25 verticals, flexible plan cycles, WhatsApp `07043979846`, and Call `07019923947` | `public/Quote_Ridge_Marketing_Flyer.pdf`, `scripts/generate_marketing_flyer.py`, `AuthScreens.kt`, `ProfileSettingsScreen.kt`, `PdfPreviewComponents.kt`, `QuotationCalculatorTest.kt` | Keep marketing flyer strictly in `/public/` outside the app in compact hand-held A5 two-face format tailored to convert prospective subscribers | Worked |
| 2026-12-19 | Added **7 selectable PDF formats/styles** (`PdfStylePreset`: `CLASSIC_SLATE`, `EMERALD_EXECUTIVE`, `NAVY_BLUEPRINT`, `ROYAL_CHARCOAL`, `TERRACOTTA_CRAFT`, `MINIMAL_LINE`, `BOLD_MODERN`) with distinct header, table, and grand-total renderers via `ThreadLocal<PdfPalette>` across single & merged PDFs (`QuotePdfGenerator`), `QuotationPdfPrintService` forwarding, live `PdfStyleSelectorStrip` switching inside `PdfPreviewDialog`, export sheet, `QuoteDetailScreen`, `MergeQuotationsScreen`, and `ProfileSettingsScreen`, persisted via `SessionPreferences.PDF_STYLE_PRESET`; expanded **`AppThemeMode` to 9 curated themes** (`SYSTEM`, `LIGHT`, `DARK`, `OCEAN_BLUE`, `MIDNIGHT_NAVY`, `WARM_SAND`, `FOREST_DUSK`, `ROYAL_GRAPHITE`, `AMBER_CHARCOAL`) in `SessionPreferences`, `Theme.kt`, `CommonComponents.kt`, and `ProfileSettingsScreen` | `PdfStyleModels.kt`, `QuotePdfGenerator.kt`, `QuotationPdfPrintService.kt`, `PdfPreviewComponents.kt`, `SessionPreferences.kt`, `Theme.kt`, `CommonComponents.kt`, `QuoteDetailScreen.kt`, `MergeQuotationsScreen.kt`, `ProfileSettingsScreen.kt`, `QuoteViewModel.kt`, `MainActivity.kt`, `QuotationCalculatorTest.kt` | Give subscribers 7 polished final PDF presentation styles and 9 visual app themes beyond System/Light/Dark while keeping pure-JVM unit tests safe | Worked |
| 2026-12-28 | Appended `formatLineItemSellerBadge(...)` (`Seller`, `Shop #`, star rating, `Negotiable`/`Fixed Price`) to both single & merged PDF line-item specs (`QuotePdfGenerator.kt`) and regenerated hand-held A5 two-face `/public/Quote_Ridge_Marketing_Flyer.pdf` aligned with 25 verticals, 7 PDF styles, 9 themes, Merge Quotations, Seller shops, free OpenStreetMap GPS pins, guest device-ID & peer ratings, and Smart Material Picker | `QuotePdfGenerator.kt`, `QuoteDetailScreen.kt`, `scripts/generate_marketing_flyer.py`, `public/Quote_Ridge_Marketing_Flyer.pdf` | Keep printed BOQs transparent on material supplier/negotiability and align the external marketing flyer with every shipped capability for market entry | Worked |

## 4. Protected Fixes
- **Monochrome Stage-Above-Table PDF Layout**: Stage summaries stay outside line-item tables, every stage prints its distinct total plus grand final total, and zero `[]` characters appear anywhere in the generated PDF.
- **Subscriber Branding Isolation**: Generated PDFs display the Artisan/Engineer's business identity rather than the platform owner's details.

## 5. Cross-Module Impact
- Reads `QuotationWithDetails`, `CustomerProfileEntity`, `ProjectEntity`, `QuoteStageEntity`, and `QuotationItemEntity` produced by **M1/M5/M6**.
- Respects **M4** `UserSession.hasRemainingQuoteCapacity()` before offering quote duplication.
