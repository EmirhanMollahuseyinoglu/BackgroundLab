@echo off
rem ============================================================
rem  App Standby testi (F5)
rem  Kullanim:
rem   1) Emulatorde uygulamayi ac: Doze Testi ekraninda "Standby" sec, "Testi baslat"a bas
rem   2) Hemen ardindan (1 dakika icinde) bu dosyayi calistir
rem  Sonuc docs\test-results\standby_TARIH.txt dosyasina kaydedilir.
rem ============================================================
setlocal
set PKG=com.iku.backgroundlab

rem adb'yi Android Studio'nun kurdugu SDK klasorunde ara, yoksa PATH'teki adb'yi kullan
set ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe
if not exist "%ADB%" set ADB=adb

rem Proje klasorune gec (bu dosya scripts klasorunde duruyor)
cd /d "%~dp0.."
if not exist docs\test-results mkdir docs\test-results

rem Dosya adi icin tarih-saat: 20261116_142530 gibi
for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd_HHmmss"') do set STAMP=%%i
set OUT=docs\test-results\standby_%STAMP%.txt

echo App Standby testi - %STAMP% > "%OUT%"
"%ADB%" logcat -c

echo [1/5] Sarj kablosu cekilmis gibi yapiliyor, uygulama arka plana aliniyor...
echo. >> "%OUT%"
echo --- adb shell dumpsys battery unplug >> "%OUT%"
"%ADB%" shell dumpsys battery unplug >> "%OUT%" 2>&1
"%ADB%" shell input keyevent KEYCODE_HOME

echo [2/5] Uygulama App Standby'a sokuluyor...
echo --- adb shell am set-inactive %PKG% true >> "%OUT%"
"%ADB%" shell am set-inactive %PKG% true >> "%OUT%" 2>&1
echo --- adb shell am get-inactive %PKG% (Idle=true olmali) >> "%OUT%"
"%ADB%" shell am get-inactive %PKG% >> "%OUT%" 2>&1
echo --- adb shell am get-standby-bucket %PKG% >> "%OUT%"
"%ADB%" shell am get-standby-bucket %PKG% >> "%OUT%" 2>&1

echo [3/5] Standby icinde 150 saniye bekleniyor (gorevlerin hedef zamani bu arada geliyor)...
timeout /t 150 /nobreak

echo. >> "%OUT%"
echo --- STANDBY ICINDE calisan gorevler >> "%OUT%"
"%ADB%" logcat -d -v time -s DozeTest >> "%OUT%" 2>&1

echo [4/5] Standby'dan cikiliyor...
echo. >> "%OUT%"
echo --- adb shell am set-inactive %PKG% false >> "%OUT%"
"%ADB%" shell am set-inactive %PKG% false >> "%OUT%" 2>&1
echo --- adb shell am get-inactive %PKG% (Idle=false olmali) >> "%OUT%"
"%ADB%" shell am get-inactive %PKG% >> "%OUT%" 2>&1
echo --- adb shell dumpsys battery reset >> "%OUT%"
"%ADB%" shell dumpsys battery reset >> "%OUT%" 2>&1

echo [5/5] Ertelenen gorevler calissin diye 30 saniye bekleniyor...
timeout /t 30 /nobreak

echo. >> "%OUT%"
echo --- TUM gorevler (Standby'dan ciktiktan sonra calisanlar dahil) >> "%OUT%"
"%ADB%" logcat -d -v time -s DozeTest >> "%OUT%" 2>&1

echo.
echo Bitti. Sonuc dosyasi: %OUT%
echo Simdi uygulamayi acip Doze Testi ekranindaki "Son test" kartina bak.
pause
