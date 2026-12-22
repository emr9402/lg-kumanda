# LG Smart Kumanda (NetCast / 6 Haneli Şifre)

Android 8 – Android 17 (Samsung One UI 9 ve GMS'siz Huawei dahil) uyumlu, modern Jetpack Compose LG NetCast Wi-Fi kumanda uygulaması.

## Telefondan GitHub Actions ile APK Alma Adımları
1. Bu `.zip` dosyasını telefonunda bir klasöre çıkar.
2. [github.com](https://github.com) üzerinde yeni bir depo (Repository) oluştur (ör. `lg-kumanda`, **Public** veya **Private** olabilir).
3. **Add file → Upload files** seçeneğiyle `.zip` içindeki tüm dosya ve klasörleri (`.github` klasörü dahil) depoya yükleyip **Commit changes** butonuna bas.
   - *İpucu:* Telefon tarayıcısı klasör yüklemekte zorlanırsa, tarayıcıda **Masaüstü sitesi** modunu açabilir veya `github.dev` / Termux `git push` kullanabilirsin.
4. Deponun üst menüsünden **Actions** sekmesine gir. **Build LG Kumanda APK** işinin yeşil tik almasını bekle (~2-3 dakika).
5. Biten işin içine girip en alttaki **Artifacts** bölümünden **`LG-Smart-Kumanda-APK`** dosyasını indir, içindeki `app-debug.apk` dosyasını telefonuna kur.

## Sonraki Geliştirmeler
- Arayüzü veya sesli komutları geliştirmek için doğrudan GitHub'dan `app/src/main/java/com/example/lgremote/MainActivity.kt` dosyasını düzenleyip kaydet; Actions otomatik olarak yeni APK'yı üretecektir.
