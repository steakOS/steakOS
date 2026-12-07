# SPDX-License-Identifier: Apache-2.0
# Copyright 2026 The steakOS Authors
#
# steakOS bootstrap (Windows 11) - one-line install P3.
# Ensures Java 21 (Temurin) + PostgreSQL 16 + DB roles, then runs install.ps1.
#
# Usage (Admin PowerShell only when deps are missing):
#   irm https://raw.githubusercontent.com/steakOS/steakOS/main/scripts/install/bootstrap.ps1 | iex
#   .\bootstrap.ps1 -Yes
#   .\bootstrap.ps1 -SkipDeps -BaseUrl https://github.com/steakOS/steakOS/releases/latest/download
#
# Environment: STEAKOS_CHANNEL (github|forgejo), STEAKOS_BASE_URL, STEAKOS_RAW_BASE,
#   STEAKOS_PREFIX, STEAKOS_ASSUME_YES, STEAKOS_HUB_* (Forgejo override)

[CmdletBinding()]
param(
    [string] $BaseUrl = $env:STEAKOS_BASE_URL,
    [string] $Prefix = $(if ($env:STEAKOS_PREFIX) { $env:STEAKOS_PREFIX } else { Join-Path $HOME 'steakOS' }),
    [string] $OfflineZip = '',
    [string] $Version = $env:STEAKOS_VERSION,
    [switch] $NoStart,
    [switch] $SkipDeps,
    [switch] $NoDb,
    [switch] $Yes
)

$ErrorActionPreference = 'Stop'
# Default install channel: https://github.com/steakOS/steakOS
$Org = if ($env:STEAKOS_GITHUB_ORG) { $env:STEAKOS_GITHUB_ORG } else { 'steakOS' }
$Repo = if ($env:STEAKOS_GITHUB_REPO) { $env:STEAKOS_GITHUB_REPO } else { 'steakOS' }
$Channel = if ($env:STEAKOS_CHANNEL) { $env:STEAKOS_CHANNEL } else { 'github' }
$HubHost = if ($env:STEAKOS_HUB_HOST) { $env:STEAKOS_HUB_HOST } else { 'http://umbrel.local:8101' }
$HubOwner = if ($env:STEAKOS_HUB_OWNER) { $env:STEAKOS_HUB_OWNER } else { 'hermesbro' }
$HubRepo = if ($env:STEAKOS_HUB_REPO) { $env:STEAKOS_HUB_REPO } else { 'steakOS' }
if ($env:STEAKOS_RAW_BASE) {
    $RawBase = $env:STEAKOS_RAW_BASE
} elseif ($Channel -eq 'forgejo') {
    $RawBase = "$HubHost/$HubOwner/$HubRepo/raw/branch/main"
} else {
    $RawBase = "https://raw.githubusercontent.com/$Org/$Repo/main"
}
if ($env:STEAKOS_ASSUME_YES -eq '1') { $Yes = $true }

function Resolve-ReleaseBase {
    if ($env:STEAKOS_BASE_URL) { return $env:STEAKOS_BASE_URL.TrimEnd('/') }
    if ($BaseUrl) { return $BaseUrl.TrimEnd('/') }
    if ($Channel -ne 'forgejo') {
        return "https://github.com/$Org/$Repo/releases/latest/download"
    }
    $meta = Invoke-RestMethod -UseBasicParsing -Uri "$HubHost/api/v1/repos/$HubOwner/$HubRepo/releases/latest"
    if (-not $meta.tag_name) { Die 'latest release has no tag_name' }
    return "$HubHost/$HubOwner/$HubRepo/releases/download/$($meta.tag_name)"
}

function Write-Info([string] $Msg) { Write-Host "==> $Msg" }
function Die([string] $Msg) { throw "error: $Msg" }

