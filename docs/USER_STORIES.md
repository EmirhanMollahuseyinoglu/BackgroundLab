# BackgroundLab — User Story’ler

Hazırlayan: Umut · Aşama 1: Tasarım ve Planlama

Kaynak: [FEATURES.md](FEATURES.md) ve [ARCHITECTURE.md](ARCHITECTURE.md). Bu belge planlanan davranışı tanımlar; özelliklerin uygulanmış olduğunu belirtmez. Her ana özellik için üç story, toplam 18 story vardır. Kullanıcı, arka plan mekanizmalarını deneyen öğrenci/geliştiricidir.

## F1 — Görev zamanlayıcı

### US-F1-01

Kullanıcı olarak aynı test işini WorkManager, JobScheduler veya AlarmManager ile planlamak istiyorum, böylece yöntemlerin aynı koşullardaki davranışlarını karşılaştırabilmek.

**Kabul ölçütleri:** Yöntem ve hedef zaman seçilir; planlama sonucu ve iş kimliği gösterilir. Tam alarm erişimi yoksa izin açıklaması gösterilir ve iş planlandı olarak işaretlenmez.

**Ekran:** [W1](wireframes/f1.svg)

### US-F1-02

Kullanıcı olarak internet, şarj ve pil koşullarını seçerek tek seferlik veya periyodik iş oluşturmak istiyorum, böylece işin uygun koşullarda çalışmasını sağlamak.

**Kabul ölçütleri:** WorkManager için tek sefer / en az 15 dakika tekrar seçilir; JobScheduler desteklediği kısıtları sunar. Alarm seçilince desteklenmeyen kısıtlar gizlenir. Koşul sağlanmıyorsa bekleme nedeni görünür.

**Ekran:** [W1](wireframes/f1.svg)

### US-F1-03

Kullanıcı olarak A işinden sonra B işini çalıştırmak ve hatalarda yeniden deneme durumunu izlemek istiyorum, böylece bağımlı işleri güvenilir şekilde takip edebilmek.

**Kabul ölçütleri:** WorkManager zincirinde A başarılı olmadan B başlamaz; hata halinde exponential backoff ve deneme sayısı görünür. Başarılı, başarısız ve bekleyen durumlar ayrılır.

**Ekran:** [W1](wireframes/f1.svg)

## F2 — Arka plan veri senkronu

### US-F2-01

Kullanıcı olarak yerel öğeleri görüntülemek ve düzenlemek istiyorum, böylece çevrimdışıyken de verilerimle çalışabilmek.

**Kabul ölçütleri:** Öğeler Room üzerinden listelenir; düzenleme yerelde saklanır ve senkron bekliyor işareti gösterilir. Boş listede açıklama görünür.

**Ekran:** [W2](wireframes/f2.svg)

### US-F2-02

Kullanıcı olarak senkronu elle başlatmak ve bağlantı geldiğinde bekleyen senkronun sürmesini görmek istiyorum, böylece verilerimi uygulama içindeki sahte sunucuyla eşitleyebilmek.

**Kabul ölçütleri:** Senkronize et bir SyncWorker planlar; çevrimdışında internet bekleniyor görünür. İş sürerken yinelenen istek engellenir; sonuç ve son senkron zamanı gösterilir.

**Ekran:** [W2](wireframes/f2.svg)

### US-F2-03

Kullanıcı olarak aynı öğedeki çakışmanın nasıl çözüldüğünü görmek istiyorum, böylece hangi verinin korunduğunu anlayabilmek.

**Kabul ölçütleri:** version ve updatedAt bilgileri gösterilir; daha yeni updatedAt kazanır. Yerel/sunucu değeri ve seçilen taraf açıklanır. Eşit zaman durumu uygulama öncesi karara bağlanır; sessizce veri seçilmez.

**Ekran:** [W2](wireframes/f2.svg)

## F3 — Müzik çalar

### US-F3-01

Kullanıcı olarak bir örnek parçayı oynatıp duraklatmak istiyorum, böylece uzun süren medya işini kontrol edebilmek.

**Kabul ölçütleri:** Parça adı, oynatma durumu ve oynat/duraklat kontrolü gösterilir. Dosya açılamazsa hata ve yeniden deneme sunulur.

**Ekran:** [W3](wireframes/f3.svg)

### US-F3-02

Kullanıcı olarak uygulamayı arka plana aldığımda müziğin devam etmesini ve bildirimden kontrol edebilmek istiyorum, böylece ekrana dönmeden oynatmayı yönetebilmek.

**Kabul ölçütleri:** MediaSessionService medya oynatmayı sürdürür; medya bildirimindeki oynat/duraklat durumu ekranla tutarlıdır. Sistemin servisi sonlandırdığı durumda ekran gerçek durumu yeniden okur.

**Ekran:** [W3](wireframes/f3.svg)

### US-F3-03

Kullanıcı olarak oynatmayı tamamen durdurmak ve gerekli izinlerin durumunu görmek istiyorum, böylece arka plan çalışmasını bilinçli yönetebilmek.

**Kabul ölçütleri:** Durdur oynatmayı ve ilgili servis oturumunu bitirir. Gerekli servis bildirim yapılandırması hazırlanır; kullanıcı izni gereken durumda gerekçe sunulur. Bildirim izni reddi otomatik olarak medya oynatma engeli sayılmaz.

