# Performans Metrikleri

**Proje:** BackgroundLab — Project 15: Background Processing
**Aşama:** 3 — Testing & Refinement

| Ölçüm ortamı | |
|---|---|
| Emülatör / API seviyesi | Medium Phone (AVD), API 37.1 (Android 17) · 4 çekirdek, 4 GB RAM |
| Bilgisayar | Intel Core i7-13620H |
| Ölçüm tarihi | 22 Kasım 2026 · saatler emülatör saatidir (UTC; Türkiye saati = UTC + 3) |

> Emülatör gerçek pil kullanmıyor; ölçüm boyunca boşalma 0 mAh. Bu yüzden sayılar yöntemleri **birbirine göre**
> karşılaştırmak içindir, gerçek cihazdaki tüketimi göstermez. Ham çıktılar `docs/test-results/` klasöründe.

## 1. Uygulama içi sayılar (Pil Karşılaştırma ekranı)

Kaynak: `task_logs` tablosu (`docs/test-results/db_20261123_000030/`). Her iş çalışınca yöntemini, süresini ve o anki cihaz durumunu kaydediyor.

- **Çalışma:** yöntemin kaç kez çalıştığı
- **Süre:** işin kendi kodunun toplam çalışma süresi (sistemin işi başlatma süresi dahil değil)
- **Wake-up:** cihaz uykudayken (ekran kapalı veya Doze) çalışma sayısı

**Senaryo:** `scripts\battery_report.bat` ölçümü, 20:31–20:47 (16 dk), cihaz pil modunda (adb ile şarjdan çekilmiş):

- WorkManager: 5 tek seferlik iş + 1 Retry işi (3 deneme)
- JobScheduler: kısıtsız "Kısıtlı job" 5 kez
- AlarmManager: tam alarm 5 kez, her seferinde ekran kapalıyken
- ForegroundService: müzik çalar ~3 dk 52 sn, çoğu ekran kapalıyken

| Yöntem | Çalışma | Toplam süre | Wake-up |
|---|---|---|---|
| WorkManager | 8 | 1 ms | 0 |
| JobScheduler | 5 | 4 ms | 0 |
| AlarmManager | 5 | 24 ms | **5** |
| ForegroundService | 1 | 3 dk 51,9 sn | 0 * |

\* Müzik kaydı müzik durunca yazılıyor ve o an ekran açıktı, bu yüzden wake-up 0 görünüyor. Oysa müziğin 3 dk 26 sn'si
ekran kapalıyken çaldı (batterystats, Bölüm 2). Bu, uygulamadaki wake-up sayımının bir sınırı.

Ekranın ölçümler bittikten sonraki hali (veritabanındaki 41 kaydın tamamı: Doze testleri, pil ölçümü, Profiler ve StrictMode turu):

| Yöntem | Çalışma | Toplam süre | Wake-up |
|---|---|---|---|
| WorkManager | 16 | 8,2 sn | 1 |
| JobScheduler | 9 | 7 ms | 0 |
| AlarmManager | 8 | 46 ms | 6 |
| Ana thread | 3 | 3,8 sn | 0 |
| Coroutine | 3 | 4,3 sn | 0 |
| ForegroundService | 2 | 4 dk 15,9 sn | 0 |

WorkManager'ın süresi bu tabloda yüksek, çünkü ağır hesaplama işleri (2 × ~2 sn) ve zincir adımları (2 × 2 sn) da WorkManager ile çalışıyor.

## 2. Battery Historian ve batterystats

### Ölçüm adımları