# psql prints one command tag per statement (CREATE TABLE, ALTER TABLE, CREATE INDEX, …).
# Count those starts in the schema file, then draw one updating line per kind.
function Get-SchemaStatementTotals([string] $Path) {
    $totals = @{}
    foreach ($line in [System.IO.File]::ReadLines($Path)) {
        $t = $line.Trim()
        $tag = $null
        if ($t -match '^CREATE TABLE\b') { $tag = 'CREATE TABLE' }
        elseif ($t -match '^CREATE (UNIQUE )?INDEX\b') { $tag = 'CREATE INDEX' }
        elseif ($t -match '^ALTER TABLE\b') { $tag = 'ALTER TABLE' }
        elseif ($t -match '^CREATE SEQUENCE\b') { $tag = 'CREATE SEQUENCE' }
        elseif ($t -match '^ALTER SEQUENCE\b') { $tag = 'ALTER SEQUENCE' }
        if (-not $tag) { continue }
        if (-not $totals.ContainsKey($tag)) { $totals[$tag] = 0 }
        $totals[$tag]++
    }
    return $totals
}

function Write-SchemaProgress([hashtable] $Totals, [string] $SqlPath, [string] $PsqlExe) {
    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = $PsqlExe
    $psi.Arguments = "-U postgres -d steakos_prod -v ON_ERROR_STOP=1 -f `"$SqlPath`""
    $psi.UseShellExecute = $false
    $psi.RedirectStandardOutput = $true
    $psi.RedirectStandardError = $true
    $psi.CreateNoWindow = $true
    $proc = New-Object System.Diagnostics.Process
    $proc.StartInfo = $psi
    try {
        [void] $proc.Start()
        $errTask = $proc.StandardError.ReadToEndAsync()
        $done = @{}
        $last = $null
        while (($line = $proc.StandardOutput.ReadLine()) -ne $null) {
            $tag = $null
            if ($line -match '^(CREATE TABLE|ALTER TABLE|CREATE INDEX|CREATE SEQUENCE|ALTER SEQUENCE)$') {
                $tag = $Matches[1]
            }
            if ($tag) {
                if (-not $done.ContainsKey($tag)) { $done[$tag] = 0 }
                $done[$tag]++
                $total = 0
                if ($Totals.ContainsKey($tag)) { $total = [int] $Totals[$tag] }
                if ($done[$tag] -gt $total) { $total = $done[$tag] }
                if ($last -and $last -ne $tag) { Write-Host '' }
                Write-Host -NoNewline ("`r{0} {1}/{2}   " -f $tag, $done[$tag], $total)
                $last = $tag
            } else {
                if ($last) { Write-Host ''; $last = $null }
                if ($line) { Write-Host $line }
            }
        }
        if ($last) { Write-Host '' }
        $proc.WaitForExit()
        $errText = ''
        try { $errText = $errTask.GetAwaiter().GetResult() } catch { $errText = '' }
        if ($errText) { $errText = $errText.Trim() }
        if ($proc.ExitCode -ne 0) {
            if ($errText) { Write-Host $errText }
            return $proc.ExitCode
        }
        return 0
    } finally {
        if (-not $proc.HasExited) { try { $proc.Kill() } catch {} }
        $proc.Dispose()
    }
}

function Test-IsAdmin {
    $id = [Security.Principal.WindowsIdentity]::GetCurrent()
    $p = New-Object Security.Principal.WindowsPrincipal($id)
    return $p.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
}

function Get-JavaMajor {
    # java -version writes to stderr. Under ErrorActionPreference=Stop that
    # becomes a terminating error and looks like "Java not found" (major 0).
    $old = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $out = & cmd.exe /d /c "java -version 2>&1"
        $line = @($out) | Select-Object -First 1 | Out-String
        if ($line -match 'version "1\.(\d+)') { return [int]$Matches[1] }
        if ($line -match 'version "(\d+)') { return [int]$Matches[1] }
    } catch { }
    finally {
        $ErrorActionPreference = $old
    }
    return 0
}

function Test-NeedJava21 {
    if (-not (Get-Command java -ErrorAction SilentlyContinue)) { return $true }
    return ((Get-JavaMajor) -lt 21)
}

function Test-PostgresReady {
    try {
        $tcp = New-Object System.Net.Sockets.TcpClient
        $iar = $tcp.BeginConnect('127.0.0.1', 5432, $null, $null)
        $ok = $iar.AsyncWaitHandle.WaitOne(800)
        if ($ok -and $tcp.Connected) { $tcp.Close(); return $true }
        $tcp.Close()
    } catch { }
    return $false
}