**Ekran:** [W3](wireframes/f3.svg)

## F4 — Pil karşılaştırması

### US-F4-01

Kullanıcı olarak yöntem başına çalışma sayısını ve ortalama gecikmeyi görmek istiyorum, böylece zamanlama davranışlarını karşılaştırabilmek.

**Kabul ölçütleri:** Aynı deneyin kayıtları gruplanır; gerçekleşen eksi hedef zaman gecikme olarak kullanılır. Hedef zamanı olmayan kayıt ortalamaya katılmaz; örnek sayısı gösterilir.

**Ekran:** [W4](wireframes/f4.svg)

### US-F4-02

Kullanıcı olarak aynı iş yükü ve süreyle farklı yöntemlerin deneylerini karşılaştırmak istiyorum, böylece sonuçları benzer koşullarda değerlendirebilmek.

**Kabul ölçütleri:** Deney kimliği, süre ve koşullar görünür; veri yoksa boş durum sunulur. Farklı deneyler kendiliğinden tek örneklem gibi birleştirilmez.

**Ekran:** [W4](wireframes/f4.svg)

### US-F4-03

Kullanıcı olarak Battery Historian ölçümlerini deney kayıtlarıyla birlikte raporda görmek istiyorum, böylece pil etkisini ölçüm verisiyle değerlendirebilmek.

**Kabul ölçütleri:** Ekran kayıt tabanlı sayım/gecikme sunar; bunları pil tüketimi olarak etiketlemez. Harici Battery Historian raporu deney kimliği ve koşullarıyla belgelenir; ölçüm yoksa pil sonucu gösterilmez.

**Ekran:** [W4](wireframes/f4.svg)

## F5 — Doze test aracı

### US-F5-01

Kullanıcı olarak Doze ve App Standby deneyinin hazırlık adımlarını görmek istiyorum, böylece cihazı kontrollü bir test durumuna hazırlayabilmek.

**Kabul ölçütleri:** Ekran bilgisayardan uygulanacak adb adımlarını ve geri alma adımlarını açıklar. Normal uygulama yetkileriyle cihazın zorla Doze moduna alındığı iddia edilmez.

**Ekran:** [W5](wireframes/f5.svg)

### US-F5-02

Kullanıcı olarak seçtiğim yöntemler için test işleri planlamak ve beklenen/gerçek zamanı görmek istiyorum, böylece güç tasarrufu koşullarında ertelenen işleri belirleyebilmek.

**Kabul ölçütleri:** Deney başlatılırken seçili yöntem ve hedef zaman kaydedilir. Gerçekleşmeyen işler bekliyor olarak kalır; sıfır gecikmeli başarı sayılmaz.

**Ekran:** [W5](wireframes/f5.svg)

### US-F5-03

Kullanıcı olarak testi bitirdikten sonra normal moda dönüş adımlarını ve sonuçları görmek istiyorum, böylece test ortamını temizleyip gözlemlerimi kaydedebilmek.

**Kabul ölçütleri:** Doze ve Standby geri alma komutları gösterilir. Gecikme ve deney kimliği loglarla eşleşir. Cihaz modu doğrulanamıyorsa doğrulanmadı etiketi kullanılır.

**Ekran:** [W5](wireframes/f5.svg)

## F6 — Log ekranı

### US-F6-01

Kullanıcı olarak arka plan kayıtlarını en yeniden eskiye görmek istiyorum, böylece işlerin ne zaman ve hangi yöntemle çalıştığını izleyebilmek.

**Kabul ölçütleri:** Room değişiklikleri Flow ile listeye yansır; yöntem, zaman ve mesaj görünür. Kayıt yoksa açıklama sunulur.

**Ekran:** [W6](wireframes/f6.svg)

### US-F6-02

Kullanıcı olarak kayıtları yönteme göre filtrelemek istiyorum, böylece belirli bir arka plan mekanizmasını inceleyebilmek.

**Kabul ölçütleri:** Tümü, WorkManager, JobScheduler, AlarmManager ve medya seçenekleri sunulur; seçili filtre görünür. Sonuç yoksa filtreyi sıfırla eylemi sunulur.

**Ekran:** [W6](wireframes/f6.svg)

### US-F6-03

Kullanıcı olarak kayıtları silmeden önce kapsamı onaylamak istiyorum, böylece yanlışlıkla deney geçmişimi kaybetmemek.

**Kabul ölçütleri:** Temizle tüm kayıtları etkileyeceğini açıklar; iptal veriyi korur. Onay sonrası liste ve karşılaştırma görünümü güncellenir; silme hatası gösterilir.

**Ekran:** [W6](wireframes/f6.svg)

## Uygulama öncesi netleştirilecek kararlar

- Senkron çakışmasında eşit updatedAt için deterministik kural seçilmeli.
- Karşılaştırmada deney kimliği ve hedef zaman alanları mevcut log modeline eklenmeli.
- Alt özellikler F1.1–F1.7, F2.1–F2.5, F3.1–F3.4, F4.1–F4.3, F5.1–F5.3 ve F6.1–F6.3 yukarıdaki story’lerle kapsanır.
