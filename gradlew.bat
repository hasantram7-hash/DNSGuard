@echo off
REM DNS Guard Gradle Wrapper launcher (Windows)
if exist "%~dp0gradle\wrapper\gradle-wrapper.jar" (
  java -Xmx1536m -jar "%~dp0gradle\wrapper\gradle-wrapper.jar" %*
) else (
  where gradle >nul 2>nul
  if %errorlevel%==0 (
    gradle %*
  ) else (
    echo Error: gradle-wrapper.jar not found and system gradle is not installed.
    echo Run 'gradle wrapper --gradle-version 8.11.1' or open in Android Studio.
    exit /b 1
  )
)
