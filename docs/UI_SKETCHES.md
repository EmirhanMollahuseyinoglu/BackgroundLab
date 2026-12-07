# BackgroundLab — UI eskizleri

Hazırlayan: Umut · Aşama 1

[Altı ekranı birlikte aç](wireframes/index.html). Her görsel düzenlenebilir SVG formatındadır; tarayıcıda açılabilir ve Figma’ya aktarılabilir.

| Ekran | Özellik | Story kapsamı |
|---|---|---|
| [W1 — Scheduler](wireframes/f1.svg) | F1.1–F1.7 | US-F1-01–03 |
| [W2 — Sync](wireframes/f2.svg) | F2.1–F2.5 | US-F2-01–03 |
| [W3 — Müzik](wireframes/f3.svg) | F3.1–F3.4 | US-F3-01–03 |
| [W4 — Karşılaştırma](wireframes/f4.svg) | F4.1–F4.3 | US-F4-01–03 |
| [W5 — Doze](wireframes/f5.svg) | F5.1–F5.3 | US-F5-01–03 |
| [W6 — Loglar](wireframes/f6.svg) | F6.1–F6.3 | US-F6-01–03 |

## Gezinme ve kapsam

FEATURES.md ana ekran dahil yedi ekran sayar. Görev kartındaki altı eskiz şartını karşılamak için altı işlev ekranı çizildi; ana ekran bir gezinme merkezi olarak tanımlandı: **Ana ekran → Scheduler / Sync / Müzik / Karşılaştırma / Doze / Loglar**. Tüm alt ekranlarda geri dönüş vardır. Scheduler, Doze ve karşılaştırma Loglar’a bağlanır. Ana ekran için ayrı detay eskizi bu teslimata dahil değildir.

## Durumlar ve etkileşimler

- Scheduler: yöntem seçimi alanları değiştirir; bekleme nedeni, deneme sayısı ve tam alarm erişimi açıklaması bulunur.
- Sync: çevrimdışı bekleme, işlem sırasında butonun kapanması, hata/yeniden deneme ve boş liste durumları vardır. Çakışmada kazanan veri ve zaman gösterilir.
- Müzik: oynat/duraklat, tamamen durdur, medya bildirimi ve dosya hatası vardır. Bildirim izni ile servis gereklilikleri ayrı değerlendirilir.
- Karşılaştırma: deney seçimi, örnek sayısı ve gecikme gösterilir. Gerçek pil ölçümü harici raporla belgelenir; çalışma sayısından pil tüketimi türetilmez.
- Doze: test işleri planlanır; cihaz modu bilgisayardan yönetilir. Ekrandaki kısa komut, `adb shell dumpsys deviceidle force-idle` biçiminde uygulanır. Geri dönüş: `adb shell dumpsys deviceidle unforce`. Standby: `adb shell am set-inactive com.iku.backgroundlab true`; geri dönüşte `false`. Doğrulanmayan cihaz modu açıkça etiketlenir.
- Loglar: yeni kayıtlar üsttedir; yöntem filtresi, boş sonuç ve tüm kayıtları temizlemeden önce onay bulunur. Onay kutusu eskizde aynı alan içinde gösterilen ayrı bir modal durumudur.

## Uygulama notları

Bu dosyalar tasarım teslimatıdır. Ekranlardaki sayılar ve kayıtlar örnektir. Geri, filtre ve durum etiketleri erişilebilir metinlerle sunulmalı; etkileşim alanları en az 48 dp olmalı; büyük yazıda içerik kaydırılabilmeli. Story kabul ölçütleri USER_STORIES.md içindedir.
