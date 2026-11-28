# Oto Yardımcı (AutoHelper)

Android Auto'ya bağlanmadan önce / sonra tek tuşla her şeyi açıp kapatan küçük Kotlin uygulaması.

| Buton | Ne yapar |
|---|---|
| **ÖZELLİKLERİ AÇ** | WiFi, Bluetooth ve Konum'u açar. Seçili uygulamaları (varsayılan: Google Haritalar, VLC) **Kısıtlamasız** pil moduna alır. |
| **KAPAT** | Seçili uygulamaları durdurur (force-stop) ve **Kısıtlı** pil moduna alır, böylece arka planda çalışıp pil yiyemezler. Sonra Konum, Bluetooth ve WiFi'yi kapatır. |

Yönetilecek uygulamaları "Yönetilen uygulamaları seç" butonundan değiştirebilirsin.
Ana ekranda uygulama ikonuna uzun basınca **Araba modu AÇ / KAPAT** kısayolları da çıkar.

## Neden Shizuku gerekiyor?

Android 10'dan beri normal uygulamalar WiFi'yi, Android 13'ten beri Bluetooth'u açıp kapatamıyor.
Konum ve başka uygulamaların pil ayarları da hiçbir zaman normal uygulamalara açık olmadı.
[Shizuku](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) root gerektirmeden
uygulamaya ADB (shell) yetkisi veriyor. Uygulama şu komutları çalıştırıyor:

- `cmd wifi set-wifi-enabled …` / `svc wifi …`
- `cmd bluetooth_manager enable|disable` / `svc bluetooth …`
- `cmd location set-location-enabled …`
- `am force-stop`, `cmd appops set <paket> RUN_ANY_IN_BACKGROUND allow|ignore`, `cmd deviceidle whitelist +|-<paket>`

## Kurulum

1. APK'yı telefona kur (GitHub → Actions → son çalışma → `OtoYardimci-apk`, ya da `./gradlew assembleRelease`).
2. Shizuku'yu Play Store'dan kur.
3. Geliştirici seçeneklerini aç (Telefon hakkında → Yapım numarasına 7 kez dokun).
4. Geliştirici seçenekleri → **Kablosuz hata ayıklama**'yı aç.
5. Shizuku → "Kablosuz hata ayıklama ile başlat" → eşleştir ve başlat.
6. Oto Yardımcı'yı aç → **Shizuku izni ver**.

> Telefon her yeniden başladığında Shizuku'yu bir kez tekrar başlatman gerekir (Shizuku'nun kısıtı).