function Add-PostgresBinToPath {
    $roots = @(
        "${env:ProgramFiles}\PostgreSQL",
        "${env:ProgramFiles(x86)}\PostgreSQL"
    )
    foreach ($root in $roots) {
        if (-not (Test-Path $root)) { continue }
        $pgBin = Get-ChildItem -Path $root -Filter psql.exe -Recurse -ErrorAction SilentlyContinue |
            Sort-Object FullName -Descending |
            Select-Object -First 1
        if ($pgBin) {
            $env:Path = "$($pgBin.DirectoryName);$env:Path"
            return $pgBin.FullName
        }
    }
    return $null
}

function Confirm-Step([string] $Prompt) {
    if ($Yes) { return $true }
    $ans = Read-Host "$Prompt [y/N]"
    return ($ans -eq 'y' -or $ans -eq 'Y' -or $ans -eq 'yes')
}

function Install-Java21 {
    Write-Info 'Installing Eclipse Temurin JDK 21 (winget)'
    if (-not (Get-Command winget -ErrorAction SilentlyContinue)) {
        Die 'winget not found. Install Temurin 21 from https://adoptium.net and re-open PowerShell, or install App Installer.'
    }
    $old = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    & winget install -e --id EclipseAdoptium.Temurin.21.JDK --source winget --accept-package-agreements --accept-source-agreements
    $code = $LASTEXITCODE
    $ErrorActionPreference = $old
    if ($code -ne 0) {
        Die "winget could not install Temurin 21 (exit $code). The Microsoft Store source often fails certificate checks. Retry with: winget install -e --id EclipseAdoptium.Temurin.21.JDK --source winget"
    }
    # Refresh PATH for current session (common Adoptium location)
    $candidates = @(
        "${env:ProgramFiles}\Eclipse Adoptium\jdk-21*\bin",
        "${env:ProgramFiles}\Microsoft\jdk-21*\bin"
    )
    foreach ($pat in $candidates) {
        $hit = Get-Item $pat -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($hit) {
            $env:Path = "$($hit.FullName);$env:Path"
            break
        }
    }
}

function Install-Postgres16 {
    Write-Info 'Installing PostgreSQL 16 (winget)'
    if (-not (Get-Command winget -ErrorAction SilentlyContinue)) {
        Die 'winget not found. Install PostgreSQL 16 from https://www.postgresql.org/download/windows/ then re-run.'
    }
    $ids = @(
        'PostgreSQL.PostgreSQL.16',
        'PostgreSQL.PostgreSQL'
    )
    $ok = $false
    foreach ($id in $ids) {
        try {
            $old = $ErrorActionPreference
            $ErrorActionPreference = 'Continue'
            & winget install -e --id $id --source winget --accept-package-agreements --accept-source-agreements
            $code = $LASTEXITCODE
            $ErrorActionPreference = $old
            if ($code -eq 0) {
                $ok = $true
                break
            }
            Write-Info "winget id $id failed (exit $code); trying next"
        } catch {
            Write-Info "winget id $id failed; trying next"
        }
    }
    if (-not $ok) {
        Die 'Could not install PostgreSQL via winget. Use the EDB installer, then re-run with -SkipDeps after PATH includes psql.'
    }
    # Try start service
    Get-Service -Name '*postgresql*' -ErrorAction SilentlyContinue | ForEach-Object {
        if ($_.Status -ne 'Running') {
            try { Start-Service $_.Name } catch { }
        }
    }
    $pgBin = Get-ChildItem "${env:ProgramFiles}\PostgreSQL\*\bin\psql.exe" -ErrorAction SilentlyContinue |
        Sort-Object FullName -Descending | Select-Object -First 1
    if ($pgBin) {
        $env:Path = "$($pgBin.DirectoryName);$env:Path"
    }
}

