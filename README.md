# Oto Yardımcı (AutoHelper)

Android Auto'ya bağlanmadan önce / sonra tek tuşla her şeyi açıp kapatan küçük Kotlin uygulaması.

| Buton | Ne yapar |
|---|---|
| **ÖZELLİKLERİ AÇ** | WiFi, Bluetooth ve Konum'u açar. Seçili uygulamaları (varsayılan: Google Haritalar, VLC) **Kısıtlamasız** pil moduna alır. |
| **KAPAT** | Seçili uygulamaları durdurur (force-stop) ve **Kısıtlı** pil moduna alır, böylece arka planda çalışıp pil yiyemezler. Sonra Konum, Bluetooth ve WiFi'yi kapatır. |

Yönetilecek uygulamaları "Yönetilen uygulamaları seç" butonundan değiştirebilirsin.
Ana ekranda uygulama ikonuna uzun basınca **Araba modu AÇ / KAPAT** kısayolları da çıkar.

## Nasıl çalışıyor? (Shizuku her seferinde GEREKMEZ)

| Özellik | Shizuku kapalıyken (günlük kullanım) | Shizuku açıkken |
|---|---|---|
| WiFi aç/kapat | ✓ doğrudan (uygulama bilerek `targetSdk 28` ile derleniyor) | ✓ |
| Bluetooth aç/kapat | ✓ doğrudan | ✓ |
| Konum aç/kapat | ✓ sessiz, **bir kez** Shizuku çalıştırıldıysa (uygulama kendine kalıcı `WRITE_SECURE_SETTINGS` verir). Verilmediyse Google'ın tek dokunuşluk "Konum açılsın mı?" penceresi çıkar. | ✓ |
| Haritalar / VLC | Müzik durdurulur, arka plan süreçleri temizlenir | Durdurulur ve pil modu Kısıtlı / Kısıtlamasız arasında değiştirilir |

**Öneri:** Haritalar ve VLC'nin pil ayarını kalıcı olarak **"Optimize edilmiş"** (varsayılan) bırakın.
Android Auto bu uygulamaları zaten ön planda çalıştırdığı için "Kısıtlamasız"a gerek yok, araba dışında da pil yemezler.

## Kurulum (bir kerelik, telefonun sahibi için değil kuran kişi için)

1. APK'yı kur (GitHub → Actions → son çalışma → `OtoYardimci-apk`, ya da `./gradlew assembleRelease`).
   "Eski Android sürümü için derlendi" uyarısı çıkarsa "Yine de yükle" de.
2. Shizuku'yu Play Store'dan kur.
3. Geliştirici seçeneklerini aç (Telefon hakkında → Yapım numarasına 7 kez dokun) → **Kablosuz hata ayıklama**'yı aç.
4. Shizuku → "Kablosuz hata ayıklama ile başlat" → eşleştir ve başlat.
5. Oto Yardımcı'yı aç → **Shizuku izni ver**. Logda "Kalıcı konum izni verildi" yazısını gör.
6. Bitti. Bundan sonra Shizuku'yu bir daha başlatmak gerekmez.
7. Uygulama ikonuna uzun bas → "Araba modu AÇ" ve "KAPAT" kısayollarını ana ekrana sürükle.
