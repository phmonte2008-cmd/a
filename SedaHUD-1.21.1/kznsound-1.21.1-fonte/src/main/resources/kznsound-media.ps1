param([string]$action = "watch", [int]$source = 0, [int]$parent = 0)
$ErrorActionPreference = "SilentlyContinue"
[Console]::OutputEncoding = New-Object Text.UTF8Encoding $false
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and
    $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await($op, $type) {
    $task = $asTask.MakeGenericMethod($type).Invoke($null, @($op))
    $task.Wait(3000) | Out-Null
    $task.Result
}
$null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]
$mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])

function Pick {
    $all = @($mgr.GetSessions())
    $spotify = $all | Where-Object { $_.SourceAppUserModelId -match 'Spotify' }
    $yt = $all | Where-Object { $_.SourceAppUserModelId -match 'youtube|chrome|msedge|brave|opera|firefox|308046B0AF4A39CB' }
    if ($source -eq 1) { $list = @($spotify) }
    elseif ($source -eq 2) { $list = @($yt) }
    else { $list = @($spotify) + @($yt) }
    $list = @($list | Where-Object { $_ })
    $playing = $list | Where-Object { $_.GetPlaybackInfo().PlaybackStatus -eq 'Playing' } | Select-Object -First 1
    if ($playing) { return $playing }
    return $list | Select-Object -First 1
}

if ($action -ne "watch") {
    $s = Pick
    if (-not $s) { exit }
    if ($action -eq "toggle") { $op = $s.TryTogglePlayPauseAsync() }
    elseif ($action -eq "next") { $op = $s.TrySkipNextAsync() }
    else { $op = $s.TrySkipPreviousAsync() }
    Await $op ([bool]) | Out-Null
    exit
}

while ($parent -eq 0 -or (Get-Process -Id $parent)) {
    $line = ""
    $s = Pick
    if ($s) {
        $m = Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
        $t = $s.GetTimelineProperties()
        $isPlaying = $s.GetPlaybackInfo().PlaybackStatus -eq 'Playing'
        $pos = $t.Position.TotalMilliseconds
        if ($isPlaying -and $t.LastUpdatedTime.Year -gt 2000) {
            $pos += ([DateTimeOffset]::Now - $t.LastUpdatedTime).TotalMilliseconds
        }
        $line = @(($m.Title -replace "\t", " "), ($m.Artist -replace "\t", " "),
            [long]$pos, [long]$t.EndTime.TotalMilliseconds, [int]$isPlaying) -join "`t"
    }
    try { [Console]::Out.WriteLine($line); [Console]::Out.Flush() } catch { break }
    Start-Sleep -Milliseconds 700
}
