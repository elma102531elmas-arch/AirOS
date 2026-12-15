set -x
mkdir -p shots
cap(){ sleep "$2"; adb exec-out screencap -p > "shots/$1.png"; }
A=com.straypex.airos/.MainActivity
adb root; sleep 3
adb shell "date 121522502026.00" || true
adb install -r AIROS-Launcher/app/build/outputs/apk/debug/app-debug.apk
adb shell cmd package set-home-activity $A
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 2250
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 90 -e plugged false
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
adb shell input keyevent KEYCODE_HOME
cap 1-ana-ekran 14
adb shell am start -n $A --es open syssettings
cap 2-ayarlar 5
adb shell am start -n $A --es open settings --es scrollTo "AIROS · GÖRÜNÜM"
cap 3-ayarlar-airos 6
adb shell am start -n $A --es open web
cap 4-airos-web 6
adb shell am start -n $A --es open web --es url "tr.wikipedia.org"
cap 5-web-sayfa 14
adb shell am start -n $A --es open web --ez incog true
cap 6-gizli-mod 6
adb shell am start -n $A --es open notes
cap 7-notlar 5
adb shell input keyevent KEYCODE_HOME
sleep 3
adb shell input swipe 540 700 540 1500 300
cap 8-arama 4
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell am start -n $A --ei theme 1
sleep 4
adb shell am start -n $A --es open settings
cap 9-koyu-tema 6
ls -la shots
