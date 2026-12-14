param([string]$Adb = "adb", [string]$Serial = "emulator-5554")
$ErrorActionPreference = "Stop"
function Invoke-Device {
    & $Adb -s $Serial @args
    if ($LASTEXITCODE -ne 0) { throw "ADB failed running $args" }
}
function Read-Screen {
    $result = Invoke-Device shell uiautomator dump /sdcard/gym-smoke.xml
    if ($result -match 'dumped to') {
        return [xml]((Invoke-Device shell cat /sdcard/gym-smoke.xml) -join '')
    }
}
function Assert-Screen([string]$prefix) {
    for ($attempt = 0; $attempt -lt 5; $attempt++) {
        $xml = Read-Screen
        if ($xml -and ($xml.SelectNodes('//node') | Where-Object { ([string]$_.text).StartsWith($prefix) })) { return }
        Start-Sleep -Seconds 1
    }
    throw "Expected screen label '$prefix'"
}
Invoke-Device shell input keyevent KEYCODE_WAKEUP
Invoke-Device shell wm dismiss-keyguard
Invoke-Device shell am force-stop com.fitness.tv
Invoke-Device shell am start -W -n com.fitness.tv/.MainActivity
Assert-Screen "Pause"
Invoke-Device shell input keyevent KEYCODE_BACK
Assert-Screen "FEATURED WORKOUT"
function Open-Section([string]$name) {
    for ($step = 0; $step -lt 12; $step++) {
        $xml = Read-Screen
        if ($xml -and $xml.SelectSingleNode("//node[@focused='true' and (@text='$name' or descendant::node[@text='$name'])]")) {
            Invoke-Device shell input keyevent KEYCODE_DPAD_CENTER
            return
        }
        Invoke-Device shell input keyevent KEYCODE_DPAD_DOWN
    }
    throw "Unable to focus $name with the remote"
}
Open-Section "Live Gym"
Assert-Screen "Dashboard"
Invoke-Device shell input keyevent KEYCODE_BACK
Assert-Screen "FEATURED WORKOUT"
Open-Section "Exercises"
Assert-Screen "Movement library"
Open-Section "Muscle Explorer"
Assert-Screen "Anterior view"
Open-Section "Timers"
Assert-Screen "Training clock"
Open-Section "Settings"
$screen = Read-Screen
if (!$screen.SelectSingleNode('//node[@text="Owner access" or @text="Set owner PIN"]')) {
    throw 'Owner PIN prompt missing'
}
Invoke-Device shell input keyevent KEYCODE_BACK
Assert-Screen "FEATURED WORKOUT"
Write-Output "PASS: Home, Live Gym, Back, library, anatomy, timers and owner PIN gate."
