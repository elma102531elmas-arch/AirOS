# AIROS Launcher

Akıcı, sade Android ana ekranı (Java, hiçbir harici kütüphane yok, minSdk 26).

## Özellikler
- Telefonun gerçek ana ekranı olur (Ana ekran tuşu AIROS'u açar)
- Büyük saat + tarih (saate dokun → alarmlar)
- Dock (en fazla 5 uygulama, ilk açılışta Telefon/Mesaj/Tarayıcı/Kamera/Galeri otomatik)
- Yukarı kaydır → parmağı takip eden uygulama çekmecesi, hıza göre açılıp kapanır
- Türkçe uyumlu arama (ı/i, ş/s fark etmez), Enter → ilk sonucu aç ya da web'de ara
- Uygulamaya basılı tut → Ana ekrana ekle / Dock'a ekle / Uygulama bilgisi / Kaldır
- Boş alana basılı tut → Duvar kâğıdı, sütun sayısı (4/5), yazılar, varsayılan yap
- Aşağı kaydır → bildirim paneli
- Uygulama yüklenince/silinince liste kendini yeniler

## APK alma (PC olmadan, GitHub ile)
1. GitHub'da yeni bir repo aç.
2. Bu klasörün **tüm içeriğini** (gizli `.github` klasörü dahil) repoya yükle.
3. **Actions** sekmesi → "AIROS APK" otomatik çalışır (~3-4 dk).
4. Bitince çalıştırmaya gir → en altta **AIROS-Launcher-APK** → indir, zip'i aç, APK'yı kur.
5. Açılınca "Varsayılan yap" de → Ana ekran uygulaması olarak **AIROS** seç.

## Android Studio ile
Klasörü aç → Studio Gradle'ı kendisi kurar → Run.
