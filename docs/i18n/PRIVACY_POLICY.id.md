# Kebijakan Privasi — PourScale

**Terakhir diperbarui:** 27 Desember 2026  
**Pengembang:** Northfield Software LTD (Maani Singh)  
**Alamat:** 89 Queens Head Road, Birmingham, UK  
**Kontak:** maanindersinghsidhu@gmail.com  

PourScale (`com.northfield.pourscale`) adalah kalkulator persiapan minuman katering, es, perlengkapan makan, dan proposal yang mengutamakan offline.

## 1. Data yang Disimpan Secara Lokal di Perangkat Anda
- Profil acara, jumlah tamu, rasio penuangan, perbandingan vendor, dan nama merek bisnis disimpan secara lokal di perangkat Anda dalam database Room pada perangkat dan preferensi DataStore.
- PDF yang diekspor, daftar ambil CSV, dan cadangan JSON dihasilkan secara lokal dan dibagikan hanya ketika Anda secara eksplisit memanggil lembar Berbagi sistem Android.

## 2. Pemindaian Menu & Pertanyaan AI Opsional
- Pertanyaan teks dapat diurai sepenuhnya secara offline menggunakan pengurai pada perangkat PourScale.
- Saat Anda memicu Catatan Menu AI atau Poto Skala Otomatis (menggunakan Google Firebase AI Logic dengan Gemini 2.5 Flash), hanya teks pertanyaan yang ditempel atau foto menu yang dipilih yang dikirim melalui HTTPS untuk memproses rasio Anda. PourScale tidak menyimpan atau menjual masukan tersebut.

## 3. Google Sign-In & Cadangan Cloud Opsional
- PourScale tidak memerlukan akun untuk digunakan. Jika Anda memilih untuk masuk melalui Google Credential Manager (`Settings -> Google Sign-In`), rencana dan prasetel acara yang Anda simpan disinkronkan melalui TLS ke database Cloud Firestore yang terisolasi (`pour-scale` di bawah proyek `fleet-02-maani`). Anda dapat keluar kapan saja, dan menghapus acara akan segera menghapus salinan lokal.

## 4. Langganan & Pembayaran
- Langganan Pro opsional dan pembelian Tiket Seumur Hidup diproses secara aman oleh Google Play Billing. Northfield Software LTD tidak mengumpulkan atau menyimpan detail kartu pembayaran.

## 5. Tanpa Pelacak Iklan atau SDK Analitik
- PourScale menyertakan nol jaringan iklan pihak ketiga dan nol pelacak analitik perilaku.

## 6. Permintaan Kontak & Data
Untuk mengajukan pertanyaan privasi atau meminta penghapusan catatan yang disinkronkan cloud opsional, email `maanindersinghsidhu@gmail.com`.

Web URL: https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#pour-scale
