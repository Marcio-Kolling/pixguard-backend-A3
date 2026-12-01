# PixGuard Backend

API Java 21, Spring Boot e MySQL. Os comandos abaixo são executados na pasta deste README, que contém `mvnw.cmd`.

## Executar

```powershell
.\mvnw.cmd spring-boot:run
```

A API local usa `http://localhost:8081`. A conexão MySQL está em `src/main/resources/application.properties`.
Mantenha `spring.jpa.hibernate.ddl-auto=validate`: a aplicação não cria nem altera tabelas automaticamente.

## Testar agora pelo PowerShell

Com o backend em execução, abra outro terminal na mesma pasta:

```powershell
.\scripts\Test-CrudManual.ps1
```

Esse roteiro usa HTTP de verdade: verifica o health, consulta o catálogo, cria uma conta temporária, faz login,
cria uma ocorrência, consulta, atualiza, consulta novamente e exclui. No final remove a conta temporária.
Os registros preexistentes não são editados. Uma senha aleatória fica apenas na memória do processo.
É necessário pelo menos um tipo de golpe ativo no catálogo.

O console exibe as etapas 1 a 6 e a confirmação da limpeza. Confira o código em `scripts/Test-CrudManual.ps1`
para executar as requisições individualmente. Para outro endereço, use `-BaseUrl http://localhost:PORTA`.

Para conferir apenas as consultas públicas no navegador:

- `http://localhost:8081/api/public/health`
- `http://localhost:8081/api/tipos-golpe`
- `http://localhost:8081/api/perguntas`

Web e Android consomem esta API: cadastro/login, perfil, catálogo, ocorrências, análise e histórico. A biblioteca Web também oferece administração real para ADMIN.

## Autenticação e CSRF

A API usa sessão de servidor com cookie `JSESSIONID`, sem HTTP Basic nem redirecionamento para formulário de login.
As sessões expiram após 30 minutos de inatividade. Não envie senhas em URLs.

1. Faça `GET /api/auth/csrf` e mantenha o cookie da sessão. A resposta traz `token`, `headerName` e `parameterName`.
2. Envie o token no cabeçalho indicado em cada POST, PUT e DELETE, inclusive cadastro e login.
3. Cadastre por `POST /api/usuarios`, com JSON `nome`, `email` e `senha`.
4. Faça `POST /api/auth/login` com **application/x-www-form-urlencoded**, campos `email` e `senha`, usando a mesma sessão e token. Sucesso: 204.
5. Após o login, consulte `/api/auth/csrf` novamente: o token anterior é invalidado.
6. Use `GET /api/auth/me` para consultar a conta e `POST /api/auth/logout` para encerrar a sessão.

Exemplo de login com uma conta já cadastrada, no PowerShell:

