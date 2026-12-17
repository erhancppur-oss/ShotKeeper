# ShotKeeper – Mimari, İzinler ve Veritabanı

Çevrimdışı (offline-first) ekran görüntüsü düzenleyici ve temizleyici.
**Seçilen yığın: Kotlin + Jetpack Compose** (Flutter değil). Sebep: MediaStore,
`createTrashRequest`, WorkManager içerik tetikleyicileri ve bildirim aksiyonları
tamamen Android'e özgü; Flutter'da bunların hepsi platform kanalıyla yine Kotlin'de
yazılacaktı.

> "ShotKeeper" ve `com.maximasoft.shotkeeper` geçici isimdir; Play'e çıkmadan önce
> `applicationId` kesinleşmeli (sonradan değiştirilemez).

---

## 1. Proje mimarisi ve klasör yapısı

Tek modül, katmanlı paketler, elle bağımlılık (Hilt yok → daha az derleme ve R8 riski).

```
app/src/main/java/com/maximasoft/shotkeeper/
├── App.kt                  # Application: DB, repo, kanal ve işleri kurar (servis bulucu)
├── Prefs.kt                # SharedPreferences (bildirim, çöp kutusu, son görülen tarih)
├── data/
│   ├── ShotEntity.kt       # Room tablosu + FTS4 tablosu + enum'lar
│   ├── ShotDao.kt          # Tüm sorgular (FTS arama, temizlik kuyruğu, çöp kutusu)
│   ├── AppDatabase.kt
│   ├── ScreenshotSource.kt # MediaStore'dan ekran görüntülerini okur
│   └── ShotRepository.kt   # Senkron, OCR, zamanlayıcı, silme sonrası temizlik
├── ocr/
│   ├── OcrEngine.kt        # ML Kit Text Recognition (cihaz içi)
│   ├── Categorizer.kt      # Çok dilli anahtar kelime + regex puanlama (saf Kotlin, test edilir)
│   └── TextNorm.kt         # Türkçe-güvenli normalleştirme (İ/ı/ş/ğ…) ve FTS sorgusu
├── work/
│   ├── Work.kt             # İş planlama (tek yer)
│   ├── NewShotWorker.kt    # Yeni ekran görüntüsü → OCR → "1/7/30 gün" bildirimi
│   ├── IndexWorker.kt      # Eski birikmiş görüntülerin OCR'ı (parti parti)
│   ├── ExpiryWorker.kt     # 12 saatte bir: süresi dolanlar için bildirim
│   ├── TimerActionReceiver.kt # Bildirim butonları
│   └── Notifier.kt
└── ui/
    ├── MainActivity.kt     # AppCompatActivity (uygulama içi dil için) + kök Compose
    ├── MainViewModel.kt
    ├── Perms.kt            # Tam / kısmi (Android 14) erişim tespiti
    ├── PermissionScreen.kt, LibraryScreen.kt, CleanupScreen.kt (Tinder kaydırma),
    ├── BinScreen.kt, SettingsScreen.kt, ShotViewer.kt, Thumb.kt, Labels.kt, Theme.kt
```

### Kütüphaneler (kesin liste)

| Amaç | Paket |
|---|---|
| UI | `androidx.compose:compose-bom:2025.11.00` (ui, foundation, material3, icons-extended), `activity-compose 1.11.0` |
| Uygulama içi dil | `androidx.appcompat:appcompat:1.7.1` (`AppCompatDelegate.setApplicationLocales`) |
| Yaşam döngüsü | `lifecycle-runtime-compose / viewmodel-compose 2.9.4` |
| Veritabanı + FTS | `androidx.room:room-runtime / room-ktx / room-compiler (KSP) 2.8.4` |
| Arka plan | `androidx.work:work-runtime-ktx 2.10.5` |
| OCR (Latin: TR, EN, DE, FR, ES, IT, PT, ID) | `com.google.mlkit:text-recognition:16.0.1` (**model APK içinde**, internet gerekmez) |
| OCR (ZH / JA / KO / HI) | `com.google.android.gms:play-services-mlkit-text-recognition-{chinese,japanese,korean,devanagari}` (modeli Play Hizmetleri bir kez indirir, APK küçük kalır) |
| Coroutine köprüsü | `org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2` |
| Görsel | Kütüphane yok: `ContentResolver.loadThumbnail` + `LruCache` (ağ kodu yok) |
| Reklam | `play-services-ads 24.7.0` + `user-messaging-platform 3.2.0` (UMP onay formu) |

Bilerek **yok**: Firebase, Coil/Glide, Hilt. `INTERNET` izni yalnızca AdMob içindir: OCR, metinler
ve görüntüler hiçbir ağ isteğine girmez. Reklam yerleşimi: Kitaplık / Silinecekler / Ayarlar altında tek banner
(kaydırma destesinde **yok**, yanlışlıkla tıklama olmasın), toplu silme onayından sonra en fazla 3 dakikada bir geçiş reklamı.

