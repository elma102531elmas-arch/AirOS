set -x
mkdir -p shots
cap(){ sleep "$2"; adb exec-out screencap -p > "shots/$1.png"; }
A=com.straypex.airos/.MainActivity
adb root; sleep 3
adb shell "date 121521502026.00" || true
adb shell dumpsys package com.android.settings | grep -io "com.android.settings/[^ ]*\(navigation\|gesture\)[^ ]*" | sort -u
adb install -r AIROS-Launcher/app/build/outputs/apk/debug/app-debug.apk
adb shell cmd package set-home-activity $A
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 2150
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 90 -e plugged false
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
adb shell input keyevent KEYCODE_HOME
cap 1-ana-ekran-ios 14
adb shell am start -n $A --ei iconStyle 2
cap 2-ana-ekran-airos 8
adb shell am start -n $A --ez seedNotes true --es open notes
cap 3-notlar 4
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell am start -n $A --es open calc --es keys "1250x12="
cap 4-hesap-makinesi 5
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell am start -n $A --es open settings --es scrollTo "SİMGELER"
cap 5-ayarlar-simge-gezinme 5
adb shell am start -n $A --es open nav
cap 6-sistem-gezinme 5
adb shell input keyevent KEYCODE_HOME
sleep 3
adb shell am start -n $A --ei iconStyle 1
sleep 4
adb shell input swipe 540 1900 540 1000 300
cap 7-tum-uygulamalar 3
ls -la shots
