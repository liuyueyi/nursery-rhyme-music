param(
    [string]$Adb = 'adb',
    [string]$Serial = '',
    [int]$ObserveSeconds = 15
)

$ErrorActionPreference = 'Stop'
$deviceArgs = @()
if ($Serial) { $deviceArgs = @('-s', $Serial) }
& $Adb @deviceArgs get-state
if ($LASTEXITCODE -ne 0) { throw 'Connect one device or pass -Serial.' }

Write-Host 'Cold-starting Little Piano. Any current recording in that app will be interrupted.'
& $Adb @deviceArgs shell am force-stop com.hui.littlepiano
if ($LASTEXITCODE -ne 0) { throw 'Could not stop the app.' }
& $Adb @deviceArgs shell am start -W -n com.hui.littlepiano/.MainActivity
if ($LASTEXITCODE -ne 0) { throw 'Could not start the app. Install the debug APK first.' }
Write-Host "Switch instruments on the device during the next $ObserveSeconds seconds."
Start-Sleep -Seconds $ObserveSeconds
& $Adb @deviceArgs shell dumpsys meminfo com.hui.littlepiano
& $Adb @deviceArgs logcat -d -t 1000 -s 'LittlePiano:D' '*:S'
