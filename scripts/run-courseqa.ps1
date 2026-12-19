param(
    [switch]$NoBrowser
)

$ErrorActionPreference = 'Stop'

function Write-Step {
    param([string]$Message)
    Write-Host "==> $Message" -ForegroundColor Cyan
}

function Write-Warn {
    param([string]$Message)
    Write-Host "[WARN] $Message" -ForegroundColor Yellow
}

function Write-Fail {
    param([string]$Message)
    Write-Host "[ERROR] $Message" -ForegroundColor Red
}

function Test-LocalPort {
    param([int]$Port)
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $async = $client.BeginConnect('127.0.0.1', $Port, $null, $null)
        if (-not $async.AsyncWaitHandle.WaitOne(300, $false)) {
            return $false
        }
        $client.EndConnect($async)
        return $true
    } catch {
        return $false
    } finally {
        $client.Close()
    }
}

function Wait-ForPort {
    param([int]$Port, [int]$TimeoutSeconds)
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        if (Test-LocalPort $Port) {
            return $true
        }
        Start-Sleep -Milliseconds 500
    }
    return $false
}

function Wait-ForUrl {
    param([string]$Url, [int]$TimeoutSeconds)
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        try {
            $response = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 2
            if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 500) {
                return $true
            }
        } catch {
        }
        Start-Sleep -Milliseconds 1000
    }
    return $false
}

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$rootDir = Split-Path -Parent $scriptDir
$backendDir = Join-Path $rootDir 'backend'
$frontendDir = Join-Path $rootDir 'frontend'

if (-not (Test-Path (Join-Path $backendDir 'pom.xml')) -or
    -not (Test-Path (Join-Path $frontendDir 'package.json'))) {
    Write-Fail "Could not find backend\ and frontend\ next to the scripts folder."
    exit 1
}

$toolsDir = Join-Path $env:USERPROFILE '.courseqa-tools'
$jdkCandidate = Join-Path $toolsDir 'jdk-17'
$jdkHome = $null
if (Test-Path (Join-Path $jdkCandidate 'bin\java.exe')) {
    $jdkHome = $jdkCandidate
} elseif ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
    $jdkHome = $env:JAVA_HOME
}
if (-not $jdkHome) {
    Write-Fail "JDK 17 was not found. Expected it at $jdkCandidate or in JAVA_HOME."
    exit 1
}

$oldEap = $ErrorActionPreference
$ErrorActionPreference = 'Continue'
$javaVersion = (& (Join-Path $jdkHome 'bin\java.exe') -version 2>&1 | Out-String)
$ErrorActionPreference = $oldEap
if ($javaVersion -notmatch 'version "(1[7-9]|[2-9][0-9])') {
    Write-Fail "JDK 17+ is required. Found: $($javaVersion.Trim())"
    exit 1
}
$env:JAVA_HOME = $jdkHome
$env:Path = (Join-Path $jdkHome 'bin') + ';' + $env:Path

$mavenCandidate = Join-Path $toolsDir 'apache-maven-3.9.9'
if (Test-Path (Join-Path $mavenCandidate 'bin\mvn.cmd')) {
    $env:Path = (Join-Path $mavenCandidate 'bin') + ';' + $env:Path
} elseif (-not (Get-Command mvn.cmd -ErrorAction SilentlyContinue)) {
    Write-Fail "Maven was not found. Expected it at $mavenCandidate."
    exit 1
}

if (-not (Get-Command npm.cmd -ErrorAction SilentlyContinue)) {
    Write-Fail "npm was not found. Install Node.js 18+ and reopen the launcher."
    exit 1
}

if (-not $env:DB_USERNAME) { $env:DB_USERNAME = 'root' }
if (-not $env:DB_URL) {
    $env:DB_URL = 'jdbc:mysql://127.0.0.1:3307/course_qa?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=utf8'
}
if (-not $env:JWT_SECRET) {
    $env:JWT_SECRET = 'course-qa-local-development-secret-change-me-2026'
}
if (-not $env:APP_UPLOAD_DIR) { $env:APP_UPLOAD_DIR = 'uploads' }

$usingProjectMysql = ($env:DB_URL -match '(localhost|127\.0\.0\.1):3307/course_qa')

$mysqlExe = $null
$mysqldExe = $null
$mysqlCandidates = @(
    'C:\Program Files\MySQL\MySQL Server 8.0\bin',
    'C:\Program Files\MySQL\MySQL Server 8.4\bin'
)
foreach ($binDir in $mysqlCandidates) {
    if (-not $mysqlExe -and (Test-Path (Join-Path $binDir 'mysql.exe'))) {
        $mysqlExe = Join-Path $binDir 'mysql.exe'
    }
    if (-not $mysqldExe -and (Test-Path (Join-Path $binDir 'mysqld.exe'))) {
        $mysqldExe = Join-Path $binDir 'mysqld.exe'
    }
}
if (-not $mysqlExe) {
    $mysqlCommand = Get-Command mysql.exe -ErrorAction SilentlyContinue
    if ($mysqlCommand) { $mysqlExe = $mysqlCommand.Source }
}
if (-not $mysqldExe) {
    $mysqldCommand = Get-Command mysqld.exe -ErrorAction SilentlyContinue
    if ($mysqldCommand) { $mysqldExe = $mysqldCommand.Source }
}

