set -x
mkdir -p shots
cap(){ sleep "$2"; adb exec-out screencap -p > "shots/$1.png"; }
A=com.straypex.airos/.MainActivity
adb install -r AIROS-Launcher/app/build/outputs/apk/debug/app-debug.apk
adb shell pm grant com.straypex.airos android.permission.READ_CALENDAR
adb shell appops set com.straypex.airos SYSTEM_ALERT_WINDOW allow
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
cap 1-ana-ekran 1
adb logcat -d | grep -E "AirBars" | head -20
adb logcat -c
# yarış testi: hesap makinesini aç, geri, hemen notları aç
adb shell input tap 148 1476
sleep 1.5
adb shell input keyevent KEYCODE_BACK
sleep 0.15
adb shell input tap 670 1476
cap 2-yaris-notlar 2.5
adb shell input keyevent KEYCODE_BACK
sleep 1.5
# başka uygulamanın üstünden Air paneli
adb shell am start -n com.google.android.deskclock/com.android.deskclock.DeskClock
sleep 3
cap 5-air-cizgisi 0.5
adb shell input swipe 200 20 200 1500 450
cap 4-uygulamada-bildirimler 1.5
adb shell input swipe 540 2000 540 300 250
sleep 2
adb shell input swipe 900 20 900 1500 450
cap 3-uygulamada-kontrol-merkezi 1.5
adb shell input swipe 540 2000 540 300 250
sleep 2
adb shell input swipe 250 20 250 1500 450
cap 3b-tekrar-bildirimler 1.5
adb shell input swipe 540 2000 540 300 250
sleep 1.5
# 3 tuşlu gezinme
adb shell cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton || adb shell cmd overlay enable com.android.internal.systemui.navbar.threebutton
sleep 4
cap 6-air-tuslar 1
adb shell input tap 540 2350
cap 7-ana-tusu 2
adb shell am start -n $A --es open immersive
cap 8-tam-ekran 2.5
sleep 5
adb shell am start -n $A --es open emu
cap 9-emulator 6
adb logcat -d | grep -E "AndroidRuntime|FATAL EXCEPTION|at com.straypex|AirBars|AirWeb|AccessibilityManager|airos.*Exception" | head -80
adb shell dumpsys window windows | grep -iE "Window #|airos" | grep -iB1 airos | head -30
adb shell settings get secure enabled_accessibility_services
ls -la shots
