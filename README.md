# Telefon Temizleyici

Android telefondaki gereksiz dosyaları bulan ve telefonu yavaşlatan nedenleri gösteren kişisel bir uygulama. Kotlin + Jetpack Compose.

## Özellikler

**Yavaşlık sekmesi**
- Depolama doluluğu (boş alan %10'un altındaysa uyarı)
- RAM durumu, pil sıcaklığı ve pil sağlığı
- Pil tasarruf modu, eski güvenlik yaması, çok fazla yüklü uygulama

**Temizlik sekmesi**
- Kopya dosyalar (SHA-256 ile, her gruptan biri korunur)
- Büyük dosyalar (100 MB+)
- Eski APK dosyaları
- Geçici/log dosyaları ve küçük resim önbellekleri
- Boş klasörler
- Silmeden önce onay ekranı

**Uygulamalar sekmesi**
- 30 günden uzun süredir açılmayan uygulamalar; dokununca kaldırma ekranı açılır

## Bilinçli sınırlar

Android 11+ başka uygulamaların önbelleğini ve `Android/data` klasörlerini dışarıdan silmeye izin vermez, arka plan uygulamalarını zorla kapatıp RAM "boşaltmak" da işe yaramaz. Bu uygulama bunları vaat etmez.

## APK nasıl alınır

Her `main` push'unda GitHub Actions APK'yı derler.

1. Depoda **Releases → Son sürüm** sayfasından `telefon-temizleyici.apk` dosyasını telefonda indir, veya
2. **Actions** sekmesinde son çalışmadan `telefon-temizleyici-apk` artifact'ını indir.

Kurarken "bilinmeyen kaynaklardan yükleme" izni istenebilir. İlk açılışta **tüm dosyalara erişim** ve (Uygulamalar sekmesi için) **kullanım erişimi** izinlerini ver.

## Yerel derleme

Android Studio ile projeyi açman yeterli. Komut satırı için Gradle 8.9 ve JDK 17: `gradle assembleDebug`.
