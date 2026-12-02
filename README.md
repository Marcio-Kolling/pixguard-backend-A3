# PixGuard

Projeto acadêmico de prevenção a golpes no Pix, com aplicação Web responsiva, aplicativo Android nativo e API REST com persistência em MySQL. O objetivo é apresentar conteúdos educativos, registrar ocorrências e avaliar sinais de risco a partir de um questionário.

## Estrutura e tecnologias

| Pasta | Responsabilidade | Tecnologias |
| --- | --- | --- |
| [pixguard-backend](pixguard-backend/) | API, regras de negócio e persistência | Java 21, Spring Boot, Spring Security, JPA/Hibernate e MySQL |
| [pixguard-web](pixguard-web/) | Interface Web responsiva | React, TypeScript, TanStack Router/Query, Vite e Tailwind CSS |
| [pixguard-android](pixguard-android/) | Aplicativo Android nativo | Kotlin, Views, ViewModel e OkHttp |

O backend utiliza controllers, services e repositories. As seis entidades principais são Usuario, TipoGolpe, Ocorrencia, PerguntaRisco, AnaliseRisco e RespostaRisco. Há operações CRUD para esses recursos, com regras de acesso, validações e restrições para preservar o histórico.

## Funcionalidades

- Cadastro, login, logout e edição do próprio perfil.
- Biblioteca de golpes com descrição, sinais de alerta e recomendações. Administração do catálogo pelo perfil ADMIN no Web.
- Cadastro, listagem, detalhes, edição e exclusão de ocorrências com confirmação.
- Questionário de risco, pontuação calculada no servidor e histórico de análises.
- Integração entre Web e Android pela mesma API e banco. As ocorrências são atualizadas por consultas periódicas enquanto as telas estão ativas.
- Feedback de carregamento, sucesso e erro; validação de campos e senha mascarada.

A autenticação utiliza sessão com cookie e proteção CSRF. As senhas são armazenadas com BCrypt. Cada usuário acessa seus próprios registros; o cadastro público não concede perfil administrativo. A pontuação de risco é educativa e não garante a segurança de uma transação.

## Como executar

### 1. Banco de dados e backend

Requisitos: JDK 21 e MySQL 8. Consulte a [modelagem e o SQL](pixguard-web/docs/fase2/). Para a primeira instalação, revise o SQL e execute em um schema vazio chamado `pixguard`; não reaplique a criação das tabelas sobre um banco com dados.

Configure a conexão local pelas variáveis `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD`, ou por configuração externa do Spring. Exemplo de URL: `jdbc:mysql://localhost:3306/pixguard`. Não publique credenciais. Mantenha `spring.jpa.hibernate.ddl-auto=validate`.

No Windows:

```powershell
cd pixguard-backend
.\mvnw.cmd spring-boot:run
```

No Bash, utilize `./mvnw spring-boot:run`. A API inicia em http://localhost:8081. O endpoint público http://localhost:8081/api/public/health retorna `{"status":"healthy"}` quando a aplicação está disponível.

### 2. Web

Requisitos: Node.js 22.12 ou superior e npm.

```sh
cd pixguard-web
npm ci
npm run dev -- --port 8080
```

Acesse http://localhost:8080. O proxy de desenvolvimento encaminha `/api` para o backend na porta 8081. Para implantação, configure `VITE_API_BASE_URL` e o proxy HTTPS ou CORS/cookies conforme a origem da API; o proxy do Vite funciona apenas no desenvolvimento.

### 3. Android

1. Abra a pasta `pixguard-android` no Android Studio.
2. Configure o Android SDK 35 e selecione JDK 21 para o Gradle.
3. Aguarde a sincronização e execute o app em um emulador com Android 8.0 ou superior.
4. Mantenha o backend em execução. No emulador, o endereço `10.0.2.2:8081` acessa a API no computador.

A configuração atual é de desenvolvimento. Para release, substitua a URL de exemplo por um endpoint HTTPS real em `app/build.gradle.kts`. O arquivo `local.properties`, com o caminho do SDK, é específico de cada computador e não deve ser versionado.

Entre com a mesma conta no Web e no Android para verificar os mesmos registros. A sincronização das ocorrências ocorre aproximadamente a cada cinco segundos, além do tempo da requisição.

## Testes

Execute os comandos na pasta correspondente:

| Projeto | Comandos no Windows |
| --- | --- |
| Backend | `.\mvnw.cmd test` |
| Web | `npm test`, `npx tsc --noEmit`, `npm run lint`, `npm run build` |
| Android | `.\gradlew.bat assembleDebug testDebugUnitTest lintDebug` |

A suíte de escrita do backend usa banco separado: execute `pixguard-backend/scripts/Test-CrudIsolado.ps1` com PowerShell 7 e MySQL local. O script cria um schema de teste sem copiar os dados de trabalho. O teste real Android/Web é opcional: configure `PIXGUARD_TEST_API=http://localhost:8081` e `PIXGUARD_TEST_WEB=http://localhost:8080`, mantenha os servidores ativos e execute `testDebugUnitTest --rerun-tasks`. Ele cria e remove seus próprios dados de teste; não deve ser usado em produção.

## Documentação

- [Arquitetura e integração](pixguard-web/docs/arquitetura-api.md)
- [Modelo relacional](pixguard-web/docs/fase2/modelagem-relacional-v1.md)
- [Roteiro de apresentação para quatro integrantes](pixguard-web/docs/roteiro-apresentacao.md)

## Integrantes

Preencher os nomes completos e as contribuições efetivamente realizadas antes da entrega:

| Integrante | Contribuição |
| --- | --- |
| Nicolas de Souza Vitorino | 172422397 |
| Marcio Augusto Kolling | 172222589 |
| Artur Cezar de Paula Vargas | 172518448 |
| Romolo cavalheiro Cavalcante | 1725110268 |
