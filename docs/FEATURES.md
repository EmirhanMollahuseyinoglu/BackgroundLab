# Özellik Listesi

**Proje:** BackgroundLab — Mobile Programming, Project 15: Background Processing
**Ekip:** Emirhan, Umut

**Amaç:** Android'in arka plan çalışma kısıtlarını (Doze, App Standby, API seviyesine göre gelen limitler) öğrenmek; aynı işi farklı yöntemlerle yapıp hangisinin ne zaman çalıştığını ve pile etkisini karşılaştırmak.

## 1. Ana özellikler

Proje dokümanındaki 5 teslimat F1–F5 olarak alındı. F6 hepsinin ortak kullandığı log altyapısı.

> **Not (Aşama 3):** F2 (arka plan veri senkronu) ekip kararıyla uygulamadan kaldırıldı.
> Diğer özelliklerin numaraları, kod ve test dokümanlarıyla uyumlu kalsın diye değiştirilmedi.

| No | Özellik | Ne yapar? | Kullanılan API | Sorumlu | Öncelik |
|----|---------|-----------|----------------|---------|---------|
| F1 | Görev zamanlayıcı | Aynı test işini farklı yöntemlerle planlar, sonuçları listeler | WorkManager, JobScheduler, AlarmManager | Emirhan + Umut | Zorunlu |
| F3 | Müzik çalar | Uygulama arka plandayken müzik çalar, bildirimden kontrol edilir | Foreground Service, Media3 | Umut | Zorunlu |
| F4 | Pil karşılaştırması | Yöntemlerin kaç kez çalıştığını ve gecikmesini karşılaştırır | Room, Battery Historian, power profile | Emirhan + Umut | Zorunlu |
| F5 | Doze test aracı | Doze / App Standby'da hangi işin çalışıp hangisinin ertelendiğini gösterir | adb, AlarmManager | Umut | Zorunlu |
| F6 | Log ekranı | Tüm arka plan işlerinin kayıtlarını tek listede gösterir | Room, Flow | Emirhan | Zorunlu |

## 2. Alt özellikler

### F1 — Görev zamanlayıcı
- **F1.1** OneTimeWorkRequest ile tek seferlik iş *(Emirhan)*
- **F1.2** Constraints: sadece internet varken / şarjdayken / pil düşük değilken çalışsın *(Emirhan)*
- **F1.3** PeriodicWorkRequest ile 15 dakikada bir tekrar eden iş *(Emirhan)*
- **F1.4** Hata olursa exponential backoff ile tekrar deneme *(Emirhan)*
- **F1.5** İş zinciri: A bitince B başlasın (`beginWith().then()`) *(Emirhan)*
- **F1.6** JobScheduler ile kısıtlı iş (`JobInfo.Builder`) *(Umut)*
- **F1.7** AlarmManager ile tam zamanında iş (`setExactAndAllowWhileIdle`, `setAlarmClock`) *(Umut)*

### F3 — Müzik çalar
- **F3.1** Media3 `MediaSessionService` ile foreground service (`foregroundServiceType="mediaPlayback"`)
- **F3.2** Bildirimden oynat / durdur
- **F3.3** Uygulama arka plana atılınca çalmaya devam etme
- **F3.4** İzinler: `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`

### F4 — Pil karşılaştırması
- **F4.1** Her iş çalışınca `task_logs` tablosuna yöntem + zaman yazılır
- **F4.2** Ekranda yöntem başına çalışma sayısı ve ortalama gecikme
- **F4.3** Battery Historian sonuçlarının rapora eklenmesi
- **F4.4** Power profile ile tahmini tüketim (mAh): akım × süre, ekranda tablo sütunu ve grafik; iş başına mAh ve günlük tahmin (15 dk'da bir = günde 96 kez)

### F5 — Doze test aracı
- **F5.1** Cihazı Doze'a sokma: `adb shell dumpsys deviceidle force-idle`
- **F5.2** App Standby testi: `adb shell am set-inactive com.iku.backgroundlab true`
- **F5.3** Beklenen çalışma zamanı ile gerçekleşen zamanı karşılaştırma

### F6 — Log ekranı
- **F6.1** Tüm kayıtları en yeniden eskiye listeleme
- **F6.2** Yönteme göre filtreleme
- **F6.3** Kayıtları temizleme

## 3. Proje gereksinimi → özellik eşleşmesi

| Proje dokümanındaki gereksinim | Karşılayan özellik |
|---|---|
| Implement WorkManager for guaranteed execution | F1.1–F1.5 |
| Create foreground services with notifications | F3 |
| Build JobScheduler tasks with constraints | F1.6 |
| Implement Doze mode and App Standby handling | F1.7, F5 |
| Create battery-efficient sync mechanisms | F4 (F2 kaldırıldı) |

## 4. Ekranlar

1. **Ana ekran** — diğer ekranlara geçiş
2. **Scheduler** — yöntem seç, iş planla, durumunu gör
3. **Müzik çalar** — oynat / durdur
4. **Ağır hesaplama** — aynı hesabı ana thread, coroutine ve WorkManager ile karşılaştır
5. **Pil karşılaştırma** — yöntemlere göre tablo
6. **Doze test** — testi başlat, sonuçları gör
7. **Loglar** — tüm kayıtlar

## 5. Kapsam dışı

- Gerçek sunucu / backend
- Veri senkronu (Aşama 3'te kaldırıldı)
- Kullanıcı girişi
- Konum takibi (ayrı arka plan konum izni gerektiriyor)
