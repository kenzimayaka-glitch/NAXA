#requires -Version 5.1
<#
  Configuration des cinq coffres existants de Jobly. Windows PowerShell 5.1 ou PowerShell 7.
  Base de travail privee, hors depot. Ne publie aucun APK. Ne modifie aucune reference.
  Sans -Importer le script affiche les chemins et les noms des secrets, sans acces reseau.
  Avec -Importer, gh doit etre connecte a kenzimayaka-glitch et un JDK 17+ disponible.
  Exemple : .\Configurer-Jobly.ps1 -Dossier 'C:\Release' -Importer
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$Dossier,
    [ValidateSet('bootik','loyable','naxa-services','zipple','grillad')]
    [string[]]$Applications = @('bootik','loyable','naxa-services','zipple','grillad'),
    [switch]$Importer
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$repo = 'kenzimayaka-glitch/NAXA'
$destination = 'production'
$pinLoyable = 'ee4ae58ceed87fdd9576f037f2bd3b2deadc0135051a2258000c31b77b86f493'
$refuse = @('bf191f3afa01f42c1872ce14c8444424d59b0addecf3eac7877a002d4f16b82d',
            '5bf74d33cb29f20540c5424b59698d02b9375f6497f7514dd01eb294f072df61')
$utf8 = [Text.UTF8Encoding]::new($false)
$plans = @()
$folder = Get-Item -LiteralPath $Dossier
if (!$folder.PSIsContainer -or $folder.PSProvider.Name -ne 'FileSystem') { throw 'Dossier local invalide.' }
foreach ($app in ($Applications | Sort-Object -Unique)) {
    $app = $app.ToLowerInvariant()
    $code = $app.ToUpperInvariant().Replace('-','_')
    $prefix = $code + '_SIGNING_'
    $pinName = $prefix + 'CERT_SHA256'
    $suffix = 'KEYSTORE_B64'
    if ($app -eq 'loyable') {
        $prefix = 'LOYABLE_'
        $pinName = 'LOYABLE_SIGNING_CERT_SHA256'
        $suffix = 'KEYSTORE_BASE64'
    }
    if ($app -eq 'naxa-services') {
        $prefix = 'NAXA_SERVICES_RELEASE_'
        $pinName = 'NAXA_SERVICES_APPROVED_SIGNER_SHA256'
        $suffix = 'KEYSTORE_BASE64'
    }
    $names = @($suffix,'STORE_PASSWORD','KEY_ALIAS','KEY_PASSWORD') | ForEach-Object { $prefix + $_ }
    $path = Join-Path $folder.FullName ($app + '-release.p12')
    if (!(Test-Path -LiteralPath $path -PathType Leaf)) { Write-Warning "Introuvable, ignore : $path"; continue }
    $file = Get-Item -LiteralPath $path
    if ($file.Length -lt 1 -or $file.Length -gt 36864) { Write-Warning "$app : taille incompatible avec GitHub Secrets."; continue }
    $plans += [pscustomobject]@{App=$app; Code=$code; File=$path; Names=$names; Ref=$pinName}
    Write-Host "$($file.Name) -> $($names -join ', ')"
}
if (!$plans.Count) { throw 'Aucun des cinq fichiers attendu trouve. Verifier -Dossier.' }
if (!$Importer) { Write-Host 'Apercu uniquement. Aucun mot de passe lu ni secret transmis.'; return }

$gh = (Get-Command gh -CommandType Application -ErrorAction Stop | Select-Object -First 1).Source
$java = (Get-Command java -CommandType Application -ErrorAction Stop | Select-Object -First 1).Source
if ($env:GH_HOST -and $env:GH_HOST -ne 'github.com') { throw 'Hote GH_HOST inattendu.' }
if ($env:GH_DEBUG -or $env:GH_TRACE) { throw 'Desactivez GH_DEBUG et GH_TRACE avant cet import.' }