function Get-Sha256Text([string] $Value) {
    $bytes = [Text.Encoding]::UTF8.GetBytes([string]$Value)
    $hash = [Security.Cryptography.SHA256]::Create().ComputeHash($bytes)
    return ([BitConverter]::ToString($hash) -replace '-', '').ToLower()
}

function New-HexSecret([int] $ByteCount) {
    $buf = New-Object byte[] $ByteCount
    [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($buf)
    return ([BitConverter]::ToString($buf) -replace '-', '').ToLower()
}

function Read-EnvValue([string] $Text, [string] $Key) {
    foreach ($line in ($Text -split "`n")) {
        if ($line -match "^\s*$([regex]::Escape($Key))\s*=\s*(.*)$") {
            return $Matches[1].Trim().Trim('"').Trim("'")
        }
    }
    return ''
}

function Set-EnvValue([string] $Text, [string] $Key, [string] $Value) {
    $pattern = "(?m)^\s*$([regex]::Escape($Key))\s*=.*$"
    if ($Text -match $pattern) {
        return [regex]::Replace($Text, $pattern, "$Key=$Value")
    }
    return ($Text.TrimEnd() + "`r`n$Key=$Value`r`n")
}

function Test-SecretNeedsReplace([string] $Value, [int] $Min, [string] $KnownHash) {
    if ([string]::IsNullOrEmpty($Value)) { return $true }
    if ($Value.Length -lt $Min) { return $true }
    return ((Get-Sha256Text $Value) -eq $KnownHash)
}

function Ensure-RuntimeSecrets {
    $dir = Join-Path $Prefix 'config'
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
    New-Item -ItemType Directory -Force -Path (Join-Path $Prefix 'run') | Out-Null
    $file = Join-Path $dir 'steakos.env'
    if (-not (Test-Path $file)) {
        $example = Join-Path $dir 'steakos.env.example'
        if (Test-Path $example) { Copy-Item $example $file }
        else { Set-Content -Path $file -Value "GRAILS_ENV=production`r`nSERVER_PORT=9090`r`n" -Encoding ascii }
    }
    $text = [IO.File]::ReadAllText($file)
    $script:DbPass = Read-EnvValue $text 'STEAKOS_DB_PASSWORD'
    if (Test-SecretNeedsReplace $script:DbPass 32 'f8078ea87fb022c6724aecefd65423c221e629ee6f1a69de6e27c2208049aeb9') {
        $script:DbPass = New-HexSecret 32
        $text = Set-EnvValue $text 'STEAKOS_DB_PASSWORD' $script:DbPass
    }
    $enc = Read-EnvValue $text 'STEAKOS_FIELD_ENCRYPTION_PASSWORD'
    if (Test-SecretNeedsReplace $enc 32 '62b2d6d03a6df1609aceee67dc1a9ce456c17c83d2d4c5961271886647fe36d4') {
        $text = Set-EnvValue $text 'STEAKOS_FIELD_ENCRYPTION_PASSWORD' (New-HexSecret 32)
    }
    $salt = Read-EnvValue $text 'STEAKOS_FIELD_ENCRYPTION_SALT'
    $saltWeak = [string]::IsNullOrEmpty($salt) -or ($salt -notmatch '^[0-9a-fA-F]{32,}$') -or ((Get-Sha256Text $salt) -eq 'b82efc46c073d9d8f6dfd0ad738a7074df7789847dd8f041c62e96000323260c')
    if ($saltWeak) {
        $text = Set-EnvValue $text 'STEAKOS_FIELD_ENCRYPTION_SALT' (New-HexSecret 16)
    }
    $remember = Read-EnvValue $text 'STEAKOS_REMEMBER_ME_KEY'
    if (Test-SecretNeedsReplace $remember 32 '177e00b4f084d9f0f680928f7b0f3cc882dccaaf41f95f54c1f7f678272d45b8') {
        $text = Set-EnvValue $text 'STEAKOS_REMEMBER_ME_KEY' (New-HexSecret 32)
    }
    [IO.File]::WriteAllText($file, $text)
    Write-Info "Runtime secrets are in $file"
    Write-Info "After the first start, the setup token file is $(Join-Path $Prefix 'run\setup-token')"
}

function Invoke-DbSetup([string] $SqlPath) {
    if (-not (Test-Path $SqlPath)) { Die "DB setup SQL missing: $SqlPath" }
    if (-not $script:DbPass) { Die 'Database password was not generated. Refusing to create the role.' }
    Write-Info 'Creating steakOS databases (role + steakos_*)'
    $found = Add-PostgresBinToPath
    $psql = Get-Command psql -ErrorAction SilentlyContinue
    if (-not $psql) {
        if ($found) { Write-Warning "psql found at $found but could not be invoked" }
        else { Write-Warning 'psql not on PATH - run db\setup-postgresql.sql as postgres superuser manually' }
        return
    }
    $env:PGPASSWORD = if ($env:PGPASSWORD) { $env:PGPASSWORD } else { 'postgres' }
    # Quiet stdout: the role statement contains the password. Errors still surface.
    & psql -U postgres -q -v ON_ERROR_STOP=1 -v "dbpass=$($script:DbPass)" -d postgres -f $SqlPath > $null
    if ($LASTEXITCODE -ne 0) { Die 'Database setup failed.' }
    foreach ($db in @('steakos_dev', 'steakos_test', 'steakos_prod')) {
        & psql -U postgres -d $db -v ON_ERROR_STOP=1 -c 'GRANT ALL ON SCHEMA public TO steakos; ALTER SCHEMA public OWNER TO steakos;' 2>$null
    }
}

# --- deps ---------------------------------------------------------------------
Write-Info "Windows bootstrap -> prefix $Prefix"

$needJava = Test-NeedJava21
$needPg = -not (Test-PostgresReady)
$needElev = ($needJava -or $needPg) -and (-not $SkipDeps)

if ($needElev -and -not (Test-IsAdmin)) {
    Die 'Administrator PowerShell required to install Java/PostgreSQL. Re-run elevated, or install deps manually and use -SkipDeps.'
}

if (-not $SkipDeps) {
    if ($needJava) { Install-Java21 } else { Write-Info "Java $(Get-JavaMajor)+ on PATH - skipping JDK install" }
    if ($needPg) { Install-Postgres16 } else { Write-Info 'PostgreSQL responding on 5432 - skipping install' }
} else {
    Write-Info 'Skipping dependency install (-SkipDeps)'
}

if (-not (Get-Command java -ErrorAction SilentlyContinue)) { Die 'java not found after install - open a new PowerShell and re-run' }
if ((Get-JavaMajor) -lt 21) { Die "Java 21+ required (found $(Get-JavaMajor))" }

# --- package installer --------------------------------------------------------
# iex (one-liner) has no script path. A saved file on Windows PowerShell 5.1
# also needs ExecutionPolicy Bypass. Always run install.ps1 as a file.
$here = $PSScriptRoot
if (-not $here) {
    try { $here = Split-Path -Parent $MyInvocation.MyCommand.Path } catch { $here = $null }
}
$installer = $null
if ($here) {
    $candidate = Join-Path $here 'install.ps1'
    if (Test-Path $candidate) { $installer = $candidate }
}
if (-not $installer) {
    Write-Info "Fetching install.ps1 from $RawBase"
    $installer = Join-Path $env:TEMP 'steakos-install.ps1'
    Invoke-WebRequest -UseBasicParsing "$RawBase/scripts/install/install.ps1" -OutFile $installer
}

$env:STEAKOS_REQUIRE_CHECKSUM = '1'
$env:GRAILS_ENV = 'production'
$psArgs = @('-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', $installer, '-Prefix', $Prefix, '-NoStart')
if ($OfflineZip) {
    $psArgs += @('-OfflineZip', $OfflineZip)
} else {
    $resolved = Resolve-ReleaseBase
    Write-Info "Release package host: $resolved"
    $psArgs += @('-BaseUrl', $resolved)
}
if ($Version) { $psArgs += @('-Version', $Version) }

Write-Info 'Installing steakOS package (production)'
& powershell.exe @psArgs
if ($LASTEXITCODE -ne 0) {
    Die "Package install failed (exit $LASTEXITCODE). Not applying a schema to a half-installed tree."
}

Ensure-RuntimeSecrets
$sql = Join-Path $Prefix 'db\setup-postgresql.sql'
if (-not $NoDb) {
    try { Invoke-DbSetup $sql } catch { Die $_.Exception.Message }
}

# PDR-036 / ADR-058: do not start production until the schema pack for this jar is applied.
$schemaDir = Join-Path $Prefix 'db\schema'
$schema = $null
if (Test-Path $schemaDir) {
    $schema = Get-ChildItem -Path $schemaDir -Filter 'steakOS-*.sql' -ErrorAction SilentlyContinue |
        Sort-Object Name -Descending | Select-Object -First 1
}
if (-not $schema) {
    Die 'Production database has no steakOS schema pack in this package. Re-run the installer when the release includes db/schema. Do not switch to development.'
}
Add-PostgresBinToPath | Out-Null
$psqlCmd = Get-Command psql -ErrorAction SilentlyContinue
if (-not $psqlCmd) {
    Die 'psql not found. Cannot apply the production schema pack. Do not switch to development.'
}
$env:PGPASSWORD = if ($env:PGPASSWORD) { $env:PGPASSWORD } else { 'postgres' }
$marked = & psql -U postgres -d steakos_prod -tAc "SELECT to_regclass('public.schema_pack')" 2>$null
if ($marked -and $marked.Trim() -eq 'schema_pack') {
    Write-Info 'schema_pack already present - not reapplying schema'
} else {
    Write-Info "Applying production schema $($schema.Name)"
    $schemaExit = Write-SchemaProgress (Get-SchemaStatementTotals $schema.FullName) $schema.FullName $psqlCmd.Source
    if ($schemaExit -ne 0) { Die 'Schema pack failed. Do not switch to development.' }
}
# Schema SQL is applied as postgres, so tables are owned by postgres.
# The app logs in as steakos and otherwise gets "permission denied for table".
Write-Info 'Granting steakos access to steakos_prod tables'
$grantSql = @'
GRANT USAGE, CREATE ON SCHEMA public TO steakos;
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO steakos;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO steakos;
ALTER DEFAULT PRIVILEGES FOR ROLE postgres IN SCHEMA public GRANT ALL ON TABLES TO steakos;
ALTER DEFAULT PRIVILEGES FOR ROLE postgres IN SCHEMA public GRANT ALL ON SEQUENCES TO steakos;
'@
& psql -U postgres -d steakos_prod -v ON_ERROR_STOP=1 -c $grantSql
if ($LASTEXITCODE -ne 0) { Die 'Could not grant steakos access to steakos_prod. Do not switch to development.' }

# The 0.2.6 schema pack has no last_totp_step. Production does not alter tables.
# The admin password step is the first query that reads "user", so a missing
# column comes back as "could not extract ResultSet". Run the repair from a
# file: PowerShell strips quotes passed to psql with -c, and user is reserved.
Write-Info 'Applying production schema repair'
$repair = Join-Path $env:TEMP 'steakos-prod-schema-repair.sql'
@'
ALTER TABLE "user" ADD COLUMN IF NOT EXISTS last_totp_step bigint;
ALTER TABLE "user" DROP COLUMN IF EXISTS nsec;
CREATE TABLE IF NOT EXISTS webhook_delivery (
    id bigserial PRIMARY KEY,
    version bigint NOT NULL DEFAULT 0,
    delivery_id varchar(200) NOT NULL UNIQUE
);
ALTER TABLE bill_of_materials ADD COLUMN IF NOT EXISTS bom_stage varchar(16) NOT NULL DEFAULT 'PBOM';
ALTER TABLE bill_of_materials ADD COLUMN IF NOT EXISTS structure_level integer NOT NULL DEFAULT 1;
ALTER TABLE bill_of_materials ADD COLUMN IF NOT EXISTS parent_bom_id bigint;
ALTER TABLE bill_of_materials DROP CONSTRAINT IF EXISTS bill_of_materials_stage_chk;
ALTER TABLE bill_of_materials
    ADD CONSTRAINT bill_of_materials_stage_chk
    CHECK (bom_stage IN ('PBOM', 'IBOM', 'SBOM'));
ALTER TABLE bill_of_materials DROP CONSTRAINT IF EXISTS bill_of_materials_level_chk;
ALTER TABLE bill_of_materials
    ADD CONSTRAINT bill_of_materials_level_chk
    CHECK (structure_level >= 1 AND structure_level <= 12);
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'bill_of_materials_parent_fk'
    ) THEN
        ALTER TABLE bill_of_materials
            ADD CONSTRAINT bill_of_materials_parent_fk
            FOREIGN KEY (parent_bom_id) REFERENCES bill_of_materials (id);
    END IF;
