# PixGuard Web

Aplicação educativa de prevenção a golpes no Pix, integrada à API Spring Boot/MySQL e ao aplicativo Android nativo. O resultado de risco depende das respostas e é calculado no servidor; não representa uma garantia de segurança nem uma probabilidade estatística de fraude.

## Repositórios

- Web: https://github.com/Marcio-Kolling/pixguard-backend-A3/tree/main/pixguard-web
- Backend: https://github.com/Marcio-Kolling/pixguard-backend-A3
- Android: https://github.com/Marcio-Kolling/pixguard-backend-A3/tree/main/pixguard-android

## Executar localmente

Requisitos: Node.js compatível com Vite 8 (Node 22.12+), npm, backend Java 21 e MySQL em execução.

```sh
npm ci
npm run dev -- --port 8080
```

Abra http://localhost:8080. O proxy de desenvolvimento em `vite.config.ts` encaminha `/api` para http://localhost:8081. Confirme o backend em http://localhost:8081/api/public/health. O health verifica a disponibilidade da aplicação; uma consulta ao catálogo também verifica a comunicação com o banco.

Para preparar o banco, consulte `docs/fase2/modelo-mysql8-v1.sql` e o README do backend. Use um banco de desenvolvimento vazio e revise o SQL antes de importá-lo; não reaplique a inicialização em um banco com dados. O Hibernate usa `ddl-auto=validate`.

Em produção, configure `VITE_API_BASE_URL` durante o build: `/` se houver um proxy `/api` na mesma origem, ou a origem HTTPS da API sem o sufixo `/api`. O proxy do Vite não faz parte do build de produção. Em origens distintas, configure CORS com credenciais e os atributos dos cookies no servidor. Nenhuma senha ou chave privada deve ir em variáveis VITE.

## Funcionalidades

- Cadastro, login, logout e edição do próprio perfil.
- Biblioteca pública: listagem, busca, categorias e detalhes consultados na API. Administradores podem criar, editar e excluir conteúdos sem dependências; conflitos são exibidos sem simular sucesso.
- Ocorrências: criar, consultar detalhes, editar e excluir com confirmação. Registros privados por usuário.
- Analisador com questionário versionado, resultado calculado no backend e histórico paginado.
- Ocorrências sincronizadas com Android por consultas a cada cinco segundos enquanto a tela está ativa, além de atualização ao voltar à aba. Use a mesma conta nas duas plataformas.
- Carregamento, validações, erros e confirmação de exclusão. Uma falha da API nunca é substituída por dados demonstrativos.

O cadastro público cria usuários comuns. A promoção administrativa é feita no ambiente controlado conforme o README do backend; não existe senha administrativa universal no frontend.

## Arquitetura e testes

React 19, TypeScript, TanStack Router/Query, Tailwind CSS e componentes Radix. Rotas em `src/routes`, sessão em `src/session`, transporte em `src/services/http.ts`, contratos reais em `src/services/api.ts`. Fixtures antigas permanecem isoladas em `src/demo`, sem uso pelas rotas atuais.

```sh
npm test
npx tsc --noEmit
npm run lint
npm run build
```

Consulte [arquitetura](docs/arquitetura-api.md), [roteiro para quatro pessoas](docs/roteiro-apresentacao.md) e [conferência da entrega](docs/entrega.md).

## Equipe

Preencher antes da entrega os quatro nomes completos e as contribuições reais de cada integrante. A divisão do roteiro não substitui a identificação de autoria.

Este repositório permanece conectado ao Lovable; preserve o histórico publicado.
