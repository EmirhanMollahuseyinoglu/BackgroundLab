# BackgroundLab

Mobile Programming dersi — **Project 15: Background Processing**

Android'in arka plan çalışma kısıtlarını (Doze, App Standby) deneyen ve aynı işi farklı yöntemlerle yapıp pil etkisini karşılaştıran uygulama.

| | |
|---|---|
| **Ders** | Mobil Programlama — İstanbul Kültür Üniversitesi |
| **Proje** | Project 15: Background Processing |
| **Öğrenci** | Emirhan Mollahüseyinoğlu — 2100005226 |
| **Ekip** | Emirhan Mollahüseyinoğlu, Umut |

## Kullanılan teknolojiler

- Kotlin + Jetpack Compose
- WorkManager (OneTime / Periodic, Constraints, retry)
- JobScheduler
- AlarmManager (setExactAndAllowWhileIdle, setAlarmClock)
- Foreground Service + Media3
- Room

## Gereksinimler

- Android Studio (güncel sürüm), JDK 21 (Android Studio ile birlikte gelir)
- `compileSdk 37`, `targetSdk 36`, `minSdk 26`
- Fiziksel telefon gerekmez, emülatör yeterli

## Klasör yapısı

```
app/src/main/java/com/iku/backgroundlab/
├── work/          WorkManager worker'ları (TestWorker, RetryWorker, HeavyWorker ...)
├── job/           JobScheduler (TestJobService)
├── alarm/         AlarmManager (AlarmHelper, AlarmReceiver)
├── service/       Foreground service müzik çalar (MusicService)
├── notification/  Bildirim kanalları (NotificationHelper)
├── data/          Room veritabanı ve repository
├── ui/            Compose ekranları, ViewModel'ler, tema
└── util/          Yardımcı sınıflar (PowerProfile, Stats ...)
app/src/test/          Unit testler
app/src/androidTest/   Instrumented testler (emülatörde çalışır)
docs/                  Dokümanlar, ekran görüntüleri, test çıktıları
scripts/               adb test script'leri (.bat)
```

## Çalıştırma

1. Repoyu klonla: `git clone https://github.com/EmirhanMolla61/BackgroundLab`
2. Android Studio ile aç, Gradle sync bitmesini bekle.
3. API 34 veya üstü bir emülatör seç ve ▶ Run.

## Branch düzeni

- `main` → sadece çalışan, teslim edilecek kod
- `dev` → ortak geliştirme dalı
- `feature/...` → her özellik için ayrı dal (örn. `feature/workmanager`, `feature/music-service`), bitince `dev`'e Pull Request

## Dokümanlar

- [Özellik listesi](docs/FEATURES.md)
- [Mimari plan](docs/ARCHITECTURE.md)

## Aşama 3 — Test ve iyileştirme

- [Test dokümanı](docs/TESTING.md) — otomatik testler, senaryo tablosu, Doze / App Standby testleri, bug fix turu
- [Performans metrikleri](docs/PERFORMANCE.md) — Battery Historian, Profiler, StrictMode, wake lock, power profile ile tahmini mAh
- [Ekran görüntüleri](docs/screenshots/README.md) ve ham ölçüm çıktıları (`docs/test-results/`) — 22 Kasım 2026, Medium Phone emülatörü, API 37.1
- `scripts/` — Doze, App Standby ve pil ölçümü için adb komutlarını çalıştıran dosyalar; `run_tests.bat` (tüm testler + rapor), `export_logs.bat` (veritabanı + StrictMode çıktısı)

Testleri çalıştırma:

```
gradlew.bat testDebugUnitTest
gradlew.bat connectedDebugAndroidTest
```

## Umut — Tasarım ve planlama teslimatı

- [User story’ler — 18 adet](docs/USER_STORIES.md)
- [UI eskizleri ve akış açıklamaları](docs/UI_SKETCHES.md)
- [Altı ekranlık görsel pano](docs/wireframes/index.html)
