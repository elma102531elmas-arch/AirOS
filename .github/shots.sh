set -x
mkdir -p shots
cap(){ sleep "$2"; adb exec-out screencap -p > "shots/$1.png"; }
adb install -r AIROS-Launcher/app/build/outputs/apk/debug/app-debug.apk
adb shell cmd package set-home-activity com.straypex.airos/.MainActivity
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 2050
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 90 -e plugged false
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
adb shell input keyevent KEYCODE_HOME
cap 1-ana-ekran 12
adb shell input swipe 540 600 540 1500 300
cap 2-arama 3
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell input swipe 540 1900 540 1000 300
cap 3-uygulamalar 3
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell input swipe 150 880 150 880 1200
cap 4-menu 2
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell input swipe 540 1820 540 1820 1200
cap 5-ayarlar 3
adb shell input swipe 540 1900 540 600 500
cap 6-ayarlar-kilit 2
adb shell input swipe 540 1900 540 500 500
cap 7-ayarlar-ana-ekran 2
ls -la shots
