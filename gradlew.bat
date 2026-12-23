@echo off
setlocal
set APP_HOME=%~dp0
set WRAPPER_JAR=%APP_HOME%gradle\wrapper\gradle-wrapper.jar
if exist "%WRAPPER_JAR%" (
  java -classpath "%WRAPPER_JAR%" org.gradle.wrapper.GradleWrapperMain %*
  exit /b %ERRORLEVEL%
)
where gradle >nul 2>nul
if %ERRORLEVEL%==0 (
  echo Gradle wrapper JAR is absent; using the installed Gradle distribution.
  gradle %*
  exit /b %ERRORLEVEL%
)
echo ERROR: Gradle wrapper JAR is missing and no system Gradle installation is available.
echo Open the project in Android Studio or install Gradle 8.10.2.
exit /b 1
