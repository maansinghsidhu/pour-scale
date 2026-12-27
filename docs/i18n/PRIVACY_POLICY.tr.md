# Gizlilik Politikası — PourScale

**Son güncelleme:** 27 Aralık 2026  
**Geliştirici:** Northfield Software LTD (Maani Singh)  
**Adres:** 89 Queens Head Road, Birmingham, UK  
**İletişim:** maanindersinghsidhu@gmail.com  

PourScale (`com.northfield.pourscale`), çevrimdışı öncelikli bir catering içecek, buz, züccaciye ve teklif hazırlama hesaplayıcısıdır.

## 1. Cihazınızda Yerel Olarak Saklanan Veriler
- Etkinlik profilleri, misafir sayıları, döküm oranları, tedarikçi karşılaştırmaları ve işletme marka adları, cihazınızda yerel olarak Room veritabanında ve DataStore tercihlerinde saklanır.
- Dışarı aktarılan PDF'ler, CSV ürün listeleri ve JSON yedekleri yerel olarak oluşturulur ve yalnızca Android'in sistem Paylaşım sayfasını açıkça çağırdığınızda paylaşılır.

## 2. İsteğe Bağlı Yapay Zeka Menü ve Soru Ayrıştırma
- Metin talepleri, PourScale'in cihaz içi ayrıştırıcısı kullanılarak tamamen çevrimdışı olarak ayrıştırılabilir.
- AI Menü Notu veya Fotoğraf Otomatik Ölçeklendirmesini (Google Firebase AI Logic ve Gemini 2.5 Flash kullanarak) tetiklediğinizde, oranlarınızı işlemek için yalnızca yapıştırılan soru metni veya seçilen menü fotoğrafı HTTPS üzerinden gönderilir. PourScale bu girdileri saklamaz veya satmaz.

## 3. İsteğe Bağlı Google Girişi ve Bulut Yedekleme
- PourScale'i kullanmak için hiçbir hesap gerekmez. Google Credential Manager (`Settings -> Google Sign-In`) aracılığıyla giriş yapmayı seçerseniz, kaydedilen etkinlik planlarınız ve şablonlarınız TLS üzerinden kiracı izole edilmiş Cloud Firestore veritabanımıza (`fleet-02-maani` altındaki `pour-scale`) senkronize edilir. İstediğiniz zaman çıkış yapabilirsiniz ve etkinlikleri silmek yerel kopyaları hemen kaldırır.

## 4. Abonelikler ve Ödemeler
- İsteğe Bağlı Pro abonelikleri ve Ömür Boyu Geçiş satın almaları Google Play Faturalandırma tarafından güvenli bir şekilde işlenir. Northfield Software LTD ödeme kartı bilgilerini toplamaz veya saklamaz.

## 5. Reklam Takipçisi veya Analitik SDK Yoktur
- PourScale sıfır üçüncü taraf reklam ağı ve sıfır davranışsal analitik takipçi içerir.

## 6. İletişim ve Veri Talepleri
Gizlilik soruları sormak veya isteğe bağlı bulut senkronizasyonlu kayıtların silinmesini istemek için `maanindersinghsidhu@gmail.com` adresine e-posta gönderin.

Web URL: https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#pour-scale
