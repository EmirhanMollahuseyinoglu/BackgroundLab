@echo off
rem ============================================================
rem  Doze testi (F5)
rem  Kullanim:
rem   1) Emulatorde uygulamayi ac: Doze Testi ekraninda "Doze" sec, "Testi baslat"a bas
rem   2) Hemen ardindan (1 dakika icinde) bu dosyayi calistir
rem  Sonuc docs\test-results\doze_TARIH.txt dosyasina kaydedilir.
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
set OUT=docs\test-results\doze_%STAMP%.txt

echo Doze testi - %STAMP% > "%OUT%"
"%ADB%" logcat -c

echo [1/5] Sarj kablosu cekilmis gibi yapiliyor, ekran kapatiliyor...
echo. >> "%OUT%"
echo --- adb shell dumpsys battery unplug >> "%OUT%"
"%ADB%" shell dumpsys battery unplug >> "%OUT%" 2>&1
"%ADB%" shell input keyevent KEYCODE_HOME
"%ADB%" shell input keyevent KEYCODE_SLEEP

echo [2/5] Cihaz Doze'a sokuluyor...
echo --- adb shell dumpsys deviceidle force-idle >> "%OUT%"
"%ADB%" shell dumpsys deviceidle force-idle >> "%OUT%" 2>&1
echo --- Doze durumu (IDLE olmali) >> "%OUT%"
"%ADB%" shell dumpsys deviceidle get deep >> "%OUT%" 2>&1

echo [3/5] Doze icinde 150 saniye bekleniyor (gorevlerin hedef zamani bu arada geliyor)...
timeout /t 150 /nobreak

echo. >> "%OUT%"
echo --- DOZE ICINDE calisan gorevler >> "%OUT%"
"%ADB%" logcat -d -v time -s DozeTest >> "%OUT%" 2>&1

echo [4/5] Doze'dan cikiliyor...
echo. >> "%OUT%"
echo --- adb shell dumpsys deviceidle unforce >> "%OUT%"
"%ADB%" shell dumpsys deviceidle unforce >> "%OUT%" 2>&1
echo --- adb shell dumpsys battery reset >> "%OUT%"
"%ADB%" shell dumpsys battery reset >> "%OUT%" 2>&1
"%ADB%" shell input keyevent KEYCODE_WAKEUP

echo [5/5] Ertelenen gorevler calissin diye 30 saniye bekleniyor...
timeout /t 30 /nobreak

echo. >> "%OUT%"
echo --- TUM gorevler (Doze'dan ciktiktan sonra calisanlar dahil) >> "%OUT%"
"%ADB%" logcat -d -v time -s DozeTest >> "%OUT%" 2>&1

echo.
echo Bitti. Sonuc dosyasi: %OUT%
echo Simdi uygulamada Doze Testi ekranini acip "Son test" kartina bak.
pause
