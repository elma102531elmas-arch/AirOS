set -x
mkdir -p shots
cap(){ sleep "$2"; adb exec-out screencap -p > "shots/$1.png"; }
A=com.straypex.airos/.MainActivity
adb install -r AIROS-Launcher/app/build/outputs/apk/debug/app-debug.apk
adb shell pm grant com.straypex.airos android.permission.READ_CALENDAR
adb shell cmd package set-home-activity $A
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 2036
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
adb shell input keyevent KEYCODE_HOME
cap 1-acilis 0.9
sleep 10
adb shell am start -n $A --ei wallSrc 1 --ei wall 7
cap 2-ana-ekran 9
adb shell am start -n $A --es open games
cap 3-oyunlar 4
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell am start -n $A --es open settings
cap 4-ayarlar 5
adb shell am start -n $A --es open settings --es page display
cap 5-ekran 6
adb shell am start -n $A --es open settings --es page battery
cap 6-pil 6
adb shell am start -n $A --es open settings --es page about
cap 7-hakkinda 6
adb shell am start -n $A --es open web
cap 8-air-web 6
ls -la shots
