# PixGuard — arquitetura integrada

## Fluxo

Web React e Android nativo Kotlin fazem requisições HTTP à mesma API Spring Boot. Controllers recebem DTOs e validam entradas; services aplicam autorização e regras transacionais; repositories JPA/Hibernate persistem no MySQL. Não há acesso direto ao banco pelos clientes.

## Domínio

Seis entidades principais: Usuario, TipoGolpe, Ocorrencia, PerguntaRisco, AnaliseRisco e RespostaRisco. Um usuário possui ocorrências e análises; cada ocorrência referencia um tipo de golpe; uma análise possui respostas associadas às perguntas. Textos ordenados de sinais, recomendações e orientações completam o modelo. Consulte o SQL e a modelagem em `fase2/`.

## Segurança

Sessão com cookie JSESSIONID; não usa JWT. Cada escrita obtém CSRF para a sessão corrente. Login envia formulário email/senha; cadastro envia JSON. BCrypt protege as senhas armazenadas. O cadastro não aceita escolha de ADMIN. A API verifica o proprietário dos registros e restringe mutações do catálogo a administradores; esconder um botão não substitui autorização.

## Web

- `src/routes`: rotas de arquivo e metadados; `__root.tsx` monta SessionProvider, QueryClientProvider e AppShell.
- `src/services/http.ts`: endereço configurável, cookies, JSON e erros normalizados.
- `src/services/api.ts`: DTOs e operações de sessão, biblioteca, ocorrências e risco; converte IDs numéricos e enums para a interface.
- `src/services/use-occurrence-records.ts`: consulta periódica, atualização ao foco e preservação da última lista em falhas.
- `src/components/pixguard`: controles e formulários compartilhados.
- `src/styles.css`: tokens de cor, tipografia e apresentação.
- `src/demo`: material antigo isolado, sem fallback em falhas reais.

A biblioteca percorre todas as páginas da API antes de aplicar busca e categorias. Escritas obtêm CSRF e invalidam as consultas do catálogo e dos tipos usados em ocorrências. Não há repetição automática de escrita após erro.

## Android

MainActivity renderiza Views nativas, MainViewModel mantém estado e coordena operações fora da thread da interface, PixGuardApi centraliza OkHttp, cookies em memória, CSRF e DTOs. O polling de ocorrências pausa em segundo plano e durante edições. Os formulários não são sobrescritos por consultas automáticas.

## Risco

GET `/api/perguntas/formulario` fornece perguntas e ETag. POST `/api/analises/calcular` envia todas as respostas e If-Match. O servidor rejeita questionário desatualizado com 412 e ausente com 428. O modelo DIDATICO_V1 calcula `roundHalfUp(100 * pesoObtido / pesoTotal)`: abaixo de 30 é BAIXO; de 30 a 69 MODERADO; a partir de 70 ALTO. As respostas preservam snapshots; resultados finalizados não podem ser editados. A pontuação é educativa.

## Persistência e erros

IDs JSON numéricos; dinheiro com BigDecimal no Java, datas de ocorrência LocalDate e instantes UTC. Listas paginadas usam content, totalElements, totalPages, number e size. DTOs evitam expor entidades, hashes ou relacionamentos internos. ApiExceptionHandler retorna code, message e fieldErrors.

401 indica sessão ausente/expirada; 403 indica falta de permissão ou CSRF inválido; 404 também protege registros de outro proprietário; 409 indica conflito ou dependência. Exclusão de tipo vinculado a ocorrência é recusada, não convertida automaticamente em desativação.

Os comandos de execução e teste ficam no README principal do repositório. Os DTOs e controllers do backend definem o contrato dos seis recursos CRUD.
