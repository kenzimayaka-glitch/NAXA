#requires -Version 7.2
<#
  Transport uniquement. Ne signe pas et ne crée aucune clé.
  Utiliser sur le poste qui conserve les PKCS12, après connexion de gh au compte propriétaire.
  Exemple : ./Coffres-Jobly.ps1 -Dossier C:\Release -Applications bootik,loyable,zipple -Importer
  Sans -Importer, la commande liste uniquement les fichiers attendus.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string] $Dossier,
    [ValidateSet('bootik','loyable','grillad','zipple')]
    [string[]] $Applications = @('bootik','loyable','zipple','grillad'),
    [switch] $Importer
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$repo = 'kenzimayaka-glitch/NAXA'
$destination = 'production'
$items = foreach ($name in ($Applications | Sort-Object -Unique)) {
    $file = Get-Item -LiteralPath (Join-Path $Dossier ($name.ToLowerInvariant() + '-release.p12'))
    if ($file.PSIsContainer -or $file.Length -lt 1 -or $file.Length -gt 36000) { throw "Fichier non admis pour $name" }
    [pscustomobject]@{ Name = $name.ToUpperInvariant(); Path = $file.FullName }
}
if (-not $Importer) {
    $items | Select-Object Name, Path
    return
}
$gh = (Get-Command gh -CommandType Application -ErrorAction Stop | Select-Object -First 1).Source
if ($env:GH_HOST -and $env:GH_HOST -ne 'github.com') { throw "Hôte gh différent de github.com" }
$who = & $gh api --hostname github.com user --jq .login
if ($LASTEXITCODE -ne 0 -or $who -ne 'kenzimayaka-glitch') { throw 'Connectez gh au propriétaire du dépôt Jobly sur github.com.' }
$remote = & $gh api --hostname github.com "repos/$repo" --jq .id
if ($LASTEXITCODE -ne 0 -or "$remote" -ne '1403444880') { throw 'Identité du dépôt non confirmée.' }

function Get-JoblySecretNames {
    param([string] $Endpoint)
    $names = & $gh api --hostname github.com --paginate $Endpoint --jq '.secrets[].name'
    if ($LASTEXITCODE -ne 0) { throw "Lecture des noms de secrets impossible." }
    return $names
}

function Set-JoblyProtectedValue {
    param([string] $Name, [string] $Value)
    if ([string]::IsNullOrEmpty($Value) -or $Value.Contains([char]10) -or $Value.Contains([char]13)) {
        throw "Valeur vide ou multiligne refusée pour $Name"
    }
    $info = [System.Diagnostics.ProcessStartInfo]::new()
    $info.FileName = $gh
    $info.UseShellExecute = $false
    $info.RedirectStandardInput = $true
    $info.StandardInputEncoding = [System.Text.UTF8Encoding]::new($false)
    $info.Environment['GH_HOST'] = 'github.com'
    foreach ($arg in @('secret','set',$Name,'--repo',$repo,'--env',$destination)) {
        $info.ArgumentList.Add($arg)
    }
    $proc = [System.Diagnostics.Process]::Start($info)
    try {
        $proc.StandardInput.Write($Value)
        $proc.StandardInput.Close()
        $proc.WaitForExit()
        if ($proc.ExitCode -ne 0) { throw "Import interrompu pour $Name" }
    } finally { $proc.Dispose() }
}

$known = @(Get-JoblySecretNames "repos/$repo/actions/secrets") + @(Get-JoblySecretNames "repos/$repo/environments/$destination/secrets")
foreach ($item in $items) {
    $prefix = $item.Name + '_SIGNING_'
    $fileName = $prefix + 'KEYSTORE_B64'
    $passName = $prefix + 'STORE_PASSWORD'
    $existing = @($known | Where-Object { $_ -match ('^' + $item.Name + '_(SIGNING_|RELEASE_|ANDROID_)?(KEYSTORE|STORE_PASS|KEY_ALIAS|KEY_PASS)') })
    if ($existing.Count -gt 0) {
        Write-Warning "$($item.Name) ignoré, configuration préexistante à conserver."
        continue
    }
    $answer = Read-Host "Importer $($item.Name) dans $repo, environnement $destination ? Tapez OUI"
    if ($answer -cne 'OUI') { continue }
    $password = Read-Host "Mot de passe du coffre $($item.Name)" -AsSecureString
    if ($password.Length -eq 0) { $password.Dispose(); throw 'Mot de passe vide.' }
    $buf = [IntPtr]::Zero
    try {
        $buf = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($password)
        Set-JoblyProtectedValue $fileName ([Convert]::ToBase64String([IO.File]::ReadAllBytes($item.Path)))
        Set-JoblyProtectedValue $passName ([Runtime.InteropServices.Marshal]::PtrToStringBSTR($buf))
        Write-Host "$($item.Name) transmis. Le contrôle du certificat reste à exécuter dans Actions."
    } finally {
        if ($buf -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($buf) }
        $password.Dispose()
    }
}
