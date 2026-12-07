# Test sonuçları

Bu klasöre `scripts` klasöründeki dosyalar çıktı yazar:

| Dosya | Hangi script yazar | İçinde ne var |
|---|---|---|
| `doze_TARİH.txt` | `scripts/doze_test.bat` | Doze komutlarının çıktısı ve görevlerin çalışma zamanları |
| `standby_TARİH.txt` | `scripts/standby_test.bat` | App Standby komutlarının çıktısı ve görevlerin çalışma zamanları |
| `batterystats_TARİH.txt` | `scripts/battery_report.bat` | Uygulamanın pil istatistikleri |
| `wakelock_TARİH.txt` | `scripts/battery_report.bat` | Wake lock, alarm uyandırması ve job satırları |
| `tests_TARİH/` | `scripts/run_tests.bat` | Unit ve instrumented test raporları (HTML) ve sonuçları (XML) |
| `db_TARİH/` | `scripts/export_logs.bat` | Uygulamanın veritabanı (`task_logs`: Pil ve Doze ekranlarının verisi) |
| `strictmode_TARİH.txt` | `scripts/export_logs.bat` | StrictMode uyarıları |
| `bugreport_TARİH.zip` | `scripts/battery_report.bat` | Battery Historian'a yüklenecek rapor (büyük dosya, git'e eklenmiyor) |
