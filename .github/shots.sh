set -x
mkdir -p shots
cap(){ sleep "$2"; adb exec-out screencap -p > "shots/$1.png"; }
A=com.straypex.airos/.MainActivity
adb install -r AIROS-Launcher/app/build/outputs/apk/debug/app-debug.apk
adb shell pm grant com.straypex.airos android.permission.READ_CALENDAR
adb shell cmd notification allow_listener com.straypex.airos/com.straypex.airos.AirNotifService
adb shell settings put secure enabled_accessibility_services com.straypex.airos/com.straypex.airos.AirAccess
adb shell settings put secure accessibility_enabled 1
adb shell cmd package set-home-activity $A
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 2036
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false
adb shell am start -n $A --ei wallSrc 1 --ei wall 7
sleep 10
adb shell cmd notification post -S bigtext -t "Ahmet" t1 "Akşam Roblox oynuyor muyuz? Yeni harita çıkmış"
adb shell cmd notification post -S bigtext -t "YouTube" t2 "Videon 1.000 görüntülemeye ulaştı"
adb shell appops set com.straypex.airos SYSTEM_ALERT_WINDOW allow
adb shell pm grant com.straypex.airos android.permission.DUMP || true
adb shell cmd notification allow_dnd com.straypex.airos || true
adb shell input keyevent KEYCODE_HOME
sleep 2
adb shell am start -n $A --es open games
cap 1-oyunlar 5
adb shell input keyevent KEYCODE_HOME
sleep 3
adb shell am start -n $A --es open gm --es gpkg com.google.android.deskclock
cap 2-oyun-paneli 6
cap 3-nisangah-fps 6
adb shell input keyevent KEYCODE_HOME
sleep 3
adb logcat -c
adb shell am start -n $A --es open gm --es gpkg com.android.settings --ez nopanel true
sleep 4
for k in 1 2 3 4 5 6; do adb shell input swipe 540 1800 540 500 300; adb shell input swipe 540 500 540 1800 300; done &
sleep 3
cap 4-fps-kaydirma 0
wait
adb logcat -d | grep -i "AirFps" | tail -25 || true
ls -la shots
