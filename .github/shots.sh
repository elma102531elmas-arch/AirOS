set -x
mkdir -p shots
cap(){ sleep "$2"; adb exec-out screencap -p > "shots/$1.png"; }
A=com.straypex.airos/.MainActivity
adb install -r AIROS-Launcher/app/build/outputs/apk/debug/app-debug.apk
adb shell cmd package set-home-activity $A
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 2036
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false
adb shell am start -n $A --ei wallSrc 1 --ei wall 7
sleep 8
adb shell am force-stop com.straypex.airos
adb shell am start -n $A
cap 1-acilis 0.7
sleep 8
adb shell am start -n $A --es open games
cap 3-oyunlar 4
ls -la shots
