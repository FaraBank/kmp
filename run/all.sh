#!/bin/bash
# Builds, installs and starts the Android and iOS apps at the same time.
# Android Studio can't start both from a Compound configuration, because it ignores the device chosen for each.
cd "$(dirname "$0")/.." || exit 1
export JAVA_HOME="${JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"

android() {
	local sdk adb devices device
	sdk="${ANDROID_HOME:-$(sed -n 's/^sdk.dir=//p' local.properties)}"
	adb="$sdk/platform-tools/adb"
	devices=$("$adb" devices | awk '$2 == "device" { print $1 }')
	[ -n "$devices" ] || { echo "No Android device is running. Start one and run again."; return 1; }
	./gradlew --console=plain :androidApp:assembleDebug || return 1
	for device in $devices; do
		"$adb" -s "$device" install -r -t androidApp/build/outputs/apk/debug/androidApp-debug.apk || return 1
		"$adb" -s "$device" shell am force-stop no1.farabank.kmp
		"$adb" -s "$device" shell am start -W -n no1.farabank.kmp/no1.farabank.MainActivity | grep -q "Status: ok" || return 1
		echo "Started on $device"
	done
}

ios() {
	local phone products=build/ios/Build/Products/Debug-iphonesimulator
	phone=$(xcrun simctl list devices booted | grep iPhone | grep -oE '[0-9A-F-]{36}' | head -1)
	[ -n "$phone" ] || { echo "No iPhone simulator is running. Start one and run again."; return 1; }
	xcodebuild -quiet -workspace iosApp/iosApp.xcworkspace -scheme iOS -configuration Debug \
		-destination "id=$phone" -derivedDataPath build/ios JAVA_HOME="$JAVA_HOME" build || return 1
	xcrun simctl install "$phone" "$products/FaraBank(KMP).app" || return 1
	xcrun simctl launch --terminate-running-process "$phone" no1.farabank || return 1
	open -a Simulator
	echo "Started on $phone"
}

set -o pipefail
android 2>&1 | sed -l 's/^/[Android] /' &
androidJob=$!
ios 2>&1 | sed -l 's/^/[iOS] /' &
iosJob=$!

result=0
wait $androidJob || { echo "Android failed"; result=1; }
wait $iosJob || { echo "iOS failed"; result=1; }
exit $result
