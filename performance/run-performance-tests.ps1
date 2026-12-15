[CmdletBinding()]
param(
    [ValidateSet('baseline', 'load', 'stress', 'spike', 'endurance', 'volume', 'scalability')]
    [string]$Mode = 'baseline',
    [int]$Users = 1,
    [int]$RampUp = 10,
    [int]$DurationSeconds = 60,
    [int]$Loops = 1,
    [string]$Username = '',
    [string]$Password = '',
    [string]$JMeterHome = 'C:\Tools\apache-jmeter-5.6.3',
    [switch]$AllowHighLoad,
    [switch]$ConfirmNonProduction
)

$ErrorActionPreference = 'Stop'
$Username = if ([string]::IsNullOrWhiteSpace($Username)) { $env:BLUEMOON_USERNAME } else { $Username }
$Password = if ([string]::IsNullOrWhiteSpace($Password)) { $env:BLUEMOON_PASSWORD } else { $Password }
if ([string]::IsNullOrWhiteSpace($Username)) { $Username = 'admin' }
$performanceDir = $PSScriptRoot
$jmx = Join-Path $performanceDir 'bluemoon-api-performance.jmx'
$jmeter = Join-Path $JMeterHome 'bin\jmeter.bat'
$timestamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$outputRoot = Join-Path $performanceDir "runs\$timestamp-$Mode"

if (-not $ConfirmNonProduction) {
    throw 'Use -ConfirmNonProduction only for an approved non-production environment.'
}
if (-not (Test-Path -LiteralPath $jmx)) { throw "JMX not found: $jmx" }
if (-not (Test-Path -LiteralPath $jmeter)) { throw "JMeter not found: $jmeter" }
if ([string]::IsNullOrWhiteSpace($Password)) {
    throw "Set BLUEMOON_PASSWORD or pass -Password. Do not store credentials in this script."
}

function Invoke-JMeterScenario {
    param(
        [Parameter(Mandatory)] [string]$Name,
        [Parameter(Mandatory)] [int]$ScenarioUsers,
        [Parameter(Mandatory)] [int]$ScenarioRampUp,
        [Parameter(Mandatory)] [int]$ScenarioDuration,
        [Parameter(Mandatory)] [int]$ScenarioLoops,
        [Parameter(Mandatory)] [bool]$Scheduler
    )

    if ($ScenarioUsers -gt 100 -and -not $AllowHighLoad) {
        throw "$Name yêu cầu $ScenarioUsers VU. Chạy lại với -AllowHighLoad sau khi đã được phê duyệt."
    }
    $resultDir = Join-Path $outputRoot $Name
    New-Item -ItemType Directory -Path $resultDir -Force | Out-Null
    $jtl = Join-Path $resultDir 'results.jtl'
    $report = Join-Path $resultDir 'report'
    $args = @(
        '-n', '-t', $jmx,
        "-Jusername=$Username", "-Jpassword=$Password",
        '-Jhost=localhost', '-Jport=8080',
        "-Jusers=$ScenarioUsers", "-JrampUp=$ScenarioRampUp",
        "-Jduration=$ScenarioDuration", "-Jloops=$ScenarioLoops",
        "-Jscheduler=$($Scheduler.ToString().ToLowerInvariant())",
        '-l', $jtl, '-e', '-o', $report
    )
    Write-Host "Running $Name ($ScenarioUsers VU, ramp $ScenarioRampUp s, duration $ScenarioDuration s, loops $ScenarioLoops)"
    $previousLocation = Get-Location
    try {
        Set-Location (Join-Path $JMeterHome 'bin')
        & $jmeter @args
        $jmeterExitCode = $LASTEXITCODE
    }
    finally {
        Set-Location $previousLocation
    }
    if ($jmeterExitCode -ne 0) { throw "JMeter failed in scenario $Name with exit code $jmeterExitCode" }
    if (-not (Test-Path -LiteralPath (Join-Path $report 'index.html'))) {
        throw "JMeter không tạo được report cho scenario $Name"
    }
}

switch ($Mode) {
    "baseline" {
        Invoke-JMeterScenario -Name "baseline" -ScenarioUsers 1 -ScenarioRampUp $RampUp -ScenarioDuration $DurationSeconds -ScenarioLoops $Loops -Scheduler ($Loops -lt 0)
    }
    "load" {
        Invoke-JMeterScenario -Name "load" -ScenarioUsers $Users -ScenarioRampUp $RampUp -ScenarioDuration $DurationSeconds -ScenarioLoops -1 -Scheduler $true
    }
    "stress" {
        foreach ($level in @(100, 500, 1000)) {
            Invoke-JMeterScenario -Name "stress-$level-vu" -ScenarioUsers $level -ScenarioRampUp ([Math]::Max($RampUp, $level / 10)) -ScenarioDuration $DurationSeconds -ScenarioLoops -1 -Scheduler $true
        }
    }
    "spike" {
        Invoke-JMeterScenario -Name "spike-baseline" -ScenarioUsers 50 -ScenarioRampUp 30 -ScenarioDuration 60 -ScenarioLoops -1 -Scheduler $true
        Invoke-JMeterScenario -Name "spike-high" -ScenarioUsers 1000 -ScenarioRampUp 1 -ScenarioDuration 60 -ScenarioLoops -1 -Scheduler $true
        Invoke-JMeterScenario -Name "spike-recovery" -ScenarioUsers 50 -ScenarioRampUp 30 -ScenarioDuration 60 -ScenarioLoops -1 -Scheduler $true
    }
    "endurance" {
        if ($DurationSeconds -gt 3600 -and -not $AllowHighLoad) { throw 'Endurance dài hơn 1 giờ yêu cầu -AllowHighLoad và phê duyệt riêng.' }
        Invoke-JMeterScenario -Name 'endurance' -ScenarioUsers $Users -ScenarioRampUp $RampUp -ScenarioDuration $DurationSeconds -ScenarioLoops -1 -Scheduler $true
    }
    "volume" {
        Write-Warning "Volume test does not create data. Prepare an isolated DB fixture before running."
        Invoke-JMeterScenario -Name "volume" -ScenarioUsers $Users -ScenarioRampUp $RampUp -ScenarioDuration $DurationSeconds -ScenarioLoops -1 -Scheduler $true
    }
    "scalability" {
        foreach ($level in @(1, 10, 50, 100)) {
            Invoke-JMeterScenario -Name "scalability-$level-vu" -ScenarioUsers $level -ScenarioRampUp ([Math]::Max($RampUp, $level)) -ScenarioDuration $DurationSeconds -ScenarioLoops -1 -Scheduler $true
        }
    }
}

Write-Host "Artifacts: $outputRoot"