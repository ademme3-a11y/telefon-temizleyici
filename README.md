# Telefon Temizleyici

Android telefondaki gereksiz dosyaları bulan ve telefonu yavaşlatan nedenleri gösteren kişisel bir uygulama. Kotlin + Jetpack Compose, açık/koyu tema.

## Özellikler

**Durum**
- 0-100 arası sağlık puanı ve olası yavaşlık nedenleri (depolama, RAM, pil sıcaklığı ve sağlığı, pil tasarruf modu, eski güvenlik yaması, çok fazla uygulama)
- **RAM kartına dokununca** arka plandaki uygulamaların işlemleri sonlandırılır ve ölçülen gerçek kazanç gösterilir
- Depolama kartına dokununca Temizlik ekranı açılır

**Temizlik**
- Depolama dökümü: türe ve klasöre göre, büyükten küçüğe
- Kopya dosyalar (SHA-256, her gruptan biri korunur), 100 MB+ dosyalar, eski APK'lar, geçici/log dosyaları, boş klasörler. Tüm listeler büyükten küçüğe sıralıdır
- **Önemli dosyalar kırmızı gösterilir, seçilemez ve silinemez**: belgeler (pdf, doc, xls, ppt…), fotoğraflar (jpg, heic, dng), yedek/anahtar dosyaları (crypt, vcf, keystore…) ve DCIM, Pictures, Movies, Documents, Music, Recordings klasörlerindeki her şey. Koruma silme fonksiyonunda da ayrıca uygulanır
- Silmeden önce onay ekranı

**Uygulamalar**
- 30+ gündür açılmayan uygulamalar, kapladıkları yere göre büyükten küçüğe; dokununca kaldırma ekranı açılır

## Bilinçli sınırlar

Android 11+ başka uygulamaların önbelleğini ve `Android/data` klasörlerini dışarıdan silmeye izin vermez. RAM temizleme yalnızca arka plan işlemlerini sonlandırır; Android bazılarını kendiliğinden yeniden başlatabilir, bu yüzden kazanç değişkendir ve her seferinde ölçülerek gösterilir.

## APK nasıl alınır

Her `main` push'unda GitHub Actions APK'yı derler.

1. Depoda **Releases → Son sürüm** sayfasından `telefon-temizleyici.apk` dosyasını telefonda indir, veya
2. **Actions** sekmesinde son çalışmadan `telefon-temizleyici-apk` artifact'ını indir.

Kurarken "bilinmeyen kaynaklardan yükleme" izni istenebilir. İlk açılışta **tüm dosyalara erişim** ve (Uygulamalar sekmesi için) **kullanım erişimi** izinlerini ver.

## Güncelleme (eski sürümün üzerine kurulum)

Her derleme `signing/temizleyici.p12` ile aynı anahtarla imzalanır ve sürüm numarası her derlemede artar. Bu yüzden yeni APK, eskisini silmeden üzerine kurulur ve izinler/ayarlar korunur.

Bu anahtar depoda durduğu için **depoyu private tut**. Anahtarı değiştirirsen uygulamayı bir kez kaldırıp yeniden kurman gerekir.

## Yerel derleme

Android Studio ile projeyi açman yeterli. Komut satırı için Gradle 8.9 ve JDK 17: `gradle assembleDebug`.
