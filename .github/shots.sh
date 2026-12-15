set -x
mkdir -p shots
A=com.straypex.airos/.MainActivity
adb install -r AIROS-Launcher/app/build/outputs/apk/debug/app-debug.apk
adb shell cmd package set-home-activity $A
adb shell appops set com.straypex.airos MANAGE_EXTERNAL_STORAGE allow
adb shell input keyevent KEYCODE_HOME
sleep 14
adb shell screenrecord --time-limit 5 /sdcard/l.mp4 &
sleep 1.5
adb shell input tap 410 900
sleep 6
adb pull /sdcard/l.mp4 shots/launch.mp4
ls -la shots
