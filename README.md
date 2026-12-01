# PixGuard — projeto completo

Aplicação acadêmica educativa de prevenção a golpes no Pix. Este repositório reúne os três projetos, que compartilham a mesma API e banco de dados:

| Pasta | Projeto | Tecnologias |
| --- | --- | --- |
| [pixguard-backend](pixguard-backend/) | API e persistência | Java 21, Spring Boot, JPA/Hibernate, MySQL |
| [pixguard-web](pixguard-web/) | Interface Web responsiva | React, TypeScript, TanStack Router/Query, Vite |
| [pixguard-android](pixguard-android/) | Aplicativo Android nativo | Kotlin, Views, ViewModel, OkHttp |

## Executar

1. Prepare o MySQL e configure a conexão conforme o [README do backend](pixguard-backend/README.md). O modelo SQL está em [pixguard-web/docs/fase2](pixguard-web/docs/fase2/); revise antes de executar em um schema vazio.
2. Com JDK 21 configurado, execute `./mvnw.cmd spring-boot:run` dentro de `pixguard-backend`. No Bash, use `./mvnw spring-boot:run`. A API usa a porta 8081.
3. Dentro de `pixguard-web`, execute `npm ci` e `npm run dev -- --port 8080`. Abra http://localhost:8080. O proxy encaminha `/api` ao backend na porta 8081.
4. No Android Studio, abra a pasta `pixguard-android`, selecione JDK 21 para o Gradle, configure seu Android SDK localmente e execute no emulador. O endereço `10.0.2.2:8081` acessa a API do computador.

Use a mesma conta no Web e no Android para consultar as mesmas ocorrências. O polling atualiza registros aproximadamente a cada cinco segundos enquanto a tela está ativa. O cadastro é público; a administração do catálogo exige ADMIN, conforme as instruções do backend.

## Documentação e testes

- [Web: execução e testes](pixguard-web/README.md)
- [Android: execução e testes](pixguard-android/README.md)
- [Backend: contrato, segurança e testes](pixguard-backend/README.md)
- [Arquitetura](pixguard-web/docs/arquitetura-api.md)
- [Roteiro de apresentação para quatro pessoas](pixguard-web/docs/roteiro-apresentacao.md)

Cada projeto tem seu próprio gerenciador de dependências e build. Dependências, saídas de compilação, configuração local do SDK e arquivos com segredos não fazem parte da importação. Os históricos anteriores do Web e Android permanecem em seus repositórios originais; aqui seus arquivos são versionados como pastas normais, sem submódulos. A conexão Lovable do repositório Web original não foi transferida automaticamente.

## Equipe

Preencher os quatro nomes completos e suas contribuições reais antes da entrega.