1. `scripts\battery_report.bat` çalıştırıldı. Script pil istatistiklerini sıfırladı ve cihazı şarjdan çekilmiş gibi gösterdi.
2. Emülatörde sırayla WorkManager, JobScheduler, AlarmManager ve müzik senaryoları çalıştırıldı (Bölüm 1'deki senaryo, tek ölçümde).
3. Script şunları kaydetti: `batterystats_20261122_233105.txt`, `wakelock_20261122_233105.txt`, `bugreport_20261122_233105.zip`
4. Battery Historian'ın resmi Docker imajı (`gcr.io/android-battery-historian/stable:3.1`) artık indirilemiyor (*"Unauthenticated
   request … or it may not exist"* hatası). Google'ın sayfasında da aracın artık geliştirilmediği yazıyor. Onun yerine resmi aracın
   Docker Hub'daki kopyası kullanıldı:

   ```
   docker run -p 9999:9999 itachi1706/battery-historian
   ```

5. `http://localhost:9999` → bugreport dosyası yüklendi → **App Selection:** `com.iku.backgroundlab` (UID 10230).

Historian zaman eksenini 12 saatlik gösteriyor: grafikteki 08:31–08:47 = 20:31–20:47.

![Battery Historian](screenshots/historian.png)

Zaman çizelgesinde yöntemler sırayla görülüyor: 20:31–20:36 **JobScheduler** satırında kısa çizgiler (WorkManager işleri ve
JobScheduler job'ları; WorkManager arka planda JobScheduler kullanıyor), 20:37–20:43 **Screen** satırında ekranın kapalı kalıp her
alarmdan sonra kısa süre açılması, 20:43–20:46 **Audio** ve **Foreground process** satırlarında müzik.

### Sonuçlar (batterystats, uygulama UID 10230)

| Yöntem | Zaman aralığı | Çalışma | Wakeup alarm | Wake lock | Not |
|---|---|---|---|---|---|
| WorkManager | 20:31–20:32 | 7 job: `TestWorker` 5, `RetryWorker` 2 · toplam 204 ms | 0 | `*job*` (çok kısa) | Veritabanında Retry'ın 3 denemesi var, batterystats 2 job sayıyor; WorkManager bir işi uygulama süreci içinde de çalıştırabiliyor (bkz. TESTING.md §3) |
| JobScheduler | 20:33–20:36 | 5 job: `TestJobService` · toplam 21 ms | 0 | `*job*` (çok kısa) | 5 job'ın 5'i başarıyla bitti |
| AlarmManager | 20:37–20:43 | 5 alarm | **5** | `*alarm*` 52 ms (8 kez) + bildirim 1,3 sn (5 kez) | Her alarm ekran kapalıyken cihazı uyandırdı |
| ForegroundService (müzik) | 20:43–20:47 | 1 servis, 3 dk 48 sn | 0 | `AudioMix` + `ExoPlayer:WakeLockManager`, ~3 dk 40 sn | Uygulamanın bütün wake lock süresinin neredeyse tamamı |

Uygulamanın 16 dakikalık toplamı:

| Ölçü | Değer |
|---|---|
| Ölçüm süresi | 15 dk 58 sn pil modunda (ekran kapalı 8 dk 30 sn) |
| CPU süresi | 6,4 sn kullanıcı + 21,2 sn sistem |
| Wakeup alarm | 5 (hepsi `AlarmReceiver`) |
| Job | 12 (WorkManager 7, JobScheduler 5), hepsi `successful_finish` |
| Foreground service | 3 dk 48 sn |
| Toplam partial wake lock | 3 dk 41,7 sn |
| Tahmini enerji (batterystats modeli) | 0,0204 mAh: ekran 0,0139 + ses 0,0064 |
| Historian "Device estimated power use" | %0,00 (emülatörde gerçek boşalma yok) |

## 3. Profiler

Android Studio → **View > Tool Windows > Profiler** → `com.iku.backgroundlab` → **View Live Telemetry**.
Ağır Hesaplama ekranındaki üç yol aynı büyüklükle (10 milyon) arka arkaya çalıştırıldı (20:58–20:59, StrictMode turunda bir coroutine daha).
Süreler veritabanındaki kayıtlardan alındı.

| Yol | Ölçüm | Süreler (sn) | Ortalama (sn) | Ekran dondu mu? |
|---|---|---|---|---|
| Ana thread | 3 | 1,28 · 1,24 · 1,26 | **1,26** | **Evet**: hesap ana (UI) thread'de, bu sürede ekran çizilemiyor |
| Coroutine | 3 | 1,51 · 1,46 · 1,37 | **1,45** | Hayır: `Dispatchers.Default` |
| WorkManager | 2 | 2,04 · 2,13 | **2,08** | Hayır: arka plan worker'ı + bildirim |

![Profiler](screenshots/profiler_heavy.png)

**CPU:** Grafikte hesaplamalar sırasında belirgin tepeler var. Uygulamanın CPU kullanımı en fazla ~%15–18'e çıkıyor, diğer
süreçlerle birlikte toplam en fazla ~%32. Hesap kodda tek thread'de yapılıyor; emülatörde 4 çekirdek olduğu için bir thread en
fazla %25 kullanabilir, yani diğer çekirdekler boş kalıyor. Görüntüde hangi tepenin hangi yola ait olduğu ayırt edilemediği
için CPU yol bazında yazılmadı. **Bellek** grafiğinde ölçek görünmediği için MB değeri yazılmadı; grafik hesaplar sırasında
büyük ölçüde düz, arada iki çöp toplama (GC, 🗑 simgesi) anı ve ardından küçük bir düşüş görülüyor.

**Yorum:** Üç yol da aynı işi yapıyor, fark kullanıcı deneyiminde. Ana thread en hızlısı (1,26 sn) ama bu sürede ekran donuyor;
hesap 5 sn'yi geçseydi Android "yanıt vermiyor" (ANR) penceresi gösterirdi. Coroutine ekranı dondurmuyor; muhtemelen 100 ilerleme
güncellemesi yüzünden biraz daha uzun sürüyor. WorkManager en yavaşı (2,08 sn): muhtemelen ilerleme bildirimi, foreground'a geçiş
ve WorkManager'ın kendi işleri ek süre getiriyor. Buna karşılık uygulamadan çıkılsa da devam eden tek yol bu.

## 4. StrictMode

StrictMode debug sürümde `BackgroundLabApp` içinde açılıyor (`detectAll()` + `penaltyLog()`). Ana thread'de dosya/ağ işlemi yapılırsa
veya kapatılmayan bir kaynak kalırsa Logcat'e "StrictMode" etiketiyle uyarı yazar.

`scripts\export_logs.bat` 21:00–21:02 arasında Logcat'i izledi. Bu sırada uygulamada şu akışlar çalıştı (veritabanı kayıtlarından):

| Ekran / akış | Uyarı (policy violation) | Açıklama |
|---|---|---|
| Görev Zamanlayıcı: tek seferlik iş, kısıtlı job, zincir A → B | Yok | Veritabanı işleri worker / coroutine içinde, ana thread'de değil |
| Müzik Çalar: 24 sn çalma ve durdurma | Yok | Log yazma `Dispatchers.IO`'da |
| Ağır Hesaplama: coroutine (10 milyon) | Yok | Hesap `Dispatchers.Default`'ta |

Çıktı: `docs/test-results/strictmode_20261123_000030.txt` (boş dosya, hiç uyarı satırı yok).

Toplam uyarı sayısı: **0**

Not: StrictMode ana thread'deki *disk ve ağ* işlemlerini yakalar. Ana thread'deki ağır hesaplama yalnızca işlemci kullandığı için
StrictMode uyarısı üretmez; onun etkisi Profiler'da (Bölüm 3) görülüyor. Logcat uygulama açıldıktan sonra temizlendiği için
uygulamanın açılışı bu ölçümün dışında kaldı.

## 5. Wake lock kullanımı

Uygulama kodunda elle wake lock alınmıyor (`PowerManager.WakeLock` kullanılmıyor). Ölçümde görülen wake lock'lar
(`wakelock_20261122_233105.txt`):

| Wake lock | Kim alıyor | Süre / sayı |
|---|---|---|
| `*alarm*` | Sistem: `AlarmReceiver` çalışırken | 52 ms, 8 kez |
| `*job*/…SystemJobService` (`TestWorker`, `RetryWorker`) | Sistem: WorkManager işleri çalışırken | çok kısa |
| `*job*/…TestJobService` | Sistem: JobScheduler job'ı çalışırken | çok kısa |
| `NotificationManagerService:post` | Sistem: alarm bildirimi gösterilirken | 1,3 sn, 5 kez |
| `AudioMix` | Ses sistemi: müzik çalarken | ~3 dk 40 sn |
| `ExoPlayer:WakeLockManager` | Media3 ExoPlayer: müzik çalarken | ~3 dk 40 sn |

batterystats aynı anda tutulan wake lock'ların süresini aralarında paylaştırıyor: `AudioMix` ve `ExoPlayer:WakeLockManager` ikisi de
"1 dk 50 sn" görünüyor, ama ikisi de aynı 3 dk 40 sn boyunca açıktı (`actual=220350` ms).

**Bulgu:** Kodda `setWakeMode()` çağırmadık, buna rağmen ölçümde `ExoPlayer:WakeLockManager` görülüyor. Yani Media3 ExoPlayer (1.11.1)
müzik çalarken kendi wake lock'unu aldı. Ekran kapalıyken müziğin kesilmeden çalmasını sağlayan şey bu.

| Ölçü | Değer |
|---|---|
| Wake lock toplam süre | 3 dk 41,7 sn (neredeyse tamamı müzik) |
| Wakeup alarm sayısı | 5 |
| Çalışan job sayısı | 12 (WorkManager 7, JobScheduler 5) |
| Foreground service süresi | 3 dk 48 sn |

## 6. Pil tüketimi hesabı (power profile)

Android Studio'daki **Power Profiler** gerçek ölçüm yapıyor ama sadece Pixel 6 ve sonraki gerçek telefonlarda çalışıyor
([Power Profiler](https://developer.android.com/studio/profile/power-profiler)). Biz emülatör kullandığımız için Android'in
kendi kullandığı hesap yöntemini kullandık: **power profile**.

### Formül

```
Tüketim (mAh) = Akım (mA) × Süre (saat)          Süre (saat) = Süre (sn) ÷ 3600
```

### Akım değerleri

Android'in [power profile dokümanındaki](https://source.android.com/docs/core/power/values) tipik telefon değerleri.
(Emülatörün kendi dosyasında sadece 0,1 mA'lık yer tutucu değerler var, o yüzden onları kullanmadık.)

| Parça | Değer | Ne zaman sayılıyor |
|---|---|---|
| CPU uyanık (`cpu.awake`) | 50 mA | Telefon uyanık tutulurken (wake lock) |
| CPU aktif (`cpu.active`) | 100 mA | İşin kodu çalışırken |
| Ses (`audio`) | 10 mA | Müzik çalarken |

### Hesap

16 dakikalık pil ölçümü (Bölüm 2). Süreler batterystats'tan alındı.

| Yöntem | Süre | Hesap | Tüketim |
|---|---|---|---|
| WorkManager | 7 iş, 0,204 sn | 150 mA × 0,204 sn ÷ 3600 | 0,0085 mAh |
| JobScheduler | 5 iş, 0,021 sn | 150 mA × 0,021 sn ÷ 3600 | 0,0009 mAh |
| AlarmManager | alarm kodu 0,052 sn + bildirim 1,282 sn | (150 × 0,052 + 50 × 1,282) ÷ 3600 | 0,0200 mAh |
| ForegroundService (müzik) | uyanık 220,35 sn + ses 232,0 sn | (50 × 220,35 + 10 × 232,0) ÷ 3600 | 3,70 mAh |
| **Toplam** | | | **3,73 mAh** |

3000 mAh'lik bir pilde: 3,73 ÷ 3000 × 100 = **%0,12**

**Sonuç:** Tüketimin %99'u müzik servisi, çünkü telefonu dakikalarca uyanık tutuyor. Diğer yöntemler milisaniyeler sürdüğü
için çok az harcıyor.

### İş başına ve günlük tahmin

Toplam mAh, çok çalışan yöntemi büyük gösterir. Yöntemleri adil karşılaştırmak için **bir işin** tüketimine bakıyoruz,
sonra iş 15 dakikada bir çalışırsa (24 × 4 = **günde 96 kez**) 1 günde ne harcayacağını hesaplıyoruz:

```
İş başına (mAh) = Toplam (mAh) ÷ Çalışma sayısı
Günlük (mAh)    = İş başına (mAh) × 96
```

| Yöntem | İş başına | 1 gün (× 96) |
|---|---|---|
| WorkManager | 0,0085 ÷ 7 = 0,0012 mAh | 0,12 mAh |
| JobScheduler | 0,0009 ÷ 5 = 0,00018 mAh | 0,017 mAh |
| AlarmManager | 0,0200 ÷ 5 = 0,0040 mAh | 0,38 mAh |
| Müzik 1 saat çalarsa | 60 mA × 1 saat | 60 mAh |

**Sonuç:** Aynı sıklıkta alarm, WorkManager'dan yaklaşık **3 kat** fazla harcıyor. Üstelik telefonu uyandırmanın ek maliyeti
buna dahil değil. 1 saat müzik ise bu üç yöntemin bir günlük toplamının 100 katından fazla.

### Uygulamada

Pil Karşılaştırma ekranı aynı formülleri kayıtlara uyguluyor: her yöntem için **mAh** sütunu, toplam tüketim, tüketim ve
**iş başına tüketim** grafikleri, **günlük tahmin** kartı. Kod: `util/PowerProfile.kt`, test: `PowerProfileTest`.

## 7. Değerlendirme

- **Power profile hesabına göre** 16 dakikalık ölçümde uygulamanın tahmini tüketimi 3,73 mAh; bunun %99'u müzik servisi (Bölüm 6).
- **Cihazı en çok uyandıran yöntem AlarmManager.** 5 alarmın 5'i ekran kapalıyken cihazı uyandırdı. WorkManager ve JobScheduler cihazı
  hiç uyandırmadı: 12 job toplam ~225 ms çalıştı ve sistem onları cihaz zaten uyanıkken çalıştırdı.
- **En uzun çalışan ve en çok kaynak tutan ForegroundService.** Müzik servisi 3 dk 48 sn çalıştı, bu sürenin tamamında wake lock tuttu.
  Uygulamanın tahmini enerjisinde ekrandan sonraki en büyük pay ses (0,0064 / 0,0204 mAh).
- **Ertelenebilir işler için en pil dostu seçenekler WorkManager ve JobScheduler.** Kısa sürüyorlar, cihazı uyandırmıyorlar ve
  JobScheduler Doze'da ertelendi (TESTING.md §3).
- **Ağır hesaplamada üç yol aynı işlemci yükünü getiriyor** (en fazla 1 çekirdek). Fark kullanıcı deneyiminde: ana thread ekranı donduruyor,
  coroutine ekrandan çıkınca iptal oluyor, WorkManager biraz daha yavaş ama uygulama kapansa da bitiyor.

| İş türü | Pil dostu seçim | Neden |
|---|---|---|
| Ertelenebilir ama mutlaka yapılması gereken iş (rapor, yedekleme) | WorkManager + kısıtlar | Garanti çalışır, sistem uygun anda topluca çalıştırır |
| Sistem koşuluna bağlı iş (şarjda, internette) | JobScheduler | Kısıt sağlanana kadar bekler, cihazı uyandırmaz |
| Zamanı kritik iş (hatırlatıcı, alarm) | AlarmManager (`setExactAndAllowWhileIdle` / `setAlarmClock`) | Doze'da bile zamanında çalar; her alarm cihazı uyandırdığı için az kullanılmalı |
| Kullanıcının fark ettiği uzun iş (müzik) | Foreground service | Kesintisiz çalışır ama süresi boyunca wake lock tutar |
