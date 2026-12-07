@echo off
rem ============================================================
rem  Otomatik testler (Asama 3): unit + instrumented
rem  Kullanim: emulator ACIKKEN bu dosyayi calistir.
rem  Raporlar docs\test-results\tests_TARIH klasorune kopyalanir.
rem ============================================================
setlocal

rem gradlew icin Java gerekiyor. JAVA_HOME yoksa Android Studio'nun kendi Java'sini (jbr) kullan
if not defined JAVA_HOME if exist "%ProgramFiles%\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr"

rem Proje klasorune gec (bu dosya scripts klasorunde duruyor)
cd /d "%~dp0.."

rem Klasor adi icin tarih-saat: 20261121_142530 gibi
for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd_HHmmss"') do set STAMP=%%i
set OUT=docs\test-results\tests_%STAMP%
if not exist "%OUT%" mkdir "%OUT%"

echo [1/3] Unit testler calisiyor (bilgisayarda, emulator gerekmez)...
call gradlew.bat testDebugUnitTest --continue

echo.
echo [2/3] Instrumented testler calisiyor (emulatorde)...
rem leaveApksInstalledAfterRun: test bitince uygulama silinmesin, Loglar'daki kayitlar kaybolmasin
call gradlew.bat connectedDebugAndroidTest --continue -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true

echo.
echo [3/3] Raporlar kopyalaniyor...
rem HTML raporlar (tarayicida acilir) ve XML sonuclar (test sayisi, gecen / kalan)
xcopy /E /I /Y /Q "app\build\reports\tests\testDebugUnitTest" "%OUT%\unit-rapor" >nul
xcopy /E /I /Y /Q "app\build\test-results\testDebugUnitTest" "%OUT%\unit-xml" >nul
xcopy /E /I /Y /Q "app\build\reports\androidTests\connected" "%OUT%\instrumented-rapor" >nul
xcopy /E /I /Y /Q "app\build\outputs\androidTest-results\connected" "%OUT%\instrumented-xml" >nul

echo.
echo Bitti. Raporlar: %OUT%
echo   Unit         : %OUT%\unit-rapor\index.html
echo   Instrumented : %OUT%\instrumented-rapor klasorundeki index.html
pause
