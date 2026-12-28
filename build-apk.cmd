@echo off
rem Build release APK for koleboshin tools (signed if keystore.properties exists).
setlocal
cd /d "%~dp0"
if not defined JAVA_HOME if exist C:\srv\android\jdk\jdk-21.0.13.1+2\bin\java.exe set "JAVA_HOME=C:\srv\android\jdk\jdk-21.0.13.1+2"
if not defined ANDROID_HOME if exist C:\srv\android\sdk set "ANDROID_HOME=C:\srv\android\sdk"
if not defined ANDROID_HOME if exist C:\srv\android\sdk set "ANDROID_SDK_ROOT=C:\srv\android\sdk"
call "%~dp0gradlew.bat" :app:assembleRelease --console=plain %*
if errorlevel 1 exit /b 1
echo APK: %~dp0app\build\outputs\apk\release\app-release.apk
endlocal
