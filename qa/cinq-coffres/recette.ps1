# Windows PowerShell 5.1. Offline integration test, synthetic data only.
[CmdletBinding()]
param([Parameter(Mandatory=$true)][string]$Script)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version 2.0

if ($env:RUNNER_ENVIRONMENT -ne 'github-hosted' -or $env:RUNNER_OS -ne 'Windows' -or
    $env:GITHUB_REPOSITORY -ne 'kenzimayaka-glitch/NAXA' -or !$env:RUNNER_TEMP) {
    throw 'Only the disposable Windows runner on Jobly is supported.'
}
$original = (Resolve-Path -LiteralPath $Script).ProviderPath
$originalHash = (Get-FileHash -LiteralPath $original -Algorithm SHA256).Hash
$javaBin = Split-Path -Parent (Get-Command keytool.exe -CommandType Application -ErrorAction Stop | Select-Object -First 1).Source
$csc = Join-Path $env:WINDIR 'Microsoft.NET\Framework64\v4.0.30319\csc.exe'
$lab = Join-Path $env:RUNNER_TEMP ('jobly-qa-' + [guid]::NewGuid().ToString('N'))
$bin = Join-Path $lab 'bin'
$folder = Join-Path $lab 'five fixtures'
$copy = Join-Path $lab 'Client.ps1'
$dummy = Join-Path $lab 'demo.p12'
$der = Join-Path $lab 'demo.der'
$writes = Join-Path $lab 'writes'
$prompts = Join-Path $lab 'prompts'
$failures = Join-Path $lab 'unexpected'
$apiCalls = Join-Path $lab 'calls'
$fixturePassword = 'LocalFixtureOnly-431'
$wasPath = $env:PATH
$wasConfig = $env:GH_CONFIG_DIR
$wasLocation = Get-Location

function Read-Host {
    param([string]$Prompt,[switch]$AsSecureString)
    if ($AsSecureString) {
        [IO.File]::AppendAllText($prompts, 'P')
        return (ConvertTo-SecureString $fixturePassword -AsPlainText -Force)
    }
    [IO.File]::AppendAllText($prompts, 'C')
    return 'IMPORTER'
}