END $$;
CREATE INDEX IF NOT EXISTS bill_of_materials_parent_idx ON bill_of_materials (parent_bom_id);
CREATE INDEX IF NOT EXISTS bill_of_materials_stage_idx ON bill_of_materials (npub_owner, bom_stage);
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO steakos;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO steakos;
'@ | Set-Content -Path $repair -Encoding ascii
& psql -U postgres -d steakos_prod -v ON_ERROR_STOP=1 -f $repair
$repairExit = $LASTEXITCODE
Remove-Item $repair -ErrorAction SilentlyContinue
if ($repairExit -ne 0) { Die 'Schema repair failed. Do not switch to development.' }

$envFile = Join-Path $Prefix 'config\steakos.env'
if (Test-Path $envFile) {
    $rawEnv = [IO.File]::ReadAllText($envFile)
    if ($rawEnv -match '(?m)^\s*GRAILS_ENV\s*=') {
        $rawEnv = [regex]::Replace($rawEnv, '(?m)^\s*GRAILS_ENV\s*=.*$', 'GRAILS_ENV=production')
    } else {
        $rawEnv += "`r`nGRAILS_ENV=production`r`n"
    }
    [IO.File]::WriteAllText($envFile, $rawEnv)
}
$env:GRAILS_ENV = 'production'