---

## 2. Android izinleri ve Play Store politikaları

### Manifest

```xml
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />                 <!-- 13+ -->
<uses-permission android:name="android.permission.READ_MEDIA_VISUAL_USER_SELECTED" />   <!-- 14+ kısmi erişim -->
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" android:maxSdkVersion="32" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />                <!-- 13+ -->
<uses-permission android:name="android.permission.MANAGE_MEDIA" />                      <!-- 12+, isteğe bağlı özel erişim -->
<!-- INTERNET + AD_ID: AdMob SDK birleştirir, yalnızca reklam için -->
```

`minSdk 30` (Android 11): toplu `createTrashRequest/createDeleteRequest` 30'da geldi.
Android 8–10 için tek tek `RecoverableSecurityException` akışı gerekirdi; 2026'da bu
cihazların payı küçük, kodu iki katına çıkarmaya değmez.

### Play reddi yememek için kontrol listesi

1. **Fotoğraf ve Video İzinleri politikası (en büyük risk).** `READ_MEDIA_IMAGES` yalnızca
   "geniş fotoğraf erişimi uygulamanın temel işlevi" ise kabul edilir. Play Console →
   *Uygulama içeriği → Fotoğraf ve video izinleri* beyan formunu doldur:
   "Uygulama, kullanıcının tüm ekran görüntülerini otomatik okuyup sınıflandıran ve
   temizleyen bir galeri yöneticisidir; Fotoğraf Seçici bu işlevi (otomatik algılama,
   toplu temizlik) sağlayamaz." Kısa bir ekran videosu hazır olsun. Mağaza açıklamasının
   ilk cümlesi de bu temel işlevi söylemeli.
2. **`MANAGE_EXTERNAL_STORAGE` kullanma.** Tüm dosyalara erişim bu uygulama için reddedilir.
3. **Android 14 kısmi erişim.** `READ_MEDIA_VISUAL_USER_SELECTED` beyan edildi ve kısmi
   modda uygulama çalışmaya devam ediyor (kütüphanede "Tümüne izin ver" bandı). Beyan
   edilmezse sistem uyumluluk moduna geçer ve kullanıcı her açılışta seçim ekranı görür.
4. **Silme = kullanıcı onayı.** Scoped Storage'da ekran görüntüleri SystemUI'ye aittir;
   arka planda sessiz silme **mümkün değil**. Akış:
   süre dolar → bildirim → kullanıcı "Silinecekler" sekmesinde **tek** sistem diyaloğuyla
   toplu onay verir. Varsayılan `createTrashRequest` (30 gün geri alınabilir).
   Kullanıcı Ayarlar'dan **Medya yönetimi** (`MANAGE_MEDIA`) özel erişimini açarsa sistem
   onay diyaloğu atlanır (yine de uygulama ön plandayken). Mağaza metninde
   "otomatik siler" yerine "süresi dolanları tek dokunuşla siler" yaz.
5. **Arka plan.** Ön plan servisi yok (Android 14'te FGS türü + Play FGS beyanı gerekirdi).
   Yeni ekran görüntüsü, WorkManager **içerik URI tetikleyicisi**
   (`addContentUriTrigger(MediaStore.Images…, true)`) ile algılanır: JobScheduler'ın
   `TriggerContentUri`'si, yani sistem tarafında bir ContentObserver; uygulama kapalıyken de
   çalışır, pil kısıtlamalarına uyar. Tam zamanlı alarm (`SCHEDULE_EXACT_ALARM`) ve
   `RECEIVE_BOOT_COMPLETED` yok; süre kontrolü 12 saatlik periyodik iş.
6. **Bildirimler (13+).** `POST_NOTIFICATIONS` reddedilirse uygulama çalışır, sadece sorma
   bildirimi gelmez. Bildirimde en fazla 3 buton olabilir: **1 / 7 / 30 gün**; dokunulmazsa
   görüntü **kalıcı** kalır (veri kaybı riski olmayan varsayılan).
7. **Android 15 – 16 KB sayfa boyutu.** targetSdk 35+ uygulamalar için Play zorunlu kılıyor;
   ML Kit'in yerel kütüphanesi 16 KB hizalı olmalı (`zipalign -c -P 16` ile kontrol edildi,
   bkz. README).
8. **Android 15/16 (targetSdk 36).** Kenardan kenara zorunlu (`enableEdgeToEdge` + Scaffold
   insets), tahmine dayalı geri hareketi uyumlu (özel geri yakalama yok).
9. **Yedekleme kapalı.** `allowBackup="false"`: OCR metninde IBAN/adres var, Google Drive
   yedeğine gitmemeli.
10. **Veri Güvenliği formu:** uygulamanın kendisi veri toplamaz; AdMob nedeniyle cihaz kimliği, yaklaşık konum, uygulama etkileşimleri ve teşhis verisi "toplanıyor + paylaşılıyor (reklam)" işaretlenir. Fotoğraflar beyan edilmez çünkü cihazdan çıkmaz. Yine de hassas izin
    kullandığı için **gizlilik politikası URL'si zorunlu** (diğer uygulamalardaki gibi GitHub Pages).

