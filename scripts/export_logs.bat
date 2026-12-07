@echo off
rem ============================================================
rem  Olcum sonuclarini disari aktar (Asama 3 raporu icin)
rem   1) StrictMode uyarilari (Logcat'teki "StrictMode" satirlari)
rem   2) Uygulamanin veritabani: task_logs tablosu.
rem      Pil Karsilastirma ve Doze Testi ekranlarindaki sayilarin kaynagi bu tablo.
rem  Kullanim: olcumler bittikten sonra, emulator ACIKKEN calistir ve ekrandaki adimlari izle.
rem  Sonuclar docs\test-results klasorune kaydedilir.
rem ============================================================
setlocal
set PKG=com.iku.backgroundlab

rem adb'yi Android Studio'nun kurdugu SDK klasorunde ara, yoksa PATH'teki adb'yi kullan
set ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe
if not exist "%ADB%" set ADB=adb

rem Proje klasorune gec (bu dosya scripts klasorunde duruyor)
cd /d "%~dp0.."
if not exist docs\test-results mkdir docs\test-results

rem Dosya adi icin tarih-saat: 20261121_142530 gibi
for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd_HHmmss"') do set STAMP=%%i
set DB=docs\test-results\db_%STAMP%
set STRICT=docs\test-results\strictmode_%STAMP%.txt
if not exist "%DB%" mkdir "%DB%"

echo [1/3] Logcat temizleniyor...
"%ADB%" logcat -c
echo.
echo       SIMDI emulatorde uygulamadaki tum ekranlari gez,
echo       her ekranda birkac butona bas (StrictMode uyarilari bu sirada olusur).
echo       Bitince bu pencereye donup bir tusa bas.
pause

echo [2/3] StrictMode uyarilari kaydediliyor...
"%ADB%" logcat -d -v time -s StrictMode > "%STRICT%" 2>&1

echo [3/3] Veritabani kopyalaniyor...
rem run-as: uygulamanin kendi klasorunu okur. Sadece debug surumde calisir.
rem Room WAL modunda calisiyor; son kayitlar -wal dosyasinda olabilir, onu da aliyoruz.
"%ADB%" exec-out run-as %PKG% cat databases/background_lab.db > "%DB%\background_lab.db"
"%ADB%" exec-out run-as %PKG% cat databases/background_lab.db-wal > "%DB%\background_lab.db-wal"

echo.
echo Bitti.
echo   StrictMode : %STRICT%
echo   Veritabani : %DB%
pause