function Read-JoblyIndex([string]$Path, [string]$Filter) {
    $items = & $gh api --hostname github.com $Path --paginate --jq $Filter
    if ($LASTEXITCODE -ne 0) { throw "Lecture GitHub impossible pour $Path. Verifier gh auth status et les droits." }
    return $items
}
function Get-JoblyState {
    $who = & $gh api --hostname github.com user --jq .login
    if ($LASTEXITCODE -ne 0 -or "$who" -ne 'kenzimayaka-glitch') { throw 'Compte incorrect. Utiliser gh auth switch -h github.com -u kenzimayaka-glitch ou gh auth login --web.' }
    $repoID = & $gh api --hostname github.com "repos/$repo" --jq .id
    if ($LASTEXITCODE -ne 0 -or "$repoID" -ne '1403444880') { throw 'Depot Jobly non confirme.' }
    $names = @()
    $vars = @{}
    foreach ($level in @('actions','environments/production')) {
        $names += @(Read-JoblyIndex "repos/$repo/$level/secrets?per_page=100" '.secrets[].name')
        foreach ($line in @(Read-JoblyIndex "repos/$repo/$level/variables?per_page=100" '.variables[] | [.name, .value] | @tsv')) {
            $fields = $line -split ([char]9),2
            if ($fields.Count -eq 2 -and $fields[0] -match '^(BOOTIK|LOYABLE|NAXA_SERVICES|ZIPPLE|GRILLAD)_(.*_)?(SHA256|KEY_ALIAS)$') {
                $vars[$fields[0]] = $fields[1]
            }
        }
    }
    [pscustomobject]@{Names=$names; Vars=$vars}
}
function Get-JoblyReference($Plan,$State) {
    if ($Plan.App -eq 'loyable') { return $pinLoyable }
    return ([string]$State.Vars[$Plan.Ref]).Replace(':','').Trim().ToLowerInvariant()
}
function Test-JoblyOccupied($Plan,$State) {
    $pattern = '^' + $Plan.Code + '_(SIGNING_|ANDROID_|RELEASE_)?(KEYSTORE_(BASE64|B64|PASSWORD)|STORE_PASS(WORD)?|KEY_ALIAS|KEY_PASS(WORD)?)$'
    return (@($State.Names | Where-Object { $_ -match $pattern }).Count -gt 0)
}
function Read-JoblyPassword([string]$Title) {
    $value = Read-Host -Prompt $Title -AsSecureString
    if (!$value -or !$value.Length) { throw 'Saisie vide.' }
    return $value
}
function Convert-JoblyText([Security.SecureString]$Value) {
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($Value)
    try { return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
}

# Les mots de passe et le contenu PKCS12 passent sur l'entree standard.
# Jamais dans la ligne de commande, l'environnement, un fichier .env ou le presse-papiers.
function Invoke-JoblyPipe([string]$Exe,[string]$Arguments,[string]$Payload) {
    $info = [Diagnostics.ProcessStartInfo]::new()
    $info.FileName = $Exe
    $info.Arguments = $Arguments
    $info.UseShellExecute = $false
    $info.CreateNoWindow = $true
    $info.RedirectStandardInput = $true
    $info.RedirectStandardOutput = $true
    $info.RedirectStandardError = $true
    foreach ($item in @('_JAVA_OPTIONS','JAVA_TOOL_OPTIONS','JDK_JAVA_OPTIONS','CLASSPATH','GH_DEBUG','GH_TRACE')) {
        $null = $info.EnvironmentVariables.Remove($item)
    }
    $info.EnvironmentVariables['GH_HOST'] = 'github.com'
    $info.EnvironmentVariables['GH_PROMPT_DISABLED'] = '1'
    if ($Exe -eq $java) {
        foreach ($item in @('GH_TOKEN','GITHUB_TOKEN')) { $info.EnvironmentVariables.Remove($item) }
    }
    # Windows PowerShell 5.1 can write a UTF-8 preamble before the first byte.
    $before = [Console]::InputEncoding
    try {
        [Console]::InputEncoding = $utf8
        $proc = [Diagnostics.Process]::Start($info)
    } finally { [Console]::InputEncoding = $before }
    $data = $utf8.GetBytes($Payload)
    try {
        $out = $proc.StandardOutput.ReadToEndAsync()
        $err = $proc.StandardError.ReadToEndAsync()
        $stream = $proc.StandardInput.BaseStream
        $stream.Write($data,0,$data.Length)
        $stream.Close()
        if (!$proc.WaitForExit(90000)) { $proc.Kill(); throw 'Delai depasse. Verifier les noms avant la reprise.' }
        $null = $err.GetAwaiter().GetResult()
        if ($proc.ExitCode -ne 0) { throw 'Echec du processus. Verifier JDK 17+, droits GitHub et connexion.' }
        $answer = $out.GetAwaiter().GetResult()
        if ($Exe -eq $java) { return $answer.Trim() }
    }
    finally { [Array]::Clear($data,0,$data.Length); $proc.Dispose() }
}

# Le seul fichier temporaire contient ce code public, sans cle ni mot de passe.
$source = @'
import java.security.*;
import java.security.cert.X509Certificate;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
class InspectJobly {
    public static void main(String[] args) {
        try {
            var in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
            var line = in.readLine();
            if (line == null || line.isBlank()) { System.out.print("EMPTY"); return; }
            if (line.charAt(0)==0xfeff) { System.out.print("BOM"); return; }
            var data = Base64.getDecoder().decode(line);
            var store = in.readLine().toCharArray();
            var entry = in.readLine().toCharArray();
            var pin = in.readLine();
            var ks = KeyStore.getInstance("PKCS12");
            ks.load(new ByteArrayInputStream(data), store);
            var aliases = new ArrayList<String>();
            for (var a : Collections.list(ks.aliases())) if (ks.isKeyEntry(a) && ks.getCertificate(a) instanceof X509Certificate) aliases.add(a);
            var digest = MessageDigest.getInstance("SHA-256");
            var hex = HexFormat.of();
            if (aliases.size() > 1) {
                var keep = new ArrayList<String>();
                for (var a : aliases) if (hex.formatHex(digest.digest(ks.getCertificate(a).getEncoded())).equals(pin)) keep.add(a);
                aliases = keep;
            }
            if (aliases.size()!=1) { System.out.print("AMBIGUOUS"); return; }
            var alias = aliases.get(0);
            var cert = (X509Certificate)ks.getCertificate(alias);
            var fp = hex.formatHex(digest.digest(cert.getEncoded()));
            if (!fp.equals(pin)) { System.out.print("DIFFERENT "+fp); return; }
            cert.checkValidity();
            try {
                if (!(ks.getKey(alias,entry) instanceof PrivateKey)) throw new KeyStoreException();
            } catch (UnrecoverableKeyException error) { System.out.print("ENTRY"); return; }
            var name = Base64.getEncoder().encodeToString(alias.getBytes(StandardCharsets.UTF_8));
            System.out.print("MATCH "+fp+" "+name);
        } catch (Exception failure) { System.out.print("INVALID_"+failure.getClass().getSimpleName()); }
    }
}
'@

function Get-JoblyCertificate($Bytes,$Pass,$KeyPass,[string]$Pin) {
    $s = Convert-JoblyText $Pass
    $k = Convert-JoblyText $KeyPass
    if ($s -match '[\r\n\x00]' -or $k -match '[\r\n\x00]') { throw 'Valeur multiligne refusee.' }
    $lf = [char]10
    $inputText = [Convert]::ToBase64String($Bytes) + $lf + $s + $lf + $k + $lf + $Pin + $lf
    Invoke-JoblyPipe $java ('--source 17 "' + $javaFile + '"') $inputText
}

$state = Get-JoblyState
$javaFile = Join-Path ([IO.Path]::GetTempPath()) ('InspectJobly-' + [guid]::NewGuid().ToString('N') + '.java')
$ready = @()
$buffers = @()
$protected = @()
try {
    [IO.File]::WriteAllText($javaFile,$source,$utf8)
    foreach ($plan in $plans) {
        $label = $plan.App
        if (Test-JoblyOccupied $plan $state) { Write-Warning "$label : secrets deja presents, aucun remplacement. Verifier les noms en cas d'import partiel."; continue }
        $pin = Get-JoblyReference $plan $state
        try {
            $raw = [IO.File]::ReadAllBytes($plan.File)
            $buffers += ,$raw
            if ($raw.Length -gt 36864) { throw 'Coffre trop grand.' }
            $pass = Read-JoblyPassword "$label - mot de passe du fichier .p12"
            $protected += $pass
            $key = $pass
            $result = Get-JoblyCertificate $raw $pass $key $pin
            if ($result -eq 'ENTRY') {
                $key = Read-JoblyPassword "$label - mot de passe distinct de la cle"
                $protected += $key
                $result = Get-JoblyCertificate $raw $pass $key $pin
            }
            $parts = $result -split ' '
            if ($parts[0] -notin @('MATCH','DIFFERENT') -or $parts.Count -lt 2 -or $parts[1] -notmatch '^[0-9a-f]{64}$') {
                $why = 'FORMAT'
                if ($parts.Count -eq 1 -and $parts[0] -match '^(EMPTY|BOM|ENTRY|AMBIGUOUS|INVALID_[a-zA-Z]+)
            }
            $fp = $parts[1]
            Write-Host "$label - SHA-256 public du certificat : $fp"
            if ($refuse -contains $fp) { throw 'Certificat interne ou expose, interdit de production.' }
            if ($refuse -contains $pin) { throw "Reference $($plan.Ref) interdite. Validation independante obligatoire." }
            if ($pin -notmatch '^[0-9a-f]{64}$') { throw "Reference $($plan.Ref) absente ou invalide." }
            if ($parts[0] -ne 'MATCH' -or $fp -ne $pin -or $parts.Count -ne 3) { throw 'Empreinte differente de la reference de production.' }
            $aliasName = $utf8.GetString([Convert]::FromBase64String($parts[2]))
            if ([string]::IsNullOrWhiteSpace($aliasName) -or $aliasName -match '[\r\n\x00]') { throw 'Alias invalide.' }
            $ready += [pscustomobject]@{Plan=$plan;Store=$raw;Password=$pass;Entry=$key;Alias=$aliasName;Fingerprint=$fp}
            Write-Host "$label : coffre et reference concordants."
        }
        catch { Write-Warning "$label : $($_.Exception.Message) Aucun envoi pour cette application." }
    }
    if (!$ready.Count) { Write-Host 'Aucun nouveau coffre admissible. Aucune ecriture.'; return }
    $list = ($ready | ForEach-Object { $_.Plan.App }) -join ', '
    Write-Host "Cible GitHub : $repo / $destination. Applications admissibles : $list."
    $confirm = Read-Host -Prompt 'Tapez IMPORTER pour envoyer les secrets de ces applications'
    if ($confirm -cne 'IMPORTER') { Write-Host 'Annule. Aucun envoi.'; return }

    $state = Get-JoblyState
    $done = @()
    foreach ($item in $ready) {
        $plan = $item.Plan
        if ((Test-JoblyOccupied $plan $state) -or ((Get-JoblyReference $plan $state) -ne $item.Fingerprint)) {
            Write-Warning "$($plan.App) : configuration modifiee, aucun envoi."; continue
        }
        $written = @()
        try {
            # Placer le coffre en dernier. Un lot partiel ne doit pas pouvoir etre utilise.
            foreach ($idx in @(2,3,1,0)) {
                $name = $plan.Names[$idx]
                $value = switch ($idx) {
                    0 { [Convert]::ToBase64String($item.Store) }
                    1 { Convert-JoblyText $item.Password }
                    2 { $item.Alias }
                    3 { Convert-JoblyText $item.Entry }
                }
                Invoke-JoblyPipe $gh "secret set $name --repo $repo --env $destination" $value
                $value = $null
                $written += $name
            }
            $done += $plan.App
            Write-Host "$($plan.App) : 4 secrets envoyes."
        }
        catch {
            Write-Warning "$($plan.App) : echec pour $name. Secrets confirmes : $($written -join ', '). Controler les noms dans production avant reprise."
        }
    }
    Write-Host "Envois complets : $($done.Count) sur $($plans.Count) fichiers detectes."
    Write-Host 'La signature des APK reste distincte. Controle des identites sur main :'
    Write-Host 'gh workflow run cinq-controle-identites.yml --repo kenzimayaka-glitch/NAXA --ref main'
}
finally {
    foreach ($secure in $protected) { $secure.Dispose() }
    foreach ($raw in $buffers) { [Array]::Clear($raw,0,$raw.Length) }
    Remove-Item -LiteralPath $javaFile -ErrorAction SilentlyContinue
}
) { $why = $parts[0] }
                throw "Verifier le mot de passe et la validite du coffre ($why)."
            }
            $fp = $parts[1]
            Write-Host "$label - SHA-256 public du certificat : $fp"
            if ($refuse -contains $fp) { throw 'Certificat interne ou expose, interdit de production.' }
            if ($refuse -contains $pin) { throw "Reference $($plan.Ref) interdite. Validation independante obligatoire." }
            if ($pin -notmatch '^[0-9a-f]{64}$') { throw "Reference $($plan.Ref) absente ou invalide." }
            if ($parts[0] -ne 'MATCH' -or $fp -ne $pin -or $parts.Count -ne 3) { throw 'Empreinte differente de la reference de production.' }
            $aliasName = $utf8.GetString([Convert]::FromBase64String($parts[2]))
            if ([string]::IsNullOrWhiteSpace($aliasName) -or $aliasName -match '[\r\n\x00]') { throw 'Alias invalide.' }
            $ready += [pscustomobject]@{Plan=$plan;Store=$raw;Password=$pass;Entry=$key;Alias=$aliasName;Fingerprint=$fp}
            Write-Host "$label : coffre et reference concordants."
        }
        catch { Write-Warning "$label : $($_.Exception.Message) Aucun envoi pour cette application." }
    }
    if (!$ready.Count) { Write-Host 'Aucun nouveau coffre admissible. Aucune ecriture.'; return }
    $list = ($ready | ForEach-Object { $_.Plan.App }) -join ', '
    Write-Host "Cible GitHub : $repo / $destination. Applications admissibles : $list."
    $confirm = Read-Host -Prompt 'Tapez IMPORTER pour envoyer les secrets de ces applications'
    if ($confirm -cne 'IMPORTER') { Write-Host 'Annule. Aucun envoi.'; return }

    $state = Get-JoblyState
    $done = @()
    foreach ($item in $ready) {
        $plan = $item.Plan
        if ((Test-JoblyOccupied $plan $state) -or ((Get-JoblyReference $plan $state) -ne $item.Fingerprint)) {
            Write-Warning "$($plan.App) : configuration modifiee, aucun envoi."; continue
        }
        $written = @()
        try {
            # Placer le coffre en dernier. Un lot partiel ne doit pas pouvoir etre utilise.
            foreach ($idx in @(2,3,1,0)) {
                $name = $plan.Names[$idx]
                $value = switch ($idx) {
                    0 { [Convert]::ToBase64String($item.Store) }
                    1 { Convert-JoblyText $item.Password }
                    2 { $item.Alias }
                    3 { Convert-JoblyText $item.Entry }
                }
                Invoke-JoblyPipe $gh "secret set $name --repo $repo --env $destination" $value
                $value = $null
                $written += $name
            }
            $done += $plan.App
            Write-Host "$($plan.App) : 4 secrets envoyes."
        }
        catch {
            Write-Warning "$($plan.App) : echec pour $name. Secrets confirmes : $($written -join ', '). Controler les noms dans production avant reprise."
        }
    }
    Write-Host "Envois complets : $($done.Count) sur $($plans.Count) fichiers detectes."
    Write-Host 'La signature des APK reste distincte. Controle des identites sur main :'
    Write-Host 'gh workflow run cinq-controle-identites.yml --repo kenzimayaka-glitch/NAXA --ref main'
}
finally {
    foreach ($secure in $protected) { $secure.Dispose() }
    foreach ($raw in $buffers) { [Array]::Clear($raw,0,$raw.Length) }
    Remove-Item -LiteralPath $javaFile -ErrorAction SilentlyContinue
}