---

## 3. Veritabanı şeması (Room, sürüm 1)

```sql
CREATE TABLE shots (
  media_id      INTEGER PRIMARY KEY NOT NULL,  -- MediaStore _ID (= FTS rowid)
  uri           TEXT    NOT NULL,              -- content://media/external/images/media/<id>
  display_name  TEXT    NOT NULL,
  date_taken    INTEGER NOT NULL,              -- ms
  size_bytes    INTEGER NOT NULL,
  ocr_text      TEXT,                          -- ham OCR (kopyalama için)
  search_text   TEXT    NOT NULL,              -- normalleştirilmiş: "İBAN Ödeme" → "iban odeme"
  category      TEXT    NOT NULL,              -- FINANCE | CODES | NOTES | SHOPPING | OTHER | UNSORTED
  status        TEXT    NOT NULL,              -- NEW | KEEP | TIMED | DELETE
  expire_at     INTEGER,                       -- ms; yalnız TIMED için
  ocr_state     INTEGER NOT NULL,              -- 0 bekliyor, 1 tamam, 2 okunamadı
  ocr_attempts  INTEGER NOT NULL,
  updated_at    INTEGER NOT NULL
);
CREATE INDEX index_shots_expire_at            ON shots(expire_at);
CREATE INDEX index_shots_status_date_taken    ON shots(status, date_taken);
CREATE INDEX index_shots_category_date_taken  ON shots(category, date_taken);
CREATE INDEX index_shots_ocr_state            ON shots(ocr_state);

-- Dış içerikli FTS4: metin iki kez saklanmaz, Room tetikleyicileri senkron tutar
CREATE VIRTUAL TABLE shots_fts USING FTS4(search_text, tokenize=unicode61, content=`shots`);
```

Tasarım kararları:

- **`media_id` birincil anahtar** = FTS `rowid` → JOIN ucuz, MediaStore ile birebir.
- **`search_text` ayrı sütun:** SQLite'ın `unicode61`'i Türkçe `ı/İ` çiftini bilmez.
  Hem metin hem sorgu Kotlin'de aynı `TextNorm.normalize` ile katlanır
  (`İ,I,ı → i`, NFD + aksan silme: `ş→s, ğ→g, ü→u, é→e, ß→ss`).
  Sorgu `kargo takip` → `kargo* takip*` (ön ek eşleşmesi: "kargonuz", "takibi").
  10 bin satırda FTS4 araması birkaç ms sürer (<1 sn hedefi rahat).
- **Durum makinesi:** `NEW` (henüz karar yok, temizlik kuyruğunda) → `KEEP` / `TIMED(expire_at)` /
  `DELETE` (silme sepetinde). "Silinecekler" = `DELETE` ∪ (`TIMED` ve `expire_at <= now`).
  Satır, yalnızca sistem silmeyi onayladıktan sonra veritabanından kalkar.
- Galeride silinen görüntüler her senkronda (`syncAll`) veritabanından budanır.

---

## 4. Akışlar

```
Ekran görüntüsü alındı
  └─ MediaStore değişti → JobScheduler içerik tetikleyicisi → NewShotWorker
       ├─ date_added > son görülen olan ekran görüntülerini ekle
       ├─ ML Kit OCR → TextNorm → Categorizer → kaydet
       ├─ Bildirim: "Kaydedildi · Finans"  [1 gün] [7 gün] [30 gün]  (dokunma = kalıcı)
       └─ kendini yeniden kuyruğa ekler (APPEND_OR_REPLACE)

Bildirim butonu → TimerActionReceiver → status=TIMED, expire_at=now+N gün

ExpiryWorker (12 saatte bir) → yeni süresi dolan varsa bildirim → "Silinecekler" sekmesi
  → [N görüntüyü sil] → createTrashRequest (tek sistem diyaloğu) → RESULT_OK → satırlar silinir

İlk kurulum → IndexWorker: tüm eski ekran görüntülerini parti parti OCR'lar
  (pil düşük değilken; Play Hizmetleri modeli hazır değilse retry)
```

## 5. Dil desteği

Uygulama **telefonun diliyle açılır** (Android kaynak seçimi). Ayarlar'da "Telefon dili"
ya da 14 dilden biri seçilebilir; Android 13+'da sistem *Uygulama dilleri* ekranında da
görünür (`generateLocaleConfig`). Diller: en, tr, de, es, fr, it, pt, ru, ar (RTL), hi,
id, ja, ko, zh-CN. Kategorileme anahtar kelimeleri dilden bağımsız birlikte aranır
(TR/EN/DE/ES/FR/IT/PT/ID). Rusça ve Arapça metin için ML Kit'te model yok: arayüz
çevrili, OCR yalnızca Latin harfli kısımları okur.
