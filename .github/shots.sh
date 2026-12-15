set -x
mkdir -p shots
cap(){ sleep "$2"; adb exec-out screencap -p > "shots/$1.png"; }
A=com.straypex.airos/.MainActivity
adb install -r AIROS-Launcher/app/build/outputs/apk/debug/app-debug.apk
adb shell cmd package set-home-activity $A
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 2330
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 90 -e plugged false
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
adb shell input keyevent KEYCODE_HOME
sleep 12
adb shell am start -n $A --ei layout 1
cap 1-kategori-sayfa1 6
for n in 2 3 4 5; do adb shell input swipe 950 1300 120 1300 250; cap "$n-kategori-sayfa$n" 3; done
adb shell input keyevent KEYCODE_HOME
sleep 2
adb shell am start -n $A --es open settings --es scrollTo "ANA"
cap 6-ayarlar-duzen 6
ls -la shots
