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
cap 1-ana-ekran 4
adb shell am start -n $A --es open cc
cap 2-kontrol-merkezi 4
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell am start -n $A --es open notif
cap 3-bildirimler 4
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell am start -n $A --es open split
cap 4-bolunmus-ekran 6
ls -la shots
