# Test Dokümanı

**Proje:** BackgroundLab — Project 15: Background Processing
**Aşama:** 3 — Testing & Refinement
**Ekip:** Emirhan, Umut

| Test ortamı | |
|---|---|
| Emülatör / API seviyesi | Medium Phone (AVD), API 37.1 (Android 17) · 4 çekirdek, 4 GB RAM |
| Bilgisayar | Intel Core i7-13620H |
| Test tarihi | 22 Kasım 2026 |
| Testi yapan | Emirhan |

> Sonuç: ✅ geçti · ❌ kaldı · ⚠️ kısmen · ⏳ henüz işlenmedi
> Saatler emülatörün saatidir (UTC). Türkiye saati = UTC + 3 (ör. 20:22 → 23:22).
> Kanıtlar: test raporları ve script çıktıları `docs/test-results/`, ekran görüntüleri `docs/screenshots/` klasöründe.

## 1. Otomatik testler

| Test sınıfı | Tür | Test sayısı | Neyi test ediyor | Sonuç |
|---|---|---|---|---|
| `PrimeCalculatorTest` | Unit | 4 | Asal sayı hesabı ve ilerleme bildirimi | ✅ 4/4 |
| `StatsTest` | Unit | 6 | Pil ekranındaki sayılar (çalışma, süre, wake-up, mAh, iş başına mAh) ve Doze gecikme ortalaması | ✅ 5/5 · yeni test ⏳ |
| `PowerProfileTest` | Unit | 5 | Power profile formülü: mAh = akım × süre, pil yüzdesi, günlük tahmin | ⏳ |
| `TaskLogDaoTest` | Instrumented | 5 | Room: log ekleme, sıralama, aynı anahtarın ikinci kez eklenmemesi, silme | ✅ 5/5 |
| `WorkerTest` | Instrumented | 5 | WorkManager: kısıt ve gecikme (TestDriver), `Result.retry`, `Result.failure` | ✅ 5/5 |

**Sonuç (22.11.2026):** 19 testin 19'u geçti, hata yok. Unit testler bilgisayarda 0,06 sn, instrumented testler
emülatörde (Medium_Phone AVD, Android 17) 0,25 sn sürdü (Gradle derlemesiyle birlikte 14 sn ve 29 sn).
Raporlar: `docs/test-results/tests_20261122_231006/` · Ekran görüntüsü: [run_tests.png](screenshots/run_tests.png)

<details>
<summary>Çalışan test metotları (19)</summary>

| Sınıf | Test metodu |
|---|---|
| `PrimeCalculatorTest` | `isPrime_asalSayilar_trueDoner`, `isPrime_asalOlmayanlar_falseDoner`, `countPrimes_1den100e_25AsalVar`, `countPrimesWithProgress_sonucVeIlerlemeDogru` |
| `StatsTest` | `calculateMethodStats_yontemBasinaSayarVeToplar`, `calculateMethodStats_enCokCalisanEnUstte`, `calculateMethodStats_mAhVeIsBasinaMAh` (yeni), `calculateMethodStats_kayitYoksa_bosListe`, `delayStats_ortalamaGecikmeyiHesaplar`, `delayStats_hedefZamaniOlmayanKayitSayilmaz` |
| `PowerProfileTest` (yeni) | `estimatedMah_isYontemi_150mA_1saat_150mAh`, `estimatedMah_muzik_60mA_1saat_60mAh`, `estimatedMah_dokumandakiOrnek_204ms_0_0085mAh`, `percentOfBattery_30mAh_3000mAhPilin_yuzde1i`, `dailyMah_isBasinaTuketim_carpi96` |
| `TaskLogDaoTest` | `insert_kayitEklenirVeOkunur`, `insert_dozeTestiAlanlariSaklanir`, `getAll_enYeniKayitEnUstte`, `deleteAll_tumKayitlarSilinir`, `insertOnce_ayniAnahtarIkinciKezEklenmez` |
| `WorkerTest` | `gecikmeliIs_sureDolmadanCalismaz`, `kisitliIs_kisitSaglanincaCalisir`, `retryWorker_ilkDenemede_retryDoner`, `retryWorker_ucuncuDenemede_basariliOlur`, `idempotentWorker_anahtarYoksa_failureDoner` |

</details>

**En kolay yol:** emülatör açıkken `scripts\run_tests.bat` dosyasını çalıştır. İki komutu da çalıştırır,
raporları `docs/test-results/tests_TARİH/` klasörüne kopyalar ve test bitince uygulamayı emülatörden silmez.

