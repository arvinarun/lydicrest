param(
    [string]$KeytoolPath = "keytool"
)

$ErrorActionPreference = "Stop"
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$privateDirectory = Join-Path $projectRoot ".local"
$keystorePath = Join-Path $privateDirectory "lydicrest-signing.p12"
$secretsPath = Join-Path $privateDirectory "signing-secrets.txt"
$base64Path = Join-Path $privateDirectory "keystore-base64.txt"
$fingerprintPath = Join-Path $projectRoot "signing-cert.sha256"

if (Test-Path -LiteralPath $keystorePath) {
    throw "A signing key already exists. Keep using it; do not generate a replacement."
}

New-Item -ItemType Directory -Path $privateDirectory -Force | Out-Null
$randomBytes = New-Object byte[] 32
$generator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try { $generator.GetBytes($randomBytes) } finally { $generator.Dispose() }
$password = [Convert]::ToBase64String($randomBytes)
$alias = "lydicrest"

& $KeytoolPath -genkeypair -keystore $keystorePath -storetype PKCS12 -alias $alias `
    -keyalg RSA -keysize 4096 -sigalg SHA256withRSA -validity 10000 `
    -dname "CN=Lydicrest Android Signing" -storepass $password -keypass $password -noprompt 2>$null
if ($LASTEXITCODE -ne 0) { throw "keytool failed to create the signing key" }

$certificate = (& $KeytoolPath -list -v -keystore $keystorePath -storepass $password -alias $alias 2>&1 | Out-String)
$fingerprintMatch = [regex]::Match($certificate, 'SHA256:\s*([0-9A-Fa-f:]+)')
if ($LASTEXITCODE -ne 0 -or -not $fingerprintMatch.Success) {
    throw "Could not read the signing certificate fingerprint"
}
$fingerprint = $fingerprintMatch.Groups[1].Value.Replace(":", "").ToLowerInvariant()
[System.IO.File]::WriteAllText($fingerprintPath, $fingerprint + "`n")
[System.IO.File]::WriteAllText($base64Path, [Convert]::ToBase64String([System.IO.File]::ReadAllBytes($keystorePath)))
[System.IO.File]::WriteAllText($secretsPath, @"
LYDICREST_STORE_PASSWORD=$password
LYDICREST_KEY_ALIAS=$alias
LYDICREST_KEY_PASSWORD=$password
"@)

Write-Output "Created the private signing key and GitHub secret values in .local/."
Write-Output "Back up .local/lydicrest-signing.p12 and .local/signing-secrets.txt privately."
Write-Output "The public certificate fingerprint is in signing-cert.sha256."
