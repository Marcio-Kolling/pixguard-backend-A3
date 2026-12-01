# Demonstra o CRUD pela API. Cria uma conta e uma ocorrência temporárias e remove ambas ao final.
param([string]$BaseUrl = 'http://localhost:8081')
$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')
$session = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$csrfHeaders = @{}
$accountId = $null
$occurrenceId = $null
$email = 'crud-' + [Guid]::NewGuid().ToString('N') + '@example.test'
$password = [Guid]::NewGuid().ToString('N') + '-Teste!'
function Update-Csrf {
    $token = Invoke-RestMethod -Uri "$BaseUrl/api/auth/csrf" -WebSession $session
    $script:csrfHeaders = @{ $token.headerName = $token.token }
}
function Invoke-Api([string]$Method, [string]$Path, $Body = $null) {
    $parameters = @{ Uri = "$BaseUrl$Path"; Method = $Method; WebSession = $session; Headers = $csrfHeaders }
    if ($null -ne $Body) {
        $parameters.ContentType = 'application/json; charset=utf-8'
        $parameters.Body = [Text.Encoding]::UTF8.GetBytes(($Body | ConvertTo-Json -Depth 10))
    }
    Invoke-RestMethod @parameters
}
function Connect-TestAccount {
    Update-Csrf
    Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/auth/login" -WebSession $session -Headers $csrfHeaders `
        -ContentType 'application/x-www-form-urlencoded' -Body @{ email = $email; senha = $password } | Out-Null
    Update-Csrf
}
try {
    Write-Host '1. Verificando a API e escolhendo um tipo de golpe ativo...'
    $health = Invoke-Api Get '/api/public/health'
    if ($health.status -ne 'healthy') { throw 'A API não retornou healthy.' }
    $catalog = Invoke-Api Get '/api/tipos-golpe?size=1'
    if (@($catalog.content).Count -eq 0) { throw 'Cadastre um tipo de golpe ativo antes deste teste.' }
    $scamTypeId = $catalog.content[0].id
    Update-Csrf
    $account = Invoke-Api Post '/api/usuarios' @{ nome = 'Teste temporário de CRUD'; email = $email; senha = $password }
    $accountId = $account.id
    Connect-TestAccount
    Write-Host "2. Cadastro e login concluídos. Conta temporária: $accountId"
    $occurrenceInput = @{ tipoGolpeId = $scamTypeId; descricao = 'Registro temporário para verificar o CRUD do PixGuard.';
        valor = 125.50; data = (Get-Date).ToString('yyyy-MM-dd'); status = 'EM_ANALISE' }
    $createdOccurrence = Invoke-Api Post '/api/ocorrencias' $occurrenceInput
    $occurrenceId = $createdOccurrence.id
    Write-Host "3. POST: ocorrência $occurrenceId criada."
    $consulted = Invoke-Api Get "/api/ocorrencias/$occurrenceId"
    if ($consulted.id -ne $occurrenceId) { throw 'A consulta não retornou a ocorrência criada.' }
    Write-Host '4. GET: ocorrência consultada.'
    $occurrenceInput.status = 'CONCLUIDA'
    $occurrenceInput.valor = 99.99
    Invoke-Api Put "/api/ocorrencias/$occurrenceId" $occurrenceInput | Out-Null
    $updated = Invoke-Api Get "/api/ocorrencias/$occurrenceId"
    if ($updated.status -ne 'CONCLUIDA' -or $updated.valor -ne 99.99) { throw 'A atualização não persistiu como esperado.' }
    Write-Host '5. PUT: status CONCLUIDA e valor 99,99 confirmados por nova consulta.'
    Invoke-Api Delete "/api/ocorrencias/$occurrenceId" | Out-Null
    $occurrenceId = $null
    $remaining = Invoke-Api Get '/api/ocorrencias'
    if ($remaining.totalElements -ne 0) { throw 'A ocorrência ainda aparece na listagem.' }
    Write-Host '6. DELETE: exclusão confirmada pela listagem vazia.'
} finally {
    if ($null -ne $accountId) {
        try {
            Connect-TestAccount
            if ($null -ne $occurrenceId) { Invoke-Api Delete "/api/ocorrencias/$occurrenceId" | Out-Null }
            Invoke-Api Delete "/api/usuarios/$accountId" @{ senha = $password } | Out-Null
            Write-Host 'Conta temporária excluída. Teste finalizado.'
        } catch {
            Write-Warning "Não foi possível concluir a limpeza da conta temporária $accountId ($email). Verifique a API."
        }
    }
    $password = $null
}
