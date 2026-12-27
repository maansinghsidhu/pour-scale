# Privacy Policy — PourScale

**Last updated:** December 27, 2026  
**Developer:** Northfield Software LTD (Maani Singh)  
**Address:** 89 Queens Head Road, Birmingham, UK  
**Contact:** maanindersinghsidhu@gmail.com  

PourScale (`com.northfield.pourscale`) is an offline-first catering beverage, ice, glassware, and proposal prep calculator.

## 1. Data Stored Locally on Your Device
- Event profiles, guest headcounts, pour ratios, vendor comparisons, and business branding names are stored locally on your device in an on-device Room database and DataStore preferences.
- Exported PDFs, CSV picklists, and JSON backups are generated locally and shared only when you explicitly invoke Android's system Share sheet.

## 2. Optional AI Menu & Inquiry Parsing
- Text inquiries can be parsed completely offline using PourScale's on-device parser.
- When you trigger AI Menu-Note or Photo Auto-Scaling (using Google Firebase AI Logic with Gemini 2.5 Flash), only the pasted inquiry text or selected menu photo you choose is sent over HTTPS to process your scaling ratios. PourScale does not retain or sell those inputs.

## 3. Optional Google Sign-In & Cloud Backup
- PourScale requires no account to use. If you choose to sign in via Google Credential Manager (`Settings -> Google Sign-In`), your saved event plans and presets are synced over TLS to our tenant-isolated Cloud Firestore database (`pour-scale` under project `fleet-02-maani`). You can sign out at any time, and deleting events removes local copies immediately.

## 4. Subscriptions & Payments
- Optional Pro subscriptions and Lifetime Pass purchases are processed securely by Google Play Billing. Northfield Software LTD does not collect or store payment card details.

## 5. No Ad Trackers or Analytics SDKs
- PourScale includes zero third-party advertising networks and zero behavioral analytics trackers.

## 6. Contact & Data Requests
To ask privacy questions or request deletion of optional cloud-synced records, email `maanindersinghsidhu@gmail.com`.

Web URL: https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#pour-scale
