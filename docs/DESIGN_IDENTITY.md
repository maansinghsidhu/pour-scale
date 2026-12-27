# PourScale (`com.northfield.pourscale`) — Design Identity

## 1. Archetype: Hospitality Prep Ledger
Warm linen paper surfaces paired with brushed copper bar-tool accents and botanical sage readiness badges. Designed to feel like an executive banquet captain's leather-bound prep ledger combined with a tactile bar-cooler packing instrument — never a generic purple Material template.

## 2. Verified Light & Dark Color Palette (`>= 4.5:1` WCAG Contrast)
All primary text and action pairs are verified for `>= 4.5:1` contrast in both Light and Dark themes:

### Light Palette (Warm Linen Paper)
- **Background / Surface:** `#FAF7F2` (Linen Paper)
- **Surface Container / Card:** `#F2ECE1` (Parchment Ledger) / `#E8DFD0` (Card Well)
- **On Surface:** `#1B1917` (Espresso Ink — `16.4:1` vs `#FAF7F2`)
- **On Surface Variant:** `#4E473F` (Roasted Umber — `8.1:1` vs `#FAF7F2`)
- **Primary:** `#A84E2B` (Deep Copper Bar-Tool — `5.2:1` vs `#FAF7F2`, `5.5:1` vs `#FFFFFF`)
- **On Primary:** `#FFFFFF`
- **Primary Container:** `#F6E2D8` / **On Primary Container:** `#4A1D0B` (`11.2:1`)
- **Secondary:** `#2D6A4F` (Botanical Sage — `6.0:1` vs `#FAF7F2`, `6.4:1` vs `#FFFFFF`)
- **On Secondary:** `#FFFFFF`
- **Tertiary:** `#2F5D6E` (Chilled Ice Slate — `6.9:1` vs `#FAF7F2`, `7.3:1` vs `#FFFFFF`)
- **Error:** `#B3261E` / **On Error:** `#FFFFFF`

### Dark Palette (Cellar Slate)
- **Background / Surface:** `#121614` (Cellar Slate)
- **Surface Container / Card:** `#1B211E` / `#242C28`
- **On Surface:** `#F3EFE8` (Chalk Linen — `15.4:1` vs `#121614`)
- **On Surface Variant:** `#C5BEB4` (`9.6:1` vs `#121614`)
- **Primary:** `#E48863` (Brushed Copper — `6.9:1` vs `#121614`)
- **On Primary:** `#2E1005` (`7.7:1`)
- **Secondary:** `#74C69D` (Sage Mint — `8.7:1` vs `#121614`)
- **On Secondary:** `#0A2418` (`9.1:1`)
- **Tertiary:** `#8ECAE6` (Crushed Ice Blue — `10.1:1` vs `#121614`)
- **On Tertiary:** `#09232E` (`9.7:1`)

- **Material You Dynamic Color:** Supported as an optional Settings toggle (`useDynamicColor`, default `false` so PourScale's Hospitality Prep Ledger brand identity leads out of the box).

## 3. Typography Pairing & Tabular Numerals
- **Display / Headings:** `Fraunces` (Variable TTF bundled in `res/font/fraunces.ttf`) — editorial hospitality serif for event titles, section headers, and quote headers.
- **Body / Tabular Counts:** `Plus Jakarta Sans` (Variable TTF bundled in `res/font/plus_jakarta_sans.ttf`) with `fontFeatureSettings = "tnum"` applied across all bottle counts, kegs, ice weights, sliders, depletion curves, and quote currency figures.
- **Font Scale Resilience:** All cards, stepper pills, and metric rows reflow cleanly at `150%` system `fontScale` without clipping or horizontal overflow.

## 4. Navigation Paradigm: 3-Stage Step-Guided Event Scaler & Live Proposal Sheet
1. **Stage 1 — Guest & Weather Profile:** Headcount slider + +/- buttons + direct entry, event duration, indoor/outdoor heat multiplier, bar service style, live `CoolerPackingCanvas`, and AI Menu/Inquiry Parser (text + Photo Picker).
2. **Stage 2 — Drink & Tray Matrix:** Drink mix ratios, custom pour size (oz) & 7% spillage buffer, chafing-pan & Sterno course matrix, and Peak Hour 1 vs. Late-Night Depletion timeline chart.
3. **Stage 3 — Live Ice, Glassware & Quote Preview:** Crushed + cube ice weight & cooler counts, 25-rack glassware buffer, itemized client proposal quote, Free CSV/plain-text prep share, and Pro branded PDF proposal + vendor cost comparison matrix.

## 5. Signature Custom Compose `Canvas` & Tactile Haptics
- **Interactive Stacked Bottle & Ice Cooler Packing Bar (`CoolerPackingCanvas`):** Smoothly animated proportional crate/cooler compartments for Wine Cases, Spirit Bottles, Beer Kegs/Cases, Chilling Ice, and Serving Ice that respond instantaneously to guest count and weather sliders, with tap-to-inspect segment callouts and `HapticFeedbackType.TextHandleMove` ticks on step changes.

## 6. Native Android Superpowers
1. **Android Share Target (`ACTION_SEND`):** Receives highlighted client inquiry emails/SMS or handwritten menu photos directly into Stage 1's Menu-to-Prep Parser.
2. **Quick Settings Tile (`PourTileService`) & Glance Home Widget (`PourScaleGlanceWidget`):** Live active-event headcount, bottle total, and ice weight summary accessible from Quick Settings or Home Screen.
