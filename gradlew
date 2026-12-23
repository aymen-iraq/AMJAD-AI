#!/bin/sh
set -eu
APP_HOME="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
if [ -f "$WRAPPER_JAR" ]; then
  exec "${JAVA_HOME:+$JAVA_HOME/bin/}java" -classpath "$WRAPPER_JAR" org.gradle.wrapper.GradleWrapperMain "$@"
fi
if command -v gradle >/dev/null 2>&1; then
  echo "Gradle wrapper JAR is absent; using the installed Gradle distribution." >&2
  exec gradle "$@"
fi
echo "ERROR: Gradle wrapper JAR is missing and no system Gradle installation is available." >&2
echo "Run this project with Android Studio, or install Gradle 8.10.2 and retry." >&2
exit 1