```powershell
$api = 'http://localhost:8081'
$csrf = Invoke-RestMethod "$api/api/auth/csrf" -SessionVariable sessao
$cabecalhos = @{ $csrf.headerName = $csrf.token }
$email = Read-Host 'Email'
$senhaSegura = Read-Host 'Senha' -AsSecureString
$senha = [System.Net.NetworkCredential]::new('', $senhaSegura).Password
try {
    Invoke-RestMethod "$api/api/auth/login" -Method Post -WebSession $sessao -Headers $cabecalhos `
        -ContentType 'application/x-www-form-urlencoded' -Body @{ email = $email; senha = $senha }
} finally { $senha = $null }
$csrf = Invoke-RestMethod "$api/api/auth/csrf" -WebSession $sessao
$cabecalhos = @{ $csrf.headerName = $csrf.token }
Invoke-RestMethod "$api/api/auth/me" -WebSession $sessao
```

O cadastro sempre atribui USUARIO. Senhas têm no mínimo 12 caracteres e no máximo 72 bytes em UTF-8 e são
armazenadas com BCrypt. Campos desconhecidos são rejeitados, inclusive `perfil`, `usuarioId`, pontuação e snapshots nas entradas que não os permitem.
As contas inativas do seed continuam sem acesso. Contas desativadas e permissões administrativas revogadas
são conferidas novamente nos serviços, mesmo que exista uma sessão antiga.

Para administrar o catálogo no ambiente local, crie uma conta normalmente e promova **apenas a sua conta escolhida**
no MySQL Workbench, depois faça login novamente. O cadastro público não oferece promoção para ADMIN:

```sql
-- Substitua pelo email da conta administrativa que você acabou de cadastrar.
UPDATE usuarios SET perfil = 'ADMIN'
WHERE email = 'email-da-sua-conta' AND ativo = TRUE AND senha_hash IS NOT NULL;
```

Use HTTPS e cookie Secure na implantação; Web/Android devem manter cookies e CSRF. A configuração de CORS para
um frontend em outra origem deve ser configurada na implantação. No desenvolvimento, o Web usa proxy /api para localhost:8081.

## Recursos CRUD

| Recurso | Consultas | Escritas e acesso |
| --- | --- | --- |
| `/api/usuarios` | GET lista ADMIN; GET `/{id}` próprio perfil | POST cadastro público; PUT `/{id}` nome/email próprios; DELETE `/{id}` próprio com senha atual e sem histórico |
| `/api/tipos-golpe` | GET lista ativos; GET `/{id}`; GET `/por-slug/{slug}` | POST, PUT `/{id}`, DELETE `/{id}`: ADMIN |
| `/api/perguntas` | GET lista ativas e GET `/{id}` sem pesos internos | POST, PUT `/{id}`, DELETE `/{id}`: ADMIN |
| `/api/ocorrencias` | GET lista e GET `/{id}` do usuário | POST, PUT `/{id}`, DELETE `/{id}` do proprietário |
| `/api/analises` | GET lista (rascunhos e finalizadas) e GET `/{id}` próprios | POST rascunho; PUT `/{id}` substitui respostas de rascunho; DELETE `/{id}` remove o agregado próprio |
| `/api/respostas` | GET `?analiseId=...` e GET `/{id}` próprios | POST, PUT `/{id}`, DELETE `/{id}` somente em rascunho próprio |

Consultas administrativas adicionais: `GET /api/tipos-golpe?incluirInativos=true`, `GET /api/admin/tipos-golpe/{id}`,
`GET /api/admin/perguntas` e `GET /api/admin/perguntas/{id}`. As últimas incluem peso, versão e ativo.
ADMIN não ganha acesso às ocorrências, análises ou respostas privadas de outras contas.

Listas usam `page=0&size=20`, tamanho entre 1 e 100, e retornam
`{content,totalElements,totalPages,number,size}`. Ordenação fixa: ID, ou ordem/ID nas perguntas e respostas.
IDs são números neste contrato. Enums usam valores internos em maiúsculas; os clientes adaptam esses DTOs.
PUT recebe todos os campos editáveis. Campos de proprietário, datas de criação, pesos históricos e perfis são definidos pelo servidor.

O endpoint anterior `GET /api/public/tipos-golpe` foi preservado: retorna um array de tipos ativos, sem paginação.
`GET /api/public/health` continua retornando `{"status":"healthy"}`, sem autenticação nem consulta ao banco.

### Corpos JSON

Cadastro:

```json
{"nome":"Pessoa de teste","email":"pessoa@example.test","senha":"uma-senha-de-teste-com-12-ou-mais-caracteres"}
```

Editar próprio perfil: `{"nome":"Novo nome","email":"novo@example.test"}`.
Excluir próprio perfil: corpo `{"senha":"senha-atual"}`. O sucesso encerra a sessão.

POST/PUT de tipo de golpe (ADMIN):

```json
{"slug":"golpe-exemplo","nome":"Golpe exemplo","categoria":"Engenharia social","resumo":"Resumo educativo","descricao":"Descrição educativa do golpe.","icon":"phone","nivelPericulosidade":"ALTO","ativo":true,"sinais":["Pressão por urgência"],"recomendacoes":["Confirme por um canal conhecido."]}
```

`nivelPericulosidade` aceita null, BAIXO, MODERADO ou ALTO. `icon` aceita phone, shopping, user, qr, gift ou bank.
As duas listas têm até 50 textos, de até 500 caracteres; a ordem começa em 1 no banco.

POST/PUT de pergunta (ADMIN):

```json
{"texto":"Houve pedido de transferência urgente?","peso":3,"ordem":1,"ativo":true}
```

A versão é incrementada pelo servidor em cada edição. Respostas antigas preservam seus snapshots.

POST/PUT de ocorrência (troque `tipoGolpeId` por um ID consultado no catálogo e use uma data não futura):

```json
{"tipoGolpeId":1,"descricao":"Uma pessoa desconhecida solicitou transferência com urgência.","valor":125.50,"data":"2026-11-30","status":"EM_ANALISE"}
```

Status: EM_ANALISE, PENDENTE ou CONCLUIDA. Valor não negativo, até duas casas decimais.
Descrição de 10 a 10000 caracteres (mínimo verificado após trim). Novo registro exige tipo ativo;
a edição pode conservar o mesmo tipo se ele tiver sido desativado.

POST de análise: `{"respostas":[]}` ou `{"respostas":[{"perguntaId":1,"valor":true}]}`.
A resposta inclui `id`, `situacao`, `versao`, resultados nullable e respostas persistidas.

PUT de análise: `{"versao":1,"respostas":[{"perguntaId":1,"valor":false}]}`.
Use a versão retornada pelo GET mais recente: uma edição de resposta também muda a versão da análise.
A lista substitui o conjunto do rascunho; duplicatas são rejeitadas. A edição preserva snapshots das respostas mantidas.

POST de resposta: `{"analiseId":1,"perguntaId":1,"valor":true}`.
PUT de resposta: `{"valor":false}`. Não altera pergunta, análise nem snapshots.

Análises finalizadas e suas respostas não podem ser editadas. O proprietário pode excluir o agregado completo;
o servidor remove respostas e orientações na mesma transação. O cálculo está disponível conforme a seção abaixo; Web e Android já exibem resultado e histórico.

### Erros e integridade

Sucesso: 201 + Location no cadastro, 200 em consultas/edições, 204 na exclusão/login/logout.
Erros: 400 entrada inválida, 401 sem sessão válida, 403 sem permissão ou CSRF inválido,
404 inexistente ou de outro proprietário, 409 duplicidade, dependências ou versão desatualizada.

```json
{"code":"VALIDATION_ERROR","message":"Dados inválidos.","fieldErrors":{"email":"deve ser um endereço de e-mail bem formado"}}
```

Não são devolvidos SQL, stack traces nem hashes. Exclusões de tipos/perguntas/usuários com histórico são recusadas.
As escritas em respostas bloqueiam a análise pai. A versão técnica da análise usa @Version; falhas transacionais revertem o conjunto inteiro.

## Testes automatizados

```powershell
.\mvnw.cmd test
```

A suíte padrão consulta somente o MySQL configurado: testa mapeamentos, segurança pública e catálogo.
Os testes de escrita são pulados por padrão e exigem um schema separado.

Para testar os seis CRUDs, autenticação, CSRF, propriedade, validações, histórico, concorrência por versão e rollback,
use **PowerShell 7** e uma conta MySQL local com permissão para criar um banco de teste:

```powershell
.\scripts\Test-CrudIsolado.ps1
```

O script lê a estrutura atual e cria um novo schema `pixguard_crud_test_<identificador>` sem copiar dados.
Os testes fazem commits reais apenas nesse schema e verificam que o conteúdo das nove tabelas de `pixguard`
permanece igual. O schema de teste é preservado para inspeção; seu nome aparece no console. Não execute a suíte
CRUD apontando manualmente para um banco de trabalho. O próprio teste recusa nomes fora do prefixo reservado.

Os testes incluem os seis CRUDs, isolamento entre usuários e ADMIN, senha BCrypt, sessão/CSRF real,
reordenação de listas, desativação de catálogo, conflitos, imutabilidade de resultados finalizados,
remoção transacional do agregado e rollback de uma criação parcialmente inválida.

## Modelo JPA

Seis entidades e nove tabelas existentes: Usuario, TipoGolpe, Ocorrencia, PerguntaRisco, AnaliseRisco e RespostaRisco,
mais as três coleções textuais. Relacionamentos LAZY, BigDecimal para dinheiro, LocalDate para data da ocorrência
e Instant em UTC para instantes. As entidades nunca são retornadas diretamente pelos controllers.


## Analisador educativo de risco — cálculo

1. Faça login e renove o token CSRF, como descrito acima.
2. Consulte `GET /api/perguntas/formulario`. Retorna o formulário **completo**, sem paginação nem pesos internos,
   e o header `ETag`. Guarde esse header com as aspas. Essa rota é pública.
3. Responda exatamente uma vez cada ID recebido e envie `POST /api/analises/calcular` com JSON:

```json
{"respostas":[{"perguntaId":1,"valor":true},{"perguntaId":2,"valor":false}]}
```

O exemplo deve ser adaptado para incluir **todas** as perguntas do seu formulário. Envie os headers
`Content-Type: application/json`, `X-CSRF-TOKEN: <token atual>` e `If-Match: <ETag do formulário>`
na mesma sessão. A versão do questionário (ETag) e o token CSRF têm funções diferentes; ambos são necessários.
No Postman, copie o ETag da aba Headers da resposta do formulário, ou salve-o com o script de pós-resposta:

```javascript
pm.environment.set("questionarioEtag", pm.response.headers.get("ETag"));
```

Na requisição de cálculo, use `If-Match: {{questionarioEtag}}` com um ambiente selecionado.

Sucesso: **201 + Location**. O DTO inclui ID, proprietário, `situacao: FINALIZADA`, `pontuacao`,
`classificacao`, `pesoTotal`, `pesoObtido`, `versaoModelo: DIDATICO_V1`, respostas e orientações históricas.
A pontuação é calculada a partir dos snapshots persistidos:

`ROUND_HALF_UP(100 × pesoObtido / pesoTotal)`.

- 0–29: BAIXO; 30–69: MODERADO; 70–100: ALTO.
- Com pesos 3, 2, 3, 4, 2: todos Não → 0; Sim nas duas primeiras → 36; Sim nas perguntas 1, 2, 4 e 5 → 79; todos Sim → 100.
- É uma avaliação educativa: risco baixo não garante segurança e a pontuação não confirma fraude.

Para finalizar um rascunho próprio, use `POST /api/analises/{id}/calcular`, com o mesmo If-Match,
mas envie também `versao` obtida no GET da análise:

```json
{"versao":1,"respostas":[{"perguntaId":1,"valor":true},{"perguntaId":2,"valor":false}]}
```

Sucesso: **200**, mesmo ID. O instante da análise passa a ser o da finalização. Resultados finalizados são imutáveis.
Se o rascunho contém snapshots de perguntas já alteradas, crie uma nova análise após reapresentar o formulário;
o servidor não reaproveita silenciosamente respostas para perguntas diferentes.

Erros: **428** sem If-Match; **412** se o formulário mudou; **400** para conjunto incompleto, repetido, extra,
inativo ou campos injetados; **409** para análise finalizada, versão de rascunho desatualizada ou snapshots antigos;
**404** para rascunho inexistente/de outro usuário; **401/403** para falhas de sessão/permissão/CSRF.
Catálogo vazio ou com mais de 100 perguntas ativas retorna 409.

O catálogo é bloqueado durante a transação, inclusive o intervalo de inserção no MySQL REPEATABLE READ;
análise, respostas e orientações são gravadas em conjunto, sem alterar o schema. A suíte isolada também testa
as classificações, persistência, versões do formulário e do rascunho, preservação dos snapshots e propriedade.

## Projeto integrado e equipe

- Web: https://github.com/Marcio-Kolling/PixGuard_Projeto_Completo
- Backend: https://github.com/Marcio-Kolling/pixguard-backend-A3
- Android: https://github.com/Marcio-Kolling/PixGuard_APP_V1

Requisitos locais: JDK 21, MySQL e schema inicializado. O SQL de referência está em `docs/fase2/modelo-mysql8-v1.sql` no repositório Web. Revise-o e use um banco vazio para a primeira instalação; não reaplique sobre dados existentes. Configure as credenciais localmente, sem publicá-las: Spring aceita SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME e SPRING_DATASOURCE_PASSWORD. Não altere ddl-auto para recriar tabelas.

A sincronização das ocorrências usa consultas periódicas dos clientes a cada cinco segundos; não é WebSocket. Os dados só aparecem entre plataformas quando ambas apontam para este backend e usam a mesma conta.

Equipe: preencher os quatro nomes completos e contribuições reais antes da entrega. O roteiro de apresentação está em `docs/roteiro-apresentacao.md` no repositório Web.