**Elle çalıştırma** (proje klasöründe, Android Studio'nun Terminal sekmesinde):

```
gradlew.bat testDebugUnitTest
gradlew.bat connectedDebugAndroidTest
```

- İlk komut bilgisayarda çalışır, emülatör gerekmez. Rapor: `app/build/reports/tests/testDebugUnitTest/index.html`
- İkinci komut için emülatör açık olmalı. Rapor: `app/build/reports/androidTests/connected/` klasörü
- Android Studio'dan da çalıştırılabilir: test dosyasına sağ tık → **Run**.

Notlar:
- Unit testler `app/src/test`, instrumented testler `app/src/androidTest` klasöründe.
- DAO testleri bellekte geçici bir veritabanı kullanır, uygulamanın verisine dokunmaz.
- `WorkerTest` gerçek worker'ları çalıştırdığı için Loglar ekranına birkaç kayıt ekler.

## 2. Elle test senaryoları

| No | Senaryo | Beklenen | Gerçekleşen | Sonuç |
|---|---|---|---|---|
| **F1 — Görev Zamanlayıcı** | | | | |
| 1 | WorkManager → Tek seferlik, kısıt yok → Planla | Görev listesinde "Bitti", son kayıtlarda "Tek seferlik iş çalıştı" | Kısıtsız iş birkaç saniye içinde çalıştı; Loglar'da 6 kez "Tek seferlik iş çalıştı" (ör. 20:31:19) | ✅ |
| 2 | Tek seferlik + "İnternet bağlı olsun", uçak modu açık → Planla | İş "Bekliyor" kalır; uçak modu kapanınca kendiliğinden çalışır |  | ⏳ |
| 3 | Periyodik (15 dk) → Planla, iki kez bas | Listede tek bir periyodik iş olur |  | ⏳ |
| 4 | Retry → Planla | 2 başarısız deneme, 3. denemede başarılı; denemeler arası yaklaşık 10 sn ve 20 sn | 3 deneme: 20:31:27,8 başarısız → 20:31:37,9 başarısız (+10,0 sn) → 20:31:57,9 başarılı (+20,0 sn). Senaryo turundaki ilk denemede de 2.→3. arası 20 sn ([loglar.png](screenshots/loglar.png)) | ✅ |
| 5 | Zincir A → B → Planla | Önce A biter, sonra B; B'nin kaydında "önceki adım: A" | A 21:01:10,1'de bitti, B 2 sn sonra 21:01:12,2'de; B'nin kaydında "önceki adım: A" ([loglar.png](screenshots/loglar.png) ile aynı) | ✅ |
| 6 | İdempotent (2 kez ekle) → Planla | Tek "rapor kaydedildi" kaydı; diğeri "zaten yapılmış, atlandı" |  | ⏳ |
| 7 | JobScheduler → Kısıtlı job + "Şarjda olsun" → Planla | Emülatör şarjdaysa çalışır; değilse "Bekliyor" | Şarjdayken job çalıştı ("Job çalıştı (id=999001)", [loglar.png](screenshots/loglar.png)). Şarj yokken "Bekliyor" kaldığı henüz işlenmedi | ⏳ |
| 8 | AlarmManager → Tam alarm, izin kapalı → Planla | "Tam alarm izni yok! Önce izni aç." mesajı; alarm kurulmaz |  | ⏳ |
| 9 | Tam alarm, izin açık → Planla | 1 dk sonra bildirim ve "Tam alarm çaldı" kaydı | 5 denemenin 5'inde alarm ~1 dk sonra çaldı, bildirim çıktı ve kayıt düştü (batterystats: 5 wakeup alarm, 5 bildirim) | ✅ |
| 10 | Alarm saati → Planla | Durum çubuğunda saat ikonu; 1 dk sonra bildirim ve kayıt |  | ⏳ |
| 11 | Bekleyen işler varken "Tümünü iptal et" | Bekleyen işler iptal olur, alarm ve job listeden kalkar |  | ⏳ |
| **F3 — Müzik Çalar** | | | | |
| 12 | Oynat → HOME tuşu | Müzik devam eder; bildirimde oynat/durdur var | Müzik uygulama arka planda ve ekran kapalıyken çalmaya devam etti: foreground service 3 dk 48 sn, bunun 3 dk 26 sn'si ekran kapalı (batterystats) | ✅ |
| 13 | Bildirimden durdur, sonra ekrana dön | Ekrandaki durum "Çalmıyor" olur |  | ⏳ |
| 14 | "Tamamen durdur" | Müzik durur, bildirim kalkar; Loglar'da "Müzik çalındı (süre)" kaydı | Müzik durdu, süre Loglar'a yazıldı ("Müzik çalındı (231.9 sn)", "(24.0 sn)"). Bildirimin kalktığı henüz işlenmedi | ⏳ |
| **Ağır Hesaplama** | | | | |
| 15 | Ana thread'de çalıştır | Hesap bitene kadar çark durur (ekran donar) | Hesap ana thread'de 1,2–1,3 sn sürdü (3 ölçüm), bu sürede ekran çizilemedi. 5 sn'nin altında kaldığı için ANR penceresi çıkmadı | ✅ |
| 16 | Coroutine → Başlat, sonra geri çık | Ekran donmaz; ekrandan çıkınca hesap iptal olur | Coroutine ekran donmadan 1,4–1,5 sn'de bitti (3 ölçüm). Ekrandan çıkınca iptal olduğu henüz işlenmedi | ⏳ |
| 17 | WorkManager → Başlat, uygulamadan çık | Bildirimde ilerleme; bitince "Ağır hesaplama bitti" bildirimi | İş tamamlandı, sonuç Loglar'a yazıldı (1,9–2,1 sn). Bildirimdeki ilerleme henüz işlenmedi | ⏳ |
| **F4 — Pil Karşılaştırma** | | | | |
| 18 | Birkaç iş çalıştırdıktan sonra ekranı aç | Tabloda yöntem başına çalışma, süre, wake-up ve tahmini mAh; toplam tahmini tüketim kartı; beş çubuk grafik (iş başına tüketim dahil); günlük tahmin kartı |  | ⏳ |
| 19 | Loglar temizken ekranı aç | "Henüz kayıt yok" kartı |  | ⏳ |
| **F5 — Doze Testi** | | | | |
| 20 | Normal → Testi başlat, 1 dk bekle | Üç yöntem de "Çalıştı"; gecikmeler küçük | Üçü de hedef zamanda çalıştı: WorkManager 34 ms, JobScheduler 98 ms, AlarmManager 20 ms ([doze_normal.png](screenshots/doze_normal.png)) | ✅ |
| 21 | Doze testi (Bölüm 3) | Bölüm 3'teki tabloya yazılır | Bölüm 3'e yazıldı: AlarmManager ve WorkManager Doze'dayken zamanında çalıştı, JobScheduler Doze bitince (96,9 sn gecikme) | ✅ |
| 22 | Standby testi (Bölüm 3) | Bölüm 3'teki tabloya yazılır | Bölüm 3'e yazıldı: uygulama RARE kovasındayken üçü de zamanında çalıştı (8–38 ms) | ✅ |
| **F6 — Loglar** | | | | |
| 23 | İşler çalıştıktan sonra Loglar'ı aç | Kayıtlar en yeniden eskiye; yöntem etiketleri renkli | Kayıtlar en yeniden eskiye sıralı, yöntem etiketleri renkli ([loglar.png](screenshots/loglar.png)) | ✅ |
| 24 | "Temizle" | Liste boşalır, "Henüz kayıt yok" yazısı | Liste temizlendi: Doze testinden önceki 12 kayıt dışa aktarılan veritabanında yok, veritabanı 20:22'deki ilk Doze testiyle başlıyor | ✅ |
| 25 | Farklı yöntemlerden kayıt varken bir filtre çipine bas (örn. "WorkManager") | Sadece o yöntemin kayıtları kalır, sayaç "2 / 5 kayıt" gibi olur; "Tümü" ile hepsi geri gelir | Filtre çipleri görünüyor: Tümü, WorkManager, AlarmManager, Ana thread… ([loglar.png](screenshots/loglar.png)). Çipe basınca filtrelendiği henüz işlenmedi | ⏳ |
| **Hata yönetimi ve izinler** | | | | |
| 26 | İlk açılışta bildirim iznini reddet | "Bildirim izni verilmedi..." mesajı; uygulama çalışmaya devam eder |  | ⏳ |
| 27 | Bildirim izni yokken tam alarm kur | Bildirim çıkmaz ama Loglar'da "Tam alarm çaldı" kaydı olur |  | ⏳ |
| 28 | İş beklerken uygulamayı son uygulamalardan kapat, tekrar aç | Bekleyen WorkManager işleri listede durur ve çalışır |  | ⏳ |

## 3. Doze ve App Standby testleri

Uygulama cihazı kendisi Doze'a sokamaz; komutlar bilgisayardan `adb` ile çalıştırılır. Komutlar Android'in resmi test adımlarıdır ([Optimize for Doze and App Standby](https://developer.android.com/training/monitoring-device-state/doze-standby)).

**Test nasıl çalışıyor?** Doze Testi ekranındaki "Testi başlat" butonu aynı hedef zamana (1 dk sonrası) üç görev planlar: WorkManager işi, JobScheduler job'ı ve AlarmManager alarmı. Her görev çalışınca hedef zamanı, gerçek zamanı ve o anki cihaz durumunu kaydeder. Gecikme = gerçekleşen − hedef.

### Adımlar

1. **Normal:** Doze Testi → "Normal" → Testi başlat → 1 dk bekle. (Karşılaştırma için temel ölçüm.)
2. **Doze:** "Doze" → Testi başlat → hemen `scripts\doze_test.bat` dosyasını çalıştır. Script bitince uygulamayı açıp "Son test" kartına bak.
3. **Standby:** "Standby" → Testi başlat → hemen `scripts\standby_test.bat` dosyasını çalıştır.

Net sonuç için önce Görev Zamanlayıcı → AlarmManager'dan tam alarm iznini aç (izin yoksa test alarmı yaklaşık kurulur).

Scriptlerin çalıştırdığı komutlar:

| | Doze | App Standby |
|---|---|---|
| Başlat | `adb shell dumpsys battery unplug`<br>`adb shell dumpsys deviceidle force-idle` | `adb shell dumpsys battery unplug`<br>`adb shell am set-inactive com.iku.backgroundlab true` |
| Kontrol | `adb shell dumpsys deviceidle get deep` | `adb shell am get-inactive com.iku.backgroundlab` |
| Geri al | `adb shell dumpsys deviceidle unforce`<br>`adb shell dumpsys battery reset` | `adb shell am set-inactive com.iku.backgroundlab false`<br>`adb shell dumpsys battery reset` |

Script çıktıları `docs/test-results/` klasörüne kaydedilir.

### Beklenen davranış (Android dokümanına göre)

- Doze'da job'lar ve WorkManager işleri ertelenir; Doze bitince çalışır.
- `setAndAllowWhileIdle()` / `setExactAndAllowWhileIdle()` ile kurulan alarmlar Doze'da da çalar.
- App Standby'da uygulama kullanılmıyor sayılır; arka plan işleri sistem tarafından geciktirilebilir.

### Sonuçlar

Kaynak: dışa aktarılan veritabanı (`docs/test-results/db_20261123_000030/`, `task_logs` tablosu), script çıktıları ve ekran görüntüleri.
Gecikme = gerçekleşen zaman − hedef zaman.

| Test | Yöntem | Hedef | Gerçekleşen | Gecikme | O an cihaz | Sonuç dosyası |
|---|---|---|---|---|---|---|
| Normal | WorkManager | 20:22:11 | 20:22:11 | 34 ms | Ekran açık | — |
| Normal | JobScheduler | 20:22:11 | 20:22:11 | 98 ms | Ekran açık | — |
| Normal | AlarmManager | 20:22:11 | 20:22:11 | 20 ms | Ekran açık | — |
| Doze | WorkManager | 20:24:36 | 20:24:36 | 18 ms | Doze | `doze_20261122_232340.txt` |
| Doze | JobScheduler | 20:24:36 | **20:26:13** | **96,9 sn** | Ekran açık | `doze_20261122_232340.txt` |
| Doze | AlarmManager | 20:24:36 | 20:24:36 | 15 ms | Doze | `doze_20261122_232340.txt` |
| Standby | WorkManager | 20:28:26 | 20:28:26 | 20 ms | Ekran açık | `standby_20261122_232731.txt` |
| Standby | JobScheduler | 20:28:26 | 20:28:26 | 38 ms | Ekran açık | `standby_20261122_232731.txt` |
| Standby | AlarmManager | 20:28:26 | 20:28:26 | 8 ms | Ekran açık | `standby_20261122_232731.txt` |

adb komutlarının işe yaradığının kontrolü (script çıktılarından):

- Doze: `dumpsys deviceidle force-idle` → *"Now forced in to deep idle mode"*, `deviceidle get deep` → **IDLE**
- Standby: `am get-inactive` → **Idle=true**, `am get-standby-bucket` → **40 (RARE kovası)**; test sonunda Idle=false'a geri alındı

| Normal | Doze | Standby | Karşılaştırma |
|---|---|---|---|
| ![Normal](screenshots/doze_normal.png) | ![Doze](screenshots/doze_doze.png) | ![Standby](screenshots/doze_standby.png) | ![Karşılaştırma](screenshots/doze_karsilastirma.png) |

**Yorum:**

- **AlarmManager** (`setExactAndAllowWhileIdle`) üç testte de hedef zamanda çaldı (8–20 ms). Doze testinde çaldığı an cihaz
  hâlâ Doze'daydı ("O an cihaz: Doze"). Beklenen davranışla aynı: *AllowWhileIdle* alarmlar Doze'da da çalar.
- **JobScheduler** Doze'da ertelendi. Hedef 20:24:36'ydı; script 150 sn bekleyip Doze'u kapattıktan hemen sonra, 20:26:13'te
  çalıştı (96,9 sn gecikme). Beklenen davranış: Doze'da job'lar Doze bitene ya da bakım penceresine kadar bekler.
- **WorkManager** Doze'da ertelenmedi (18 ms, cihaz Doze'dayken çalıştı). Bu, beklenen davranıştan farklı. En olası neden:
  test sırasında uygulamanın süreci açıktı. WorkManager gecikmeli işi JobScheduler'a vermenin yanında süreç içinde de
  zamanlıyor. Aynı anda çalan Doze testi alarmı süreci uyandırdığı için WorkManager'ın süreç içi zamanlayıcısı da o anda
  çalışabildi; iki kayıt arasında sadece 3 ms var. Emülatörde işlemci gerçekten uyumadığı için bu etki gerçek cihaza göre
  daha belirgin olabilir. WorkManager'ın Doze davranışını tek başına görmek için test, alarm olmadan ya da uygulama süreci
  `adb shell am kill com.iku.backgroundlab` ile kapatılarak tekrarlanabilir.
- **App Standby**'da uygulama RARE kovasına alındı ama üç yöntem de zamanında çalıştı (8–38 ms). App Standby işleri tamamen
  durdurmuyor, sıklıklarını ve sürelerini sınırlıyor: Android'in güç yönetimi tablosuna göre RARE kovasında job'lar
  24 saatte toplam 10 dakika çalışabilir, alarmlar saatte 1 ile sınırlı ve ağ erişimi kapalı
  ([Power management resource limits](https://developer.android.com/topic/performance/power/power-details)).
  Testte tek, çok kısa bir job (1 ms) ve tek alarm olduğu ve ağ gerekmediği için bu sınırlara takılmadı.
- **Sonuç:** zaman kritik iş için `setExactAndAllowWhileIdle` / `setAlarmClock`, ertelenebilir iş için JobScheduler /
  WorkManager doğru seçim. JobScheduler Doze'a tam uyuyor, WorkManager ise süreç açıkken işi daha erken çalıştırabiliyor.

## 4. Bug fix turu

### Kod incelemesinde bulunup düzeltilenler

| No | Sorun | Çözüm | Dosya |
|---|---|---|---|
| B1 | Bildirim izni reddedilince hiçbir mesaj çıkmıyordu | İzin reddedilince açıklama mesajı (Toast) | `MainActivity.kt` |
| B2 | Müzik çalar (foreground service) log yazmıyordu, pil karşılaştırmasında görünmüyordu | Çalma süresi `task_logs` tablosuna yazılıyor | `MusicService.kt` |
| B3 | Ana menüde Pil ve Doze kartlarında "Yakında" etiketi vardı | Ekranlar yapıldı, etiket kaldırıldı | `HomeScreen.kt` |
| B4 | FEATURES.md'deki "yönteme göre filtreleme" (F6.2) Loglar ekranında yoktu | Yöntem filtre çipleri eklendi (`FilterChip`) | `LogsScreen.kt` |
| B5 | Uygulama ikonu Android Studio'nun varsayılan ikonuydu, bildirimlerde Android'in sistem ikonları kullanılıyordu | Kendi vektör ikonlarımız çizildi (saat + ay, çalar saat, işlemci, çarpı) | `res/drawable`, `NotificationHelper.kt`, `HeavyWorker.kt` |

### Emülatör turu

Bölüm 2'deki 28 senaryo baştan sona denenir. Kalan (❌) her senaryo için buraya bir satır eklenir.

| No | Senaryo no | Sorun | Çözüm | Durum |
|---|---|---|---|---|
| E1 | 1–28 | Ana menüde hangi karta basılsa uygulama kapanıp telefonun ana ekranına dönüyordu. Logcat: `IllegalStateException: Room cannot verify the data integrity`. Tablo yapısı değişmiş ama veritabanı sürümü (5) artırılmamıştı; emülatördeki eski veritabanıyla uyuşmuyordu. | Senkron tablosu da kaldırıldığı için sürüm 6'ya çıkarıldı. `fallbackToDestructiveMigration` eski veritabanını silip yeniden kuruyor. | ✅ |
| | | | | |
