# AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
param(
    [ValidateSet("all", "debug", "staging", "release", "test")]
    [string]$Variant = "all"
)

$ErrorActionPreference = "Stop"
$RootDir = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
Set-Location $RootDir

Write-Host "==> [1/5] Checking Java & Gradle toolchain..." -ForegroundColor Cyan
if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    throw "Java JDK 17+ is required on PATH."
}
if (Get-Command gradle -ErrorAction SilentlyContinue) {
    $GradleCmd = "gradle"
} elseif (Test-Path ".\gradlew.bat") {
    $GradleCmd = ".\gradlew.bat"
} else {
    throw "Neither 'gradle' nor 'gradlew.bat' was found on PATH."
}

Write-Host "==> [2/5] Preparing .env configuration..." -ForegroundColor Cyan
if (-not (Test-Path ".env")) {
    Copy-Item ".env.example" ".env"
    Write-Host "Created .env from .env.example."
}

$envContent = Get-Content ".env" -Raw
if ($env:SUPABASE_URL) {
    if ($envContent -match "(?m)^SUPABASE_URL=.*") {
        $envContent = $envContent -replace "(?m)^SUPABASE_URL=.*", "SUPABASE_URL=$($env:SUPABASE_URL)"
    } else {
        $envContent += "`nSUPABASE_URL=$($env:SUPABASE_URL)"
    }
}
if ($env:SUPABASE_ANON_KEY) {
    if ($envContent -match "(?m)^SUPABASE_ANON_KEY=.*") {
        $envContent = $envContent -replace "(?m)^SUPABASE_ANON_KEY=.*", "SUPABASE_ANON_KEY=$($env:SUPABASE_ANON_KEY)"
    } else {
        $envContent += "`nSUPABASE_ANON_KEY=$($env:SUPABASE_ANON_KEY)"
    }
}
Set-Content -Path ".env" -Value $envContent -NoNewline

Write-Host "==> [3/5] Verifying debug & release keystores..." -ForegroundColor Cyan
if (-not (Test-Path "debug.keystore")) {
    keytool -genkey -v -keystore "debug.keystore" -storepass android -alias androiddebugkey `
        -keypass android -keyalg RSA -keysize 2048 -validity 10000 `
        -dname "CN=Android Debug,O=Android,C=US"
}

if ($Variant -eq "release" -or $Variant -eq "all") {
    $KsPath = if ($env:KEYSTORE_PATH) { $env:KEYSTORE_PATH } else { Join-Path $RootDir "my-upload-key.jks" }
    if (-not (Test-Path $KsPath)) {
        if (-not $env:STORE_PASSWORD) { $env:STORE_PASSWORD = "QuoteRidgeUpload2026!" }
        if (-not $env:KEY_PASSWORD) { $env:KEY_PASSWORD = $env:STORE_PASSWORD }
        Write-Host "Generating local upload keystore at $KsPath..."
        keytool -genkey -v -keystore $KsPath -alias upload -keyalg RSA -keysize 2048 -validity 10000 `
            -storepass $env:STORE_PASSWORD -keypass $env:KEY_PASSWORD `
            -dname "CN=Quote Ridge Release,O=Quote Ridge,C=NG"
    }
}

Write-Host "==> [4/5] Running unit tests..." -ForegroundColor Cyan
& $GradleCmd :app:testDebugUnitTest --tests "com.example.MaterialQuantityEstimatorTest" --tests "com.example.QuotationCalculatorTest" --tests "com.example.ExampleUnitTest"

Write-Host "==> [5/5] Building Android APK/AAB variants ($Variant)..." -ForegroundColor Cyan
switch ($Variant) {
    "debug"   { & $GradleCmd :app:assembleDebug }
    "staging" { & $GradleCmd :app:assembleStaging }
    "release" { & $GradleCmd :app:assembleRelease :app:bundleRelease }
    "test"    { Write-Host "Tests completed." }
    "all"     { & $GradleCmd :app:assembleDebug :app:assembleStaging :app:assembleRelease :app:bundleRelease }
}

Write-Host "==> Build complete! Outputs located in app\build\outputs\" -ForegroundColor Green