$port = '9090'
if (Test-Path $envFile) {
    foreach ($line in Get-Content $envFile) {
        if ($line -match '^\s*SERVER_PORT\s*=\s*(\d+)') { $port = $Matches[1] }
    }
}

function Start-SteakosPanel {
    $panel = Join-Path $Prefix 'bin\steakos-panel.ps1'
    if (-not (Test-Path $panel)) {
        $raw = 'https://raw.githubusercontent.com/steakOS/steakOS/main/scripts/install/runtime/steakos-panel.ps1'
        try {
            New-Item -ItemType Directory -Force -Path (Join-Path $Prefix 'bin') | Out-Null
            Invoke-WebRequest -Uri $raw -OutFile $panel -UseBasicParsing
        } catch {
            Write-Warning "Could not fetch the power panel: $($_.Exception.Message)"
            return
        }
    }
    Write-Info 'Opening the steakOS power panel (stays up when the app is off)'
    Start-Process -FilePath 'powershell.exe' -ArgumentList @(
        '-NoProfile', '-ExecutionPolicy', 'Bypass', '-WindowStyle', 'Hidden', '-File', $panel
    ) -WindowStyle Hidden
    $desktop = [Environment]::GetFolderPath('Desktop')
    if ($desktop) {
        $lnk = Join-Path $desktop 'steakOS.lnk'
        $shell = New-Object -ComObject WScript.Shell
        $sc = $shell.CreateShortcut($lnk)
        $sc.TargetPath = 'powershell.exe'
        $sc.Arguments = "-NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File `"$panel`""
        $sc.WorkingDirectory = $Prefix
        $sc.Description = 'steakOS power panel'
        $sc.Save()
    }
}

Start-SteakosPanel

$started = $false
if (-not $NoStart) {
    $ctl = Join-Path $Prefix 'bin\steakos.ps1'
    if (Test-Path $ctl) {
        Write-Info 'Starting steakOS (production)'
        # Restricted execution policy blocks "& .\steakos.ps1" even when this
        # bootstrap was started with irm | iex. A child powershell -File Bypass
        # is the same pattern used for install.ps1.
        & powershell.exe -NoProfile -ExecutionPolicy Bypass -File $ctl start
        if ($LASTEXITCODE -eq 0) { $started = $true }
        else { Write-Warning "start failed - see logs under $Prefix\logs" }
    } else {
        Write-Warning "control script missing: $ctl"
    }
}

function Test-SteakosHttp([string]$Url) {
    try {
        $req = [System.Net.HttpWebRequest]::Create($Url)
        $req.Method = 'GET'
        $req.Timeout = 4000
        $req.AllowAutoRedirect = $true
        $resp = $req.GetResponse()
        $code = [int]$resp.StatusCode
        $resp.Close()
        return $code
    } catch [System.Net.WebException] {
        $resp = $_.Exception.Response
        if ($resp) {
            $code = [int]$resp.StatusCode
            $resp.Close()
            return $code
        }
        return 0
    } catch {
        return 0
    }
}

$openUrl = $null
if ($started) {
    $logFile = Join-Path $Prefix 'logs\steakos.log'
    $errFile = Join-Path $Prefix 'logs\steakos.err.log'
    $readyUrl = "http://127.0.0.1:${port}/login/auth"
    Write-Info "Waiting until Grails answers on port $port (up to 4 minutes)"
    $deadline = (Get-Date).AddMinutes(4)
    $ready = $false
    while ((Get-Date) -lt $deadline) {
        if (Test-Path $errFile) {
            $errTail = Get-Content $errFile -Tail 30 -ErrorAction SilentlyContinue | Out-String
            if ($errTail -match 'Application run failed') {
                Write-Warning 'Grails exited during startup. Last lines of steakos.err.log:'
                Write-Host $errTail
                $started = $false
                break
            }
        }
        $code = Test-SteakosHttp $readyUrl
        if ($code -ge 200 -and $code -lt 400) {
            $ready = $true
            break
        }
        if ((Test-Path $logFile) -and ((Get-Content $logFile -Tail 8 -ErrorAction SilentlyContinue | Out-String) -match 'Grails application running')) {
            # Log says up, but the port may still be a moment behind. One more HTTP try next loop.
        }
        Start-Sleep -Seconds 3
    }
    if ($ready) {
        $tourUrl = "http://127.0.0.1:${port}/tour/index.html"
        $tourCode = Test-SteakosHttp $tourUrl
        if ($tourCode -eq 200) {
            $openUrl = $tourUrl
        } else {
            # This jar's Grails catch-all 404s /tour. Login is the page that works.
            $openUrl = $readyUrl
            Write-Info 'Tour page is not served by this build. Opening the login page instead.'
        }
        Write-Info "Opening $openUrl"
        Start-Process $openUrl
    } else {
        Write-Warning "Grails did not answer on port $port within 4 minutes. See $errFile"
    }
}

Write-Host ''
if ($started -and $openUrl) {
    Write-Host 'steakOS is up.'
    Write-Host "Opened $openUrl"
    Write-Host ''
    Write-Host "  http://127.0.0.1:${port}/login/auth"
    Write-Host "  http://127.0.0.1:${port}/tour/index.html"
    Write-Host ''
    Write-Host 'Use 127.0.0.1 if localhost refuses. Admin and CEO passwords are set in the wizard, not in this download.'
    Write-Host ''
    Write-Host 'Setup complete. Enter EXIT to close this powershell window.'
} elseif ($NoStart) {
    Write-Host "Package installed under $Prefix (not started; -NoStart)."
    Write-Host "When ready: powershell -NoProfile -ExecutionPolicy Bypass -File `"$Prefix\bin\steakos.ps1`" start"
    Write-Host "Then open http://127.0.0.1:${port}/login/auth (tour: http://127.0.0.1:${port}/tour/index.html when this build serves it)"
    Write-Host ''
    Write-Host 'Setup complete. Enter EXIT to close this powershell window.'
} else {
    Write-Host 'Install finished but steakOS did not start.'
    Write-Host "Fix the error under $Prefix\logs, then: powershell -NoProfile -ExecutionPolicy Bypass -File `"$Prefix\bin\steakos.ps1`" start"
}