$ErrorActionPreference = "Stop"
Set-Location (Split-Path $PSScriptRoot)
$logs = Join-Path $PWD "build/pair"
New-Item -ItemType Directory -Force -Path $logs | Out-Null

function Start-TestClient($language) {
    $path = Join-Path $logs "$language.log"
    Start-Process -FilePath ".\gradlew.bat" -ArgumentList "--offline","-PpairCheck","runPair_$language" -WindowStyle Hidden -PassThru -RedirectStandardOutput $path -RedirectStandardError "$path.err"
}

$hostClient = Start-TestClient "en_us"
$deadline = (Get-Date).AddMinutes(3)
while (!(Select-String -Quiet -Path "$logs/en_us.log" -Pattern "LV_PAIR_READY")) {
    if ($hostClient.HasExited -or (Get-Date) -gt $deadline) { throw "Host failed. See $logs" }
    Start-Sleep -Seconds 1
}
$guestClient = Start-TestClient "ru_ru"
Wait-Process -InputObject $guestClient,$hostClient -Timeout 240
$worker = $null
foreach ($language in "en_us","ru_ru") {
    $pass = Select-String -Path "$logs/$language.log" -Pattern "LV_PAIR_PASS $language ([0-9a-f-]+)"
    if (!$pass) { throw "Missing pass for $language. See $logs" }
    $id = $pass.Matches[0].Groups[1].Value
    if ($worker -and $worker -ne $id) { throw "Different worker IDs" }
    $worker = $id
}
if ($hostClient.ExitCode -or $guestClient.ExitCode) { throw "Client failed. See $logs" }
Write-Output "Both languages passed for $worker"