try {
    [void][IO.Directory]::CreateDirectory($bin)
    [void][IO.Directory]::CreateDirectory($folder)
    Set-Location -LiteralPath $lab
    foreach ($tokenName in 'GH_TOKEN','GITHUB_TOKEN','GH_ENTERPRISE_TOKEN','GITHUB_ENTERPRISE_TOKEN','GH_HOST') {
        Remove-Item -LiteralPath ('Env:'+$tokenName) -ErrorAction SilentlyContinue
    }
    $env:GH_CONFIG_DIR = Join-Path $lab 'empty-gh-config'
    $env:PATH = "$bin;$javaBin;$env:WINDIR\System32;$env:WINDIR;$PSHOME"
    $env:JOBLY_MOCK_HOME = $lab
    $env:JOBLY_DEMO_PASS = $fixturePassword
    foreach ($log in $writes,$prompts,$apiCalls) { [IO.File]::WriteAllText($log, '') }
    # One neutral, disposable certificate. The mock never contacts a remote service.
    & "$javaBin\keytool.exe" -genkeypair -alias demo -keyalg RSA -keysize 2048 -validity 1 -storetype PKCS12 -keystore $dummy -storepass:env JOBLY_DEMO_PASS -keypass:env JOBLY_DEMO_PASS -dname 'CN=Disposable Test Only,O=Local Fixture' -noprompt
    if ($LASTEXITCODE -ne 0) { throw 'Could not create the test fixture.' }
    & "$javaBin\keytool.exe" -exportcert -alias demo -keystore $dummy -storetype PKCS12 -storepass:env JOBLY_DEMO_PASS -file $der
    if ($LASTEXITCODE -ne 0) { throw 'Could not extract the fixture certificate.' }
    $pin = (Get-FileHash -Algorithm SHA256 -LiteralPath $der).Hash.ToLowerInvariant()
    $env:JOBLY_DEMO_PIN = $pin
    foreach ($app in 'bootik','loyable','zipple','grillad','naxa-services') {
        Copy-Item -LiteralPath $dummy -Destination (Join-Path $folder ($app + '-release.p12'))
    }
    $expected = @()
    foreach ($prefix in 'BOOTIK_SIGNING','GRILLAD_SIGNING','ZIPPLE_SIGNING','LOYABLE') {
        $keystore = if ($prefix -eq 'LOYABLE') {'KEYSTORE_BASE64'} else {'KEYSTORE_B64'}
        foreach ($suffix in $keystore,'STORE_PASSWORD','KEY_ALIAS','KEY_PASSWORD') {
            $expected += $prefix + '_' + $suffix
        }
    }
    [IO.File]::WriteAllLines((Join-Path $lab 'expected'),[string[]]$expected)
    $fixed = 'ee4ae58ceed87fdd9576f037f2bd3b2deadc0135051a2258000c31b77b86f493'
    $body = [IO.File]::ReadAllText($original)
    if ([regex]::Matches($body,$fixed,'IgnoreCase').Count -ne 1) { throw 'Expected exactly one LOYABLE pin.' }
    $body = [regex]::Replace($body,$fixed,$pin,'IgnoreCase')
    [IO.File]::WriteAllText($copy,$body,[Text.Encoding]::UTF8)
    # Independent C# command validates arguments, raw stdin and single-write semantics.
    $mockSource = @'
using System;
using System.IO;
using System.Linq;
using System.Text;
class GhMock {
    static string Home = Environment.GetEnvironmentVariable("JOBLY_MOCK_HOME");
    const string Repo = "kenzimayaka-glitch/NAXA";
    const string Internal = "bf191f3afa01f42c1872ce14c8444424d59b0addecf3eac7877a002d4f16b82d";
    static string FileAt(string file) { return Path.Combine(Home,file); }
    static int Reject(string reason) {
        File.AppendAllText(FileAt("unexpected"),reason + Environment.NewLine);
        Console.Error.WriteLine("Mock rejected: " + reason);
        return 7;
    }
    static int Main(string[] args) {
        try {
            if (args.Length == 7 && args[0] == "api" && args[4] == "--paginate") args = args.Where(x => x != "--paginate").ToArray();
            if (args.Length == 6 && args[0] == "api" && args[1] == "--hostname" &&
                args[2] == "github.com" && args[4] == "--jq" && args[5].Length > 0) {
                string endpoint = args[3].TrimStart('/');
                string root = "repos/"+Repo;
                string site = root+"/environments/production";
                File.AppendAllText(FileAt("calls"), endpoint + Environment.NewLine);
                if (endpoint == "user") Console.WriteLine("kenzimayaka-glitch");
                else if (endpoint == root) Console.WriteLine("1403444880");
                else if (endpoint == root + "/actions/secrets?per_page=100") { }
                else if (endpoint == site + "/secrets?per_page=100") {
                    foreach(string name in File.ReadAllLines(FileAt("writes"))) Console.WriteLine(name);
                } else if (endpoint == root + "/actions/variables?per_page=100") {
                    foreach(var key in new[]{"BOOTIK","GRILLAD","ZIPPLE"})
                        Console.WriteLine(key+"_SIGNING_CERT_SHA256\t"+Environment.GetEnvironmentVariable("JOBLY_DEMO_PIN"));
                    Console.WriteLine("NAXA_SERVICES_APPROVED_SIGNER_SHA256\t"+(File.Exists(FileAt("approved-demo")) ? Environment.GetEnvironmentVariable("JOBLY_DEMO_PIN") : Internal));
                } else if (endpoint == site + "/variables?per_page=100") { }
                else return Reject("endpoint");
                return 0;
            }
            if (args.Length != 7 || args[0] != "secret" || args[1] != "set" ||
                args[3] != "--repo" || args[4] != Repo || args[5] != "--env" || args[6] != "production")
                return Reject("command or target");
            string keyName = args[2];
            if (!File.ReadAllLines(FileAt("expected")).Contains(keyName)) return Reject("unexpected name");
            if (File.ReadAllLines(FileAt("writes")).Contains(keyName)) return Reject("duplicate write");
            string required = keyName.EndsWith("_KEY_ALIAS") ? "demo" :
                keyName.EndsWith("_PASSWORD") ? Environment.GetEnvironmentVariable("JOBLY_DEMO_PASS") :
                Convert.ToBase64String(File.ReadAllBytes(FileAt("demo.p12")));
            using (var input = Console.OpenStandardInput())
            using (var mem = new MemoryStream()) {
                input.CopyTo(mem);
                if (!mem.ToArray().SequenceEqual(Encoding.UTF8.GetBytes(required))) return Reject("stdin mismatch, delta " + (mem.Length - Encoding.UTF8.GetBytes(required).Length));
            }
            File.AppendAllText(FileAt("writes"),keyName+Environment.NewLine);
            return 0;
        } catch (Exception) { return Reject("mock error"); }
    }
}
'@
    $cs = Join-Path $lab 'GhMock.cs'
    $exe = Join-Path $bin 'gh.exe'
    [IO.File]::WriteAllText($cs,$mockSource,[Text.Encoding]::ASCII)
    & $csc /nologo /target:exe /optimize+ "/out:$exe" $cs
    if ($LASTEXITCODE -ne 0 -or !(Test-Path -LiteralPath $exe)) { throw 'Mock compilation failed.' }
    if ((Get-Command gh -CommandType Application -ErrorAction Stop | Select-Object -First 1).Source -ne $exe) { throw 'Mock command not selected.' }
    $encoded = [Convert]::ToBase64String([IO.File]::ReadAllBytes($dummy))
    $preview = & $original -Dossier $folder *>&1 | Out-String
    if ([IO.File]::ReadAllText($apiCalls).Length -or [IO.File]::ReadAllText($prompts).Length) { throw 'Preview contacted mock or requested password.' }
    Write-Host 'Preview passed without network or password.'
    foreach ($pass in 1,2) {
        [IO.File]::WriteAllText($prompts,'')
        [IO.File]::WriteAllText($apiCalls,'')
        $output = & $copy -Dossier $folder -Importer *>&1 | Out-String
        if (!$? -or $LASTEXITCODE -ne 0) { throw "Client failed on pass $pass." }
        if ($output.Contains($fixturePassword) -or $output.Contains($encoded)) { throw 'A fixture value was logged.' }
        if (Test-Path -LiteralPath $failures) { throw ('Unexpected mock calls: '+[IO.File]::ReadAllText($failures)) }
        $actual = [IO.File]::ReadAllLines($writes)
        if ($actual.Count -ne 16 -or (Compare-Object -CaseSensitive $expected $actual)) { Write-Host $output; throw 'Wrong resulting inventory.' }
        $interactions = [IO.File]::ReadAllText($prompts)
        if ($pass -eq 1 -and $interactions -notmatch '^P{4,}C$') { throw 'Expected password requests and one final confirmation.' }
        if ($pass -eq 2 -and $interactions.Contains('C')) { throw 'Unexpected confirmation on repeat.' }
        $calls = [IO.File]::ReadAllLines($apiCalls)
        $remoteInventory = @($calls | Where-Object { $_ -eq 'repos/kenzimayaka-glitch/NAXA/environments/production/secrets?per_page=100' })
        if ($remoteInventory.Count -lt 1 -or ($pass -eq 1 -and $remoteInventory.Count -lt 2)) { throw 'Missing inventory check.' }
        if ($pass -eq 1) {
            Write-Host 'PASS 1: four applications, 16 exact mock writes, production environment, internal Services pin excluded.'
        } else {
            Write-Host 'PASS 2: 16 names preserved, no overwrite, no extra confirmation.'
        }
    }
    # Third scenario with an independent synthetic reference. Keep all existing test secrets.
    [IO.File]::WriteAllText((Join-Path $lab 'approved-demo'),'yes')
    [IO.File]::WriteAllText($prompts,'')
    foreach ($suffix in 'KEYSTORE_BASE64','STORE_PASSWORD','KEY_ALIAS','KEY_PASSWORD') {
        $expected += 'NAXA_SERVICES_RELEASE_' + $suffix
    }
    [IO.File]::WriteAllLines((Join-Path $lab 'expected'),[string[]]$expected)
    $output = & $original -Dossier $folder -Importer *>&1 | Out-String
    if ($output.Contains($fixturePassword) -or $output.Contains($encoded)) { throw 'A fixture value was logged.' }
    if (Test-Path -LiteralPath $failures) { throw ('Unexpected mock calls: '+[IO.File]::ReadAllText($failures)) }
    $actual = [IO.File]::ReadAllLines($writes)
    if ($actual.Count -ne 20 -or (Compare-Object -CaseSensitive $expected $actual)) { Write-Host $output; throw 'Expected 20 simulated entries.' }
    Write-Host 'PASS 3: four more writes for a synthetic admissible reference, 20 exact names in total, no overwrite.'
    if ((Get-FileHash -Algorithm SHA256 -LiteralPath $original).Hash -ne $originalHash) { throw 'Original changed.' }
    Write-Host 'Offline test only. No real credentials, no GitHub request, no production identity approved.'
} finally {
    Set-Location -LiteralPath $wasLocation.Path
    $env:PATH = $wasPath
    $env:GH_CONFIG_DIR = $wasConfig
    Remove-Item Env:JOBLY_DEMO_PASS,Env:JOBLY_MOCK_HOME,Env:JOBLY_DEMO_PIN -ErrorAction SilentlyContinue
    if (Test-Path -LiteralPath $lab) { Remove-Item -LiteralPath $lab -Force -Recurse }
}
