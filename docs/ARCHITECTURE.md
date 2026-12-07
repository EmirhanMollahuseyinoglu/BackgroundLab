# Mimari Plan

## 1. Genel yapı

Uygulamada **MVVM + Repository** yapısı kullanılıyor:

- **Ekran (Compose):** Sadece veriyi gösterir ve butona basılınca ViewModel'e haber verir.
- **ViewModel:** Ekranın durumunu tutar, işleri planlar (WorkManager'a iş ekler, alarm kurar).
- **Repository:** Veritabanına tek giriş noktası (ekranlar ve worker'lar Room'a bunun üzerinden yazar).
- **Room:** Yerel veritabanı. Tüm arka plan işleri sonucu buraya yazar.

Arka plan bileşenleri (Worker, JobService, AlarmReceiver, MusicService) ekrandan bağımsız çalışır. Uygulama kapalı olsa bile çalışıp sonucu Repository üzerinden Room'a yazarlar. Ekranlar Room'daki değişikliği `Flow` ile anında görür.

## 2. Diyagram

```mermaid
flowchart TB
    subgraph UI["UI katmanı - Jetpack Compose"]
        Home["Ana ekran"]
        Sched["Scheduler"]
        Player["Müzik çalar"]
        Heavy["Ağır hesaplama"]
        Battery["Pil karşılaştırma"]
        Doze["Doze test"]
        Logs["Loglar"]
    end

    VM["ViewModel'ler"]
    Repo["Repository<br/>TaskRepository"]

    subgraph DATA["Veri katmanı"]
        DB[("Room<br/>task_logs")]
    end

    subgraph BG["Arka plan bileşenleri"]
        WM["WorkManager<br/>TestWorker, HeavyWorker"]
        JS["JobScheduler<br/>TestJobService"]
        AM["AlarmManager<br/>AlarmReceiver"]
        FS["Foreground Service<br/>MusicService + Media3"]
    end

    UI --> VM
    VM --> Repo
    Repo --> DB
    VM -->|iş planlar| WM
    VM -->|iş planlar| JS
    VM -->|alarm kurar| AM
    VM -->|başlat / durdur| FS
    WM -->|log yazar| Repo
    JS -->|log yazar| Repo
    AM -->|log yazar| Repo
    FS -->|log yazar| Repo
    DB -.->|Flow| VM
```

## 3. Katmanlar ve paketler

| Katman | Paket | Görevi | Sorumlu |
|---|---|---|---|
| UI | `ui/screens`, `ui/theme` | Compose ekranları | Emirhan + Umut |
| ViewModel | `ui/viewmodel` (Aşama 2) | Ekran durumu, iş planlama | Emirhan + Umut |
| Repository | `data/repository` | Veriye tek giriş noktası | Emirhan |
| Veri | `data/local` | Room tablosu (`task_logs`) | Emirhan |
| WorkManager | `work` | Worker sınıfları | Emirhan |
| JobScheduler | `job` | JobService sınıfları | Umut |
| AlarmManager | `alarm` | BroadcastReceiver, alarm kurma | Umut |
| Foreground Service | `service` | Müzik çalar servisi | Umut |

## 4. Hangi iş için hangi API?

| İş | API | Neden bu? |
|---|---|---|
| Ertelenebilir ama mutlaka yapılması gereken iş | WorkManager | Uygulama kapansa, telefon yeniden başlasa bile çalışır; kısıtları (internet, şarj) destekler |
| Kısıtlı iş, düşük seviye kontrol (karşılaştırma için) | JobScheduler | WorkManager'ın arkada kullandığı sistem API'si; farkı görmek için ayrıca deniyoruz |
| Tam saatinde olması gereken iş | AlarmManager (`setExactAndAllowWhileIdle`) | Doze'da bile tetiklenir, ama pil maliyeti yüksek |
| Uzun süren, kullanıcının fark ettiği iş (müzik) | Foreground Service | Bildirim gösterdiği için sistem kapatmaz |

## 5. Örnek veri akışı: tek seferlik iş

1. Kullanıcı Scheduler ekranında **Tek seferlik** görevi seçip (isterse "İnternet bağlı olsun" kısıtıyla) **Planla**'ya basar.
2. `SchedulerViewModel`, `WorkHelper` üzerinden WorkManager'a `TestWorker` ekler.
3. Kısıt sağlanınca `TestWorker` çalışır; `TaskRepository` ile `task_logs` tablosuna yöntem, süre ve o anki cihaz durumunu yazar.
4. Room güncellenince `Flow` tetiklenir; Scheduler, Loglar ve Pil karşılaştırma ekranları kendiliğinden yenilenir.

> Veri senkronu özelliği (`SyncWorker`, `MockApi`, `sync_items` tablosu) Aşama 3'te kaldırıldı; veritabanı sürümü 6'ya çıkarıldı.

## 6. Paket yapısı (Aşama 1 sonu)

```
com.iku.backgroundlab
├── MainActivity.kt
├── data
│   ├── local
│   │   ├── AppDatabase.kt
│   │   ├── TaskLog.kt
│   │   └── TaskLogDao.kt
│   └── repository
│       └── TaskRepository.kt
├── work
│   └── TestWorker.kt
├── job          (Umut)
├── alarm        (Umut)
├── service      (Umut)
└── ui
    ├── screens
    │   └── HomeScreen.kt
    └── theme    (Android Studio oluşturdu)
```

## 7. Kütüphaneler

| Kütüphane | Sürüm | Ne için |
|---|---|---|
| WorkManager (`work-runtime-ktx`) | 2.12.0 | Garantili arka plan işleri |
| Room | 2.8.5 | Yerel veritabanı |
| KSP | 2.3.12 | Room'un kod üretmesi için |
| Media3 (`exoplayer`, `session`) | 1.11.1 | Müzik çalar |
| Navigation Compose | 2.10.2 | Ekranlar arası geçiş |
| Lifecycle ViewModel Compose | 2.11.0 | ViewModel |
