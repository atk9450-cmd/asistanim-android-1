# Asistanım · Kübra (v2.1)

Premium görünümlü, **cihaz içinde** çalışan kişisel asistan uygulaması.  
Android WebView + yerel JavaScript + Android TextToSpeech köprüsü.

## v2’de neler değişti / profesyonelleşti?

- Temiz, okunabilir ve modüler HTML/CSS/JS (minified tek satır yerine)
- Modern dark premium arayüz, soft animasyonlar, modal tabanlı düzenleme (prompt() yerine)
- Geliştirilmiş Android köprüsü: TTS hazır olana kadar kuyruk, ses listesi (kalite bilgisiyle), stop, cihaz bilgisi, toast
- Daha iyi izin yönetimi (mikrofon), WebView güvenlik ayarları
- Veri sürümleme + eski v1 kayıtlarından otomatik migrasyon
- Yedek alma / yükleme (JSON)
- Sesli komut yönlendirmesi (takvim, finans, ödev, araç…)
- Matematik / okuma / yazma alıştırmaları iyileştirildi
- Yakıt ortalama tüketim hesabı
- Profil alanları: kullanıcı adı, asistan adı, çocuk, sınıf, araç, şirket
- Versiyon 2.0.0, minSdk 24, target/compile SDK 35

## Modüller

| Modül | Açıklama |
|-------|----------|
| Kübra | Yerel kural tabanlı sohbet + TTS |
| Finans | Gelir/gider, aylık özet |
| Aile & okul | Notlar |
| Ödevler | Çocuk ödev listesi |
| Öğretmen | Alıştırmalar + **yerel ödev çözücü** (matematik adım adım, kelime problemi) + fotoğraflı ödev notu |
| Araç | Yakıt kayıtları + L/100km |
| Takvim | Hatırlatıcılar |
| Şirket | İş notları |
| Akıllı ev | **Tam interaktif panel**: ışıklar, klima, prizler, kapı kilidi, sahneler (iyi geceler / film / evden çıkış) — yerel simülasyon |
| Dosyalar | Etiket listesi |
| Ayarlar | Profil, ses, yedek, sıfırlama |

## Önemli sınırlar (dürüst)

- **Gerçek AI sohbeti yok** – yanıtlar yerel kurallara dayanır. Bulut AI için güvenli sunucu + API anahtarı gerekir (APK içine anahtar gömülmemelidir).
- **OCR yok** – fotoğraftaki yazıyı otomatik okumaz; soruyu yazman veya not alman gerekir. Matematik ve basit kelime problemleri **yerel çözücü** ile çözülür.
- **Akıllı ev gerçek cihazlara bağlı değil** – panel tam çalışır (durum localStorage’da), ancak Philips Hue / Tuya / Home Assistant vb. için ayrı API entegrasyonu gerekir.
- Tüm veriler `localStorage` içinde, sadece bu cihazda tutulur.

## APK oluşturma

### A) GitHub üzerinden (önerilen – bilgisayarda Android Studio gerekmez)

1. **GitHub’da yeni repo oluştur**  
   - github.com → New repository  
   - İsim örn. `asistanim-android`  
   - Public veya Private

2. **Bu proje klasörünü yükle**

   Terminalde (klasörün içindeyken):

   ```bash
   git init
   git add .
   git commit -m "Asistanim v2.1"
   git branch -M main
   git remote add origin https://github.com/KULLANICI_ADIN/asistanim-android.git
   git push -u origin main
   ```

   (GitHub web arayüzünden de dosyaları sürükleyip bırakabilirsin.)

3. **Actions’ı çalıştır**  
   - Repo sayfasında **Actions** sekmesine gir  
   - Sol menüden **Build APK** workflow’unu seç  
   - **Run workflow** → **Run workflow** (manuel)  
   - Veya `main` dalına her push’ta otomatik çalışır

4. **APK’yı indir**  
   - Actions → yeşil tikli çalıştırmaya tıkla  
   - Sayfanın altında **Artifacts** → **asistanim-debug-apk**  
   - ZIP indir → içinden `.apk` dosyasını çıkar  
   - Telefona at, “Bilinmeyen kaynaklardan yükleme”ye izin ver, kur

Workflow dosyası: `.github/workflows/build-apk.yml`

> Debug APK imzalıdır (debug keystore). Günlük kullanım için yeterli. Play Store için release imzası gerekir.

### B) Android Studio ile (bilgisayarında)

1. Android Studio (Giraffe veya üzeri) + **JDK 17**
2. Android SDK Platform **35**
3. Bu klasörü Android Studio ile aç → Gradle Sync
4. **Build → Build Bundle(s) / APK(s) → Build APK(s)**

```
minSdk          24
targetSdk       35
compileSdk      35
AGP             8.7.3
versionName     2.1.0
```

## Proje yapısı

```
asistanim-android-pro/
├── .github/workflows/build-apk.yml   ← GitHub Actions
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── assets/index.html         ← tüm arayüz + mantık
│       ├── java/.../MainActivity.java
│       └── res/
├── build.gradle
├── settings.gradle
├── gradle.properties
└── README.md
```

## Geliştirme notları

- Arayüz tamamen `assets/index.html` içindedir; WebView sadece host + TTS köprüsüdür.
- TTS için cihazda Türkçe ses paketi kurulu olmalıdır (özellikle kadın sesi için).
- Sesli komut Web Speech API’ye bağlıdır; destek cihaza göre değişir.
