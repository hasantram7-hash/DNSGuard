#!/bin/sh
# DNS Guard Gradle Wrapper launcher.
# NOTE: If gradle/wrapper/gradle-wrapper.jar is absent after extracting from a text-only export,
# generate it once with:  gradle wrapper --gradle-version 8.11.1
# or let GitHub Actions bootstrap Gradle directly (see .github/workflows/android-build.yml).
if [ -f "$(dirname "$0")/gradle/wrapper/gradle-wrapper.jar" ]; then
  exec java -Xmx1536m -jar "$(dirname "$0")/gradle/wrapper/gradle-wrapper.jar" "$@"
elif command -v gradle >/dev/null 2>&1; then
  exec gradle "$@"
else
  echo "Error: gradle-wrapper.jar not found and system 'gradle' is not installed."
  echo "Use GitHub Actions (.github/workflows/android-build.yml) or run 'gradle wrapper --gradle-version 8.11.1'."
  exit 1
fi
