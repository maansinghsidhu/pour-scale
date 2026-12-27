# PourScale (`pour-scale`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #10 of 150 (Wave 1 · Position #10/30)
- **Package ID:** `com.northfield.pourscale`
- **Google Play Title (`<= 30` chars):** `PourScale: Catering Drink Calc`
- **Cluster & Pillar:** `A5` — Independent Logistics, Events, Hospitality, Rental & Service Solopreneurs (Pillar A — Field Trade & Solo-Business Estimators/Inspectors)
- **Research Rubric Score:** **91/100**
- **Firebase Blaze Project:** `fleet-02-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `pour-scale-kbkyx`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `pour-scale`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#pour-scale`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Exact bottles, ice, and trays for every headcount—offline.
- **Competitor Gap Verified:** Small-scale caterers and mobile bartenders complain of SaaS-ification fatigue ($15-$50/mo per tool), rigid spreadsheets that break on variable guest counts, and missing physical logistics outputs like chilled ice weight, glassware rack counts, and mixer bottle rounding.
- **Primary ASO Keyword:** `catering drink calculator`
- **Secondary ASO Keywords:** `mobile bartender event calculator`, `party drink ice estimator`, `catering food quantity planner`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Step-Guided Event Scaler & Live Proposal Sheet (3-stage stepper: Guest/Weather Profile -> Drink/Tray Matrix -> Live Ice/Glassware & Quote Preview)**
- **Design Archetype:** Hospitality Prep Ledger — warm linen paper, copper bar-tool accent, and botanical sage status badges
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#FAF7F2` · Dark Surface: `#121614`
  - Primary Accent: `#B85C38` · Secondary Accent: `#2D6A4F`
- **Typography Pairing:** Fraunces SemiBold (headings) + Plus Jakarta Sans Medium (tabular counts) (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Interactive Compose Canvas Stacked Bottle & Ice Cooler Packing Bar showing whole cases, kegs, and pounds of ice scaled smoothly as the guest slider moves
- **Native Android Superpower:** Android Share Target receiving pasted email/SMS event inquiries straight into the headcount scaler + Quick Settings tile for live event countdown/prep checklist
- **Permissions Policy:** None (zero sensitive runtime permissions; use zero-permission Android Photo Picker where image import is needed)

## 3. Core Pure-Kotlin Domain Engine
Event Consumption Scaler: models drinks_per_guest = base_first_hour_rate + ((duration_hrs - 1) * hourly_decay_rate) * weather_temp_factor * bar_type_weight (beer/wine vs full-cocktails); converts total pours to whole bottles/kegs via pour_oz and 7% spillage buffer; computes crushed + cube ice_lbs = guest_count * (1.5_chilling + 0.5_serving) * outdoor_heat_mult; calculates chafing-pan tray counts and glassware rack buffers.

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline guest-count drink, ice & tray scaler for 1 active event with zero login wall and zero ads
- Customizable pours-per-bottle, glassware buffer & outdoor temperature multipliers
- Live interactive timeline breakdown of peak first-hour vs. late-night bar depletion
- Instant plain-text & CSV prep shopping list share for liquor store & rental pickup

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`pourscale_pro_monthly`): `$4.99/mo`
  - Annual Subscription (`pourscale_pro_yearly`): `$34.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`pourscale_pro_lifetime`): `$59.99`
- **Pro Features:**
- Gemini 2.5 Flash menu-note & email inquiry parser into scaled cocktail, tray & allergen prep lists
- Multi-device event & recipe library sync via Google Sign-In & Cloud Firestore
- Client-ready branded PDF Bar & Catering Proposal with itemized service fee, ice & rental quote
- Unlimited multi-event calendar history, custom bar-package presets & liquor vendor cost-comparison matrix
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  Menu-to-Prep-List & Dietary Multiplier Assistant (gemini-2.5-flash): parses pasted client inquiry text or photographed handwritten menu notes into structured drink/appetizer ratios, allergen flags, and automated shopping/rental unit counts.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`event_proposals`, `drink_recipes`, `equipment_kits`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `android-qa-testing`
- `android-release-aso`
- `release-readiness-gate`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-scale-wedding-bar-headcount.yaml`
- `.maestro/02-adjust-ice-glassware-buffer.yaml`
- `.maestro/03-generate-event-proposal-summary.yaml`