function Test-DatabaseExists {
    if (-not $mysqlExe) {
        return $true
    }

    if ($env:DB_PASSWORD) {
        $env:MYSQL_PWD = $env:DB_PASSWORD
    } else {
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    }
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $output = & $mysqlExe -u $env:DB_USERNAME --protocol=TCP -h 127.0.0.1 -P 3307 `
            --connect-timeout=3 -N -B -e "SELECT SCHEMA_NAME FROM INFORMATION_SCHEMA.SCHEMATA WHERE SCHEMA_NAME='course_qa'" 2>&1
        $exitCode = $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $previous
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    }

    if ($exitCode -ne 0) {
        $message = (($output | ForEach-Object { $_.ToString() }) -join [Environment]::NewLine).Trim()
        Write-Fail "Could not connect to the project MySQL database on port 3307."
        if ($message) { Write-Host $message -ForegroundColor DarkGray }
        return $false
    }

    $text = (($output | ForEach-Object { $_.ToString() }) -join [Environment]::NewLine).Trim()
    return ($text -match '(?m)^course_qa$')
}

function Import-InitSql {
    $initSql = Join-Path $rootDir 'database\init.sql'
    if (-not (Test-Path $initSql)) {
        return $false
    }

    if ($env:DB_PASSWORD) {
        $env:MYSQL_PWD = $env:DB_PASSWORD
    } else {
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    }
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $command = '"' + $mysqlExe + '" -u ' + $env:DB_USERNAME +
            ' --protocol=TCP -h 127.0.0.1 -P 3307 --default-character-set=utf8mb4 < "' + $initSql + '"'
        & cmd.exe /c $command
        return ($LASTEXITCODE -eq 0)
    } finally {
        $ErrorActionPreference = $previous
        Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    }
}

if ($usingProjectMysql) {
    $projectMysqlData = Join-Path $toolsDir 'mysql-data'
    $projectMysqlLog = Join-Path $toolsDir 'mysql.log'
    $projectMysqlPid = Join-Path $toolsDir 'mysql.pid'

    if (-not (Test-LocalPort 3307)) {
        if (-not $mysqldExe) {
            Write-Fail "mysqld.exe was not found. MySQL 8.0 must be installed on this PC."
            exit 1
        }
        if (-not (Test-Path $projectMysqlData)) {
            Write-Fail "The project MySQL data folder was not found at $projectMysqlData."
            exit 1
        }

        Write-Step "Starting the project MySQL instance on port 3307..."
        $dataArg = '--datadir="' + ($projectMysqlData -replace '\\', '/') + '"'
        $logArg = '--log-error="' + ($projectMysqlLog -replace '\\', '/') + '"'
        $pidArg = '--pid-file="' + ($projectMysqlPid -replace '\\', '/') + '"'
        Start-Process -FilePath $mysqldExe `
            -ArgumentList @('--no-defaults', $dataArg, '--port=3307', '--bind-address=127.0.0.1',
                '--mysqlx=OFF', $logArg, $pidArg) `
            -WorkingDirectory $toolsDir `
            -WindowStyle Hidden | Out-Null

        if (-not (Wait-ForPort 3307 30)) {
            Write-Fail "Project MySQL did not start on port 3307 within 30 seconds."
            if (Test-Path $projectMysqlLog) {
                Get-Content -LiteralPath $projectMysqlLog -Tail 15 | ForEach-Object { Write-Host $_ -ForegroundColor DarkGray }
            }
            exit 1
        }
        Write-Step "Project MySQL is ready."
    }

    $databaseExists = Test-DatabaseExists
    if (-not $databaseExists) {
        if ($mysqlExe) {
            Write-Step "Database 'course_qa' was not found. Loading database\init.sql..."
            if (-not (Import-InitSql)) {
                Write-Fail "Could not load database\init.sql."
                exit 1
            }
            Write-Step "Database initialized."
        }
    }
} else {
    Write-Step "Using the external database configured by DB_URL."
}

if (-not (Test-LocalPort 8080)) {
    Write-Step "Starting backend on http://localhost:8080 ..."
    Start-Process -FilePath 'cmd.exe' `
        -ArgumentList '/k', 'title CourseQA Backend && mvn spring-boot:run' `
        -WorkingDirectory $backendDir | Out-Null
} else {
    Write-Warn "Port 8080 is already in use. Checking for an existing backend..."
}

if (-not (Wait-ForUrl 'http://localhost:8080/api/health' 90)) {
    Write-Fail "The backend did not start within 90 seconds. Read the error in the 'CourseQA Backend' window."
    exit 1
}
Write-Step "Backend is ready."

if (-not (Test-Path (Join-Path $frontendDir 'node_modules'))) {
    Write-Step "Installing frontend dependencies (first run)..."
    Push-Location $frontendDir
    try {
        & npm.cmd install
        if ($LASTEXITCODE -ne 0) {
            throw "npm install failed."
        }
    } finally {
        Pop-Location
    }
}

if (-not (Test-LocalPort 5173)) {
    Write-Step "Starting frontend on http://localhost:5173 ..."
    Start-Process -FilePath 'cmd.exe' `
        -ArgumentList '/k', 'title CourseQA Frontend && npm run dev' `
        -WorkingDirectory $frontendDir | Out-Null
} else {
    Write-Warn "Port 5173 is already in use. Reusing the running frontend..."
}

if (-not (Wait-ForUrl 'http://localhost:5173' 45)) {
    Write-Fail "The frontend did not start within 45 seconds. Check the 'CourseQA Frontend' window."
    exit 1
}

if ($NoBrowser) {
    Write-Step "CourseQA is ready at http://localhost:5173 (browser launch skipped)."
} else {
    Write-Step "Opening http://localhost:5173 in the default browser..."
    Start-Process 'http://localhost:5173'
}

Write-Host ""
Write-Host "CourseQA is running. Close the Backend and Frontend terminal windows to stop it."
exit 0
