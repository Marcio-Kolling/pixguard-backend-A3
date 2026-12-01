# Requer PowerShell 7 e MySQL local. Cria um schema novo de teste, sem copiar dados.
# O schema fica disponível para inspeção depois do teste; não há remoção automática.
param([string]$MySqlExe = 'C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe')
$ErrorActionPreference = 'Stop'
$backendRoot = Split-Path -Parent $PSScriptRoot
$settings = @{}
Get-Content -LiteralPath (Join-Path $backendRoot 'src/main/resources/application.properties') | ForEach-Object {
    if ($_ -match '^spring\.datasource\.(url|username|password)=(.*)$') { $settings[$matches[1]] = $matches[2].Trim() }
}
foreach ($key in @('url','username','password')) {
    if ($settings[$key] -match '^\$\{([^}:]+)(?::(.*))?\}$') {
        $value = [Environment]::GetEnvironmentVariable($matches[1])
        if ([string]::IsNullOrEmpty($value)) { $value = $matches[2] }
        if ([string]::IsNullOrEmpty($value)) { throw "Variável de configuração ausente: $key" }
        $settings[$key] = $value
    }
}
if ($settings.url -notmatch '^jdbc:mysql://localhost:3306/pixguard(?:\?|$)') { throw 'Este script exige o banco local pixguard em localhost:3306.' }
function Invoke-MySql([string]$Sql) {
    $info = [Diagnostics.ProcessStartInfo]::new()
    $info.FileName = $MySqlExe
    $info.UseShellExecute = $false
    $info.CreateNoWindow = $true
    $info.RedirectStandardInput = $true
    $info.RedirectStandardOutput = $true
    $info.RedirectStandardError = $true
    foreach ($argument in @('--no-defaults','--protocol=TCP','--host=localhost','--port=3306','--connect-timeout=5',
        '--default-character-set=utf8mb4','--batch','--raw','--skip-column-names',('--user=' + $settings.username),'--database=pixguard')) {
        $info.ArgumentList.Add($argument)
    }
    $info.Environment['MYSQL_PWD'] = $settings.password
    $process = [Diagnostics.Process]::Start($info)
    $process.StandardInput.WriteLine($Sql)
    $process.StandardInput.Close()
    $stdout = $process.StandardOutput.ReadToEndAsync()
    $stderr = $process.StandardError.ReadToEndAsync()
    $process.WaitForExit()
    if ($process.ExitCode -ne 0) { throw ('Falha MySQL: ' + $stderr.Result) }
    return $stdout.Result.Trim()
}
$tables = @('usuarios','tipos_golpe','tipo_golpe_sinais','tipo_golpe_orientacoes','ocorrencias',
    'perguntas_risco','analises_risco','respostas_risco','analise_risco_orientacoes')
$definitions = foreach ($table in $tables) {
    $definition = Invoke-MySql "SHOW CREATE TABLE $table;"
    $definition.Substring($definition.IndexOf("`t") + 1) + ';'
}
$checksumSql = 'CHECKSUM TABLE ' + ($tables -join ', ') + ';'
$before = Invoke-MySql $checksumSql
$testSchema = 'pixguard_crud_test_' + [Guid]::NewGuid().ToString('N')
if ($testSchema -notmatch '^pixguard_crud_test_[a-f0-9]{32}$') { throw 'Nome de schema de teste inválido.' }
$previousUrl = $env:PIXGUARD_CRUD_TEST_URL
try {
    Invoke-MySql "CREATE DATABASE $testSchema CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;" | Out-Null
    Invoke-MySql ("USE $testSchema;`n" + ($definitions -join "`n")) | Out-Null
    $env:PIXGUARD_CRUD_TEST_URL = "jdbc:mysql://localhost:3306/${testSchema}?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true"
    Write-Host "Executando CRUD no schema isolado $testSchema."
    Push-Location $backendRoot
    try {
        & .\mvnw.cmd -B -ntp '-Dtest=CrudIntegrationTests' '-Dspring.jpa.show-sql=false' '-Dlogging.level.root=ERROR' test
        $testExitCode = $LASTEXITCODE
    } finally { Pop-Location }
    if ($testExitCode -ne 0) { throw 'A suíte CRUD falhou. Consulte target/surefire-reports.' }
} finally {
    $env:PIXGUARD_CRUD_TEST_URL = $previousUrl
    $after = Invoke-MySql $checksumSql
    if ($before -ne $after) { throw 'O conteúdo do banco pixguard mudou durante a execução. Verifique atividades concorrentes.' }
    Write-Host 'Confirmado: o conteúdo das nove tabelas originais permanece igual.'
    Write-Host "Schema de testes preservado para inspeção: $testSchema"
}
