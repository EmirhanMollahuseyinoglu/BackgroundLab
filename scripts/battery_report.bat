@echo off
rem ============================================================
rem  Pil olcumu (F4): batterystats + Battery Historian icin bugreport
rem  Kullanim: bu dosyayi calistir, ekrandaki adimlari izle.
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

rem Dosya adi icin tarih-saat: 20261116_142530 gibi
for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd_HHmmss"') do set STAMP=%%i
set STATS=docs\test-results\batterystats_%STAMP%.txt
set WAKE=docs\test-results\wakelock_%STAMP%.txt
set REPORT=docs\test-results\bugreport_%STAMP%.zip

echo [1/4] Pil istatistikleri sifirlaniyor, sarj kablosu cekilmis gibi yapiliyor...
"%ADB%" shell dumpsys batterystats --reset
"%ADB%" shell dumpsys battery unplug

echo.
echo [2/4] SIMDI emulatorde olcmek istedigin senaryoyu calistir.
echo       Ornek: Gorev Zamanlayici'dan isler planla, muzik cal.
echo       Her yontemi ayri olcmek icin bu dosyayi yontem basina bir kez calistir.
echo       Bitince bu pencereye donup bir tusa bas.
pause

echo [3/4] Uygulamanin pil istatistikleri kaydediliyor...
"%ADB%" shell dumpsys batterystats %PKG% > "%STATS%" 2>&1
rem Wake lock, alarm uyandirmasi ve job satirlarini ayri bir dosyaya suz
findstr /i /c:"Wake lock" /c:"Wakeup alarm" /c:"Job " /c:"Foreground" "%STATS%" > "%WAKE%"

echo [4/4] Bugreport aliniyor (Battery Historian icin). Birkac dakika surebilir...
"%ADB%" bugreport "%REPORT%"

"%ADB%" shell dumpsys battery reset

echo.
echo Bitti.
echo   Pil istatistikleri : %STATS%
echo   Wake lock ozeti    : %WAKE%
echo   Bugreport          : %REPORT%
echo Bugreport dosyasini Battery Historian'a yukle (adimlar: docs\PERFORMANCE.md).
pause
