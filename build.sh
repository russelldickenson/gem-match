#!/usr/bin/env bash
set -euo pipefail

export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"

cd "$(dirname "$0")"

# Signing config lives in keystore.properties (gitignored); see app/build.gradle.kts.
if [ ! -f keystore.properties ]; then
    echo "Warning: keystore.properties not found; the APK will be unsigned and not installable." >&2
fi

./gradlew :app:assembleRelease

APK_PATH=$(find app/build/outputs/apk/release -name "*.apk" | head -n 1)

if [ -z "$APK_PATH" ]; then
    echo "Error: No APK found in app/build/outputs/apk/release/" >&2
    exit 1
fi

cp "$APK_PATH" ./gem_match.apk
echo "Success! APK moved to: ./gem_match.apk"

# Confirm the APK is signed (newest build-tools that has apksigner).
APKSIGNER=$(find "$ANDROID_HOME/build-tools" -name apksigner 2>/dev/null | sort | tail -n 1)
if [ -n "$APKSIGNER" ]; then
    if "$APKSIGNER" verify --print-certs ./gem_match.apk >/dev/null 2>&1; then
        echo "Signature: verified"
    else
        echo "Signature: NOT signed (or verification failed)" >&2
        exit 1
    fi
fi
