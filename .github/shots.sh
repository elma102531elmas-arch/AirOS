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
adb shell input keyevent KEYCODE_HOME
sleep 3
adb shell screenrecord --time-limit 6 --bit-rate 8000000 /sdcard/boot.mp4 &
sleep 0.5
adb shell am start -n $A --es open boot
cap 1-acilis 1.9
wait
adb pull /sdcard/boot.mp4 shots/boot.mp4
ls -la shots
