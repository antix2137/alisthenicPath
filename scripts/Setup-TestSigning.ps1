# Windows PowerShell 5.1 (.NET Framework 4.7.2+) or PowerShell 7
[CmdletBinding()]
param([string]$GoogleServices, [switch]$FingerprintsOnly)
$ErrorActionPreference = 'Stop'
$repo = 'antix2137/alisthenicPath'
$folder = Join-Path $HOME '.android'
$keyPath = Join-Path $folder 'calisthenics-path-test.p12'
$secret = 'CP_TEST_KEYSTORE_BASE64'
if (-not (Test-Path -LiteralPath $keyPath)) {
    if ($GoogleServices) { throw 'Najpierw skonfiguruj klucz testowy na tym komputerze.' }
    [void][IO.Directory]::CreateDirectory($folder)
    # Windows PowerShell 5.1 uses a different RSA provider. Create an exportable
    # temporary certificate with the Windows certificate cmdlets instead.
    if ($env:OS -eq 'Windows_NT') {
        $tempPath = Join-Path $folder ([Guid]::NewGuid().ToString() + '.p12')
        $cert = $null
        try {
            $cert = New-SelfSignedCertificate -Type Custom -Subject 'CN=CalisthenicsPath Test' `
                -KeyAlgorithm RSA -KeyLength 2048 -HashAlgorithm SHA256 `
                -KeyExportPolicy Exportable -KeyUsage DigitalSignature `
                -CertStoreLocation 'Cert:\CurrentUser\My' `
                -NotBefore (Get-Date).AddDays(-1) -NotAfter (Get-Date).AddYears(30)
            $password = ConvertTo-SecureString 'android' -AsPlainText -Force
            Export-PfxCertificate -Cert $cert -FilePath $tempPath -Password $password `
                -CryptoAlgorithmOption TripleDES_SHA1 -ErrorAction Stop | Out-Null
            [IO.File]::Move($tempPath, $keyPath)
        } finally {
            if (Test-Path -LiteralPath $tempPath) { Remove-Item -LiteralPath $tempPath }
            if ($null -ne $cert) {
                Remove-Item -LiteralPath ('Cert:\CurrentUser\My\' + $cert.Thumbprint) -DeleteKey -ErrorAction Continue
            }
        }
    } else {
        $rsa = [Security.Cryptography.RSA]::Create()
        try {
            $rsa.KeySize = 2048
            $request = [Security.Cryptography.X509Certificates.CertificateRequest]::new(
                'CN=CalisthenicsPath Test', $rsa, [Security.Cryptography.HashAlgorithmName]::SHA256,
                [Security.Cryptography.RSASignaturePadding]::Pkcs1)
            $now = [DateTimeOffset]::UtcNow
            $cert = $request.CreateSelfSigned($now.AddDays(-1), $now.AddYears(30))
            try {
                $bytes = $cert.Export([Security.Cryptography.X509Certificates.X509ContentType]::Pfx, 'android')
                $stream = [IO.File]::Open($keyPath, [IO.FileMode]::CreateNew, [IO.FileAccess]::Write)
                try { $stream.Write($bytes, 0, $bytes.Length) } finally { $stream.Dispose() }
            } finally { $cert.Dispose() }
        } finally { $rsa.Dispose() }
    }
}
$loaded = [Security.Cryptography.X509Certificates.X509Certificate2]::new(
    $keyPath, 'android', [Security.Cryptography.X509Certificates.X509KeyStorageFlags]::EphemeralKeySet)
try {
    if (-not $loaded.HasPrivateKey) { throw 'Brak klucza prywatnego.' }
    $sha1 = $loaded.Thumbprint
    $hasher = [Security.Cryptography.SHA256]::Create()
    try { $sha256 = [BitConverter]::ToString($hasher.ComputeHash($loaded.RawData)).Replace('-', ':') }
    finally { $hasher.Dispose() }
    Write-Host ('SHA-1   ' + ($sha1 -replace '(..)(?=.)', '$1:'))
    Write-Host ('SHA-256 ' + $sha256)
} finally { $loaded.Dispose() }
if ($FingerprintsOnly) { return }
$sourcePath = $keyPath
if ($GoogleServices) {
    $sourcePath = (Get-Item -LiteralPath $GoogleServices).FullName
    $config = Get-Content -LiteralPath $sourcePath -Raw | ConvertFrom-Json
    $client = @($config.client | Where-Object { $_.client_info.android_client_info.package_name -eq 'com.example.calisthenicsprogress' })
    if ($config.project_info.project_id -ne 'calisthenicspath-ebe3b' -or $client.Count -ne 1 -or $config.private_key) {
        throw 'Wybierz google-services.json dla aplikacji Android CalisthenicsPath.'
    }
    $oauth = $client[0].oauth_client
    if (3 -notin $oauth.client_type -or -not ($oauth | Where-Object {
        $_.client_type -eq 1 -and $_.android_info.certificate_hash -eq $sha1
    })) { throw 'Dodaj odciski w Firebase i pobierz aktualny google-services.json.' }
    $secret = 'CP_GOOGLE_SERVICES_BASE64'
}
Write-Host "Repozytorium $repo"
Write-Host "Nazwa sekretu GitHub Actions (Name) = $secret"
Write-Host 'Zachowaj kopie pliku .android/calisthenics-path-test.p12 w bezpiecznym miejscu. Nie publikuj go.'
$encoded = [Convert]::ToBase64String([IO.File]::ReadAllBytes($sourcePath))
try {
    if (Get-Command gh -CommandType Application -ErrorAction SilentlyContinue) {
        gh auth status --hostname github.com *> $null
        if ($LASTEXITCODE -eq 0) {
            $names = gh secret list --repo $repo --json name --jq '.[].name'
            if ($LASTEXITCODE -ne 0) { throw 'Nie udalo sie odczytac listy sekretow.' }
            if ($secret -in $names -and $secret -eq 'CP_TEST_KEYSTORE_BASE64') {
                throw 'Klucz juz jest na GitHubie. Nie nadpisano go.'
            }
            if ((Read-Host "Zapisac $secret w $repo przez GitHub CLI? Wpisz TAK") -eq 'TAK') {
                $encoded | gh secret set $secret --repo $repo
                if ($LASTEXITCODE -ne 0) { throw 'GitHub nie zapisal sekretu.' }
                Write-Host 'Sekret zapisany.'
            }
            return
        }
    }
    Start-Process "https://github.com/$repo/settings/secrets/actions/new"
    Write-Host "W polu Name wpisz $secret. Nie nadpisuj istniejacego klucza."
    Write-Host 'Wylacz historie i synchronizacje schowka przed kopiowaniem. Wklej wartosc tylko w pole Secret na GitHubie.'
    if ((Read-Host 'Skopiowac sekret do schowka? Wpisz TAK') -ne 'TAK') { return }
    Set-Clipboard -Value $encoded
    try { [void](Read-Host 'Wklej w Secret, kliknij Add secret, po czym nacisnij tu Enter, aby wyczyscic schowek') }
    finally { Set-Clipboard -Value ([string]::Empty) }
} finally { Remove-Variable encoded -ErrorAction SilentlyContinue }
