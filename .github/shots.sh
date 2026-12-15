set -x
mkdir -p shots
cap(){ sleep "$2"; adb exec-out screencap -p > "shots/$1.png"; }
A=com.straypex.airos/.MainActivity
adb install -r AIROS-Launcher/app/build/outputs/apk/debug/app-debug.apk
adb shell cmd package set-home-activity $A
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0050
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 90 -e plugged false
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
adb shell input keyevent KEYCODE_HOME
cap 1-telefonun-duvar-kagidi 14
adb shell appops set com.straypex.airos MANAGE_EXTERNAL_STORAGE allow
adb shell am force-stop com.straypex.airos
adb shell input keyevent KEYCODE_HOME
cap 2-gercek-bulaniklik 12
adb shell input tap 410 900
adb exec-out screencap -p > shots/3-logo-acilis-a.png
sleep 0.1
adb exec-out screencap -p > shots/4-logo-acilis-b.png
sleep 4
adb shell input keyevent KEYCODE_HOME
sleep 3
adb shell am start -n $A --es open settings --es scrollTo "DUVAR KÂĞIDI"
cap 5-ayarlar-duvar 7
ls -la shots
