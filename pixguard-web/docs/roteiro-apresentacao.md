# PixGuard — roteiro de apresentação para quatro pessoas

Duração sugerida: 20 minutos. Substituam Pessoa 1–4 pelos nomes da equipe. As falas explicam o funcionamento verificado no código; cada integrante deve associá-las às contribuições que realmente realizou. A apresentação consiste em demonstrar funcionalidades e ler trechos selecionados, sem editar código ao vivo.

## Preparação

1. Deixar MySQL, backend na porta 8081, Web na porta 8080 e emulador Android funcionando. Conferir health e biblioteca antes de começar.
2. Separar uma conta comum compartilhada apenas para a demonstração Web/Android e uma conta ADMIN já configurada para o catálogo. Não exibir senhas nem arquivos com credenciais.
3. Reservar registros sintéticos com descrições identificáveis. Limpar filtros da lista. Usar a mesma conta nas duas plataformas durante a sincronização.
4. Deixar abertos os arquivos indicados abaixo, os três repositórios e o relatório de testes. No backend, os caminhos abaixo partem de `src/main/java/com/pixguard/backend/`; no Android, de `app/src/main/java/com/pixguard/android/`.
5. Ensaiar a sequência uma vez no equipamento da apresentação. Esperar a confirmação de cada gravação antes de mudar de tela. O polling leva aproximadamente cinco segundos, mais o tempo da requisição.

## Pessoa 1 — problema, arquitetura e modelo de dados (4 minutos)

### Mostrar

Página inicial, biblioteca pública e detalhes de um golpe. Depois mostrar a modelagem e as entidades `entity/Usuario.java`, `entity/Ocorrencia.java`, `entity/AnaliseRisco.java` e `entity/RespostaRisco.java` no backend.

### Fala sugerida

“O PixGuard é uma ferramenta educativa para reconhecer sinais de fraude no Pix, organizar ocorrências e consultar análises anteriores. Temos uma aplicação Web responsiva e um aplicativo Android nativo, ambos consumindo a mesma API. O banco é centralizado; os clientes não acessam o MySQL diretamente.”

“A biblioteca mostra informações reais do catálogo: descrição, sinais e recomendações. A leitura é pública; a manutenção é administrativa. O analisador não consulta transações bancárias nem garante que uma operação é segura: ele classifica as respostas segundo um modelo educativo.”

### Explicar o código

- **Seis entidades relacionadas:** Usuario, TipoGolpe, Ocorrencia, PerguntaRisco, AnaliseRisco e RespostaRisco. Mostrar em Ocorrencia as associações com usuário e tipo; em RespostaRisco, a ligação com análise e pergunta. “As chaves estrangeiras permitem preservar os vínculos e a integridade dos dados.”
- **JPA/Hibernate:** apontar `@Entity`, `@Id` e os relacionamentos. “As anotações mapeiam objetos para tabelas. Os repositories usam esses mapeamentos para persistir e consultar.”
- **Tipos de dados:** BigDecimal para dinheiro e LocalDate para a data da ocorrência. “Valores monetários precisam de precisão decimal; a data informada não deve variar com o fuso.”
- **Separação em camadas:** “Controller recebe HTTP e DTOs; service executa regras e transações; repository acessa o banco. Isso evita concentrar regras nas telas e permite compartilhar o mesmo comportamento entre Web e Android.”

Transição: “Agora vamos mostrar como essas regras protegem as operações e como o CRUD funciona.”

## Pessoa 2 — backend, segurança e CRUD (5 minutos)

### Mostrar

Login Web e criação de uma ocorrência sintética. Abrir detalhes, editar valor/status e demonstrar cancelamento e confirmação de uma exclusão. Preservar outro registro para a demonstração Android. Se houver tempo, entrar como ADMIN e criar/editar/excluir um conteúdo temporário da biblioteca sem ocorrências vinculadas.

### Arquivos e falas

**`controller/OcorrenciaController.java` e `service/OcorrenciaService.java`:**

“O controller associa as rotas HTTP às operações. POST cria, GET consulta, PUT atualiza e DELETE exclui. O corpo passa por validação e é convertido em DTO. No service verificamos o usuário autenticado e o proprietário; não aceitamos que o cliente escolha livremente o dono do registro.”

Mostrar a consulta/verificação de propriedade e a anotação transacional: “Uma conta não pode ler ou alterar a ocorrência de outra. Uma transação evita que apenas parte de uma operação seja persistida. Quando há erro, o conjunto é revertido.”

**`config/SecurityConfig.java`, `security/CurrentUser.java` e `service/UsuarioService.java`:**

“O login cria uma sessão identificada por cookie JSESSIONID. Não usamos JWT. O CSRF acompanha as requisições que alteram dados; um cookie de sessão sozinho não basta para gravar. As senhas são armazenadas com BCrypt, e o cadastro público sempre cria USUARIO. O backend verifica ADMIN para alterações no catálogo, mesmo que alguém tente chamar o endpoint sem usar os botões da tela.”

**`service/CatalogoService.java`, método `excluirTipo`:**

“Se o tipo já possui ocorrências, a exclusão é recusada para preservar o histórico. Essa é uma regra de negócio, não uma falha da interface. A desativação existe no contrato administrativo de edição; a exclusão não desativa automaticamente.”

**`controller/ApiExceptionHandler.java`:**

“Os erros possuem um formato comum, com código, mensagem e erros de campo. A tela pode informar o problema sem revelar SQL ou detalhes internos. 401 indica ausência de sessão, 403 falta de permissão ou CSRF inválido, e 409 indica um conflito.”

Transição: “A interface usa esse contrato e apresenta o cálculo realizado pelo servidor.”

## Pessoa 3 — Web, integração e análise de risco (5 minutos)

### Mostrar

Analisador: responder todas as perguntas com Não, calcular e mostrar o histórico. Repetir com todas Sim para evidenciar a mudança de pontuação. No catálogo atual, os extremos esperados são 0 e 100. Não usar uma resposta fixa de 85 como exemplo. Mostrar a biblioteca integrada e a adaptação da página à largura de celular.

### Arquivos e falas

**Web `src/routes/__root.tsx` e `src/routes/biblioteca.tsx`:**

“O AppShell compartilha a navegação. As páginas são rotas de arquivo do TanStack Router. O QueryClient controla consultas e cache. A biblioteca busca o catálogo completo, incluindo as páginas seguintes, e aplica busca e categorias. Após salvar, invalidamos as consultas para apresentar os dados persistidos.”

**Web `src/services/http.ts` e `src/services/api.ts`:**

“Centralizamos as requisições: endereço da API, cookies, cabeçalhos e erros ficam num único transporte. Os wrappers tipados representam os recursos. Antes de cada escrita, sessionWrite consulta o token CSRF atual. Falha da API resulta em mensagem de erro; não existe troca silenciosa por dados fictícios.”

Apontar `riskApi.questionnaire` e `riskApi.calculate`: “O formulário vem com ETag e o cálculo envia If-Match. Se um administrador alterar as perguntas entre a leitura e o envio, o backend recusa o formulário antigo; assim não calculamos com uma versão diferente da respondida.”

**Backend `service/ModeloRisco.java` e `service/AnaliseService.java`:**

“A pontuação é cem vezes o peso obtido dividido pelo total, com arredondamento HALF_UP. Menos de 30 é baixo, de 30 a 69 moderado e a partir de 70 alto. A regra fica no backend, portanto Web e Android recebem o mesmo resultado. Os pesos e as respostas históricas são preservados em snapshots; uma edição futura das perguntas não deve reescrever uma análise finalizada.”

“Essa pontuação é um indicador didático, não a probabilidade real de uma fraude.”

Transição: “Vamos verificar agora a outra interface consumindo os mesmos dados.”

## Pessoa 4 — Android, sincronização e validação (6 minutos)

### Mostrar

1. Android: abrir cadastro, mostrar máscara dos campos de senha e uma validação. Entrar na mesma conta comum usada no Web.
2. Android: criar uma ocorrência sintética. Manter a lista Web aberta e aguardar sua atualização automática.
3. Web: editar valor ou descrição do mesmo registro. No Android, permanecer na lista/detalhes e aguardar atualização.
4. Android: excluir esse registro com confirmação. Observar o desaparecimento no Web.
5. Mostrar histórico de análises e edição de perfil, conforme o tempo restante.

### Arquivos e falas

**Android `ui/MainActivity.kt`:**

“O aplicativo usa Views Android nativas, não WebView. A Activity apresenta os componentes e envia ações ao ViewModel. Compartilhamos cores, tipografia e organização visual com o Web, usando dp para dimensões e sp para texto. Os controles têm áreas de toque adequadas.”

**`ui/MainViewModel.kt`:**

“O ViewModel mantém o estado das telas durante recriações, coordena chamadas fora da thread da interface e expõe carregamento, sucesso e erro. A função startSync consulta periodicamente as ocorrências. O processo pausa em segundo plano e durante a edição; uma resposta antiga não deve sobrescrever uma edição ou navegação recente.”

“A sincronização não é uma cópia entre os aplicativos: ambos leem o mesmo banco pela API. Ela usa polling a cada cinco segundos, e não WebSocket. Só vemos os mesmos registros quando usamos a mesma conta.”

**`data/PixGuardApi.kt`:**

“Esta camada concentra OkHttp, DTOs, cookies e CSRF. No emulador, 10.0.2.2 aponta para o computador; localhost apontaria para o próprio emulador. Senhas e cookies não ficam gravados em disco pelo aplicativo.”

**`ui/HiddenPasswordTransformation.kt` e `ui/MaskedPassword.kt`:**

“A transformação mascara inclusive o último caractere digitado, sem mudar a senha enviada ao servidor. O campo não salva o texto da senha ao recriar a tela.”

### Testes e fechamento

Mostrar `src/test/library-api.test.ts` no Web e `app/src/test/java/com/pixguard/android/data/LiveIntegrationTest.kt` no Android.

“Os testes verificam contratos HTTP, paginação, erros, sessão e CSRF. O teste de integração usa duas sessões independentes, uma diretamente na API e outra pelo proxy Web, cria dados temporários, compara alterações e remove seus próprios dados. Isso verifica a persistência compartilhada; o fluxo que acabamos de demonstrar complementa a verificação das interfaces.”

“No backend também há uma suíte isolada para CRUD, autorização, concorrência e rollback. O banco de teste é separado do banco de trabalho. O README principal explica como executar cada projeto e seus testes.”

Fechamento: “Entregamos duas interfaces consumindo uma API centralizada, com persistência, autorização, CRUD e análise educativa. Os repositórios documentam a execução e as responsabilidades de cada parte.”

## Perguntas para ensaiar

- **Por que não calcular no frontend?** Uma regra central evita resultados divergentes e manipulação dos pesos enviados pelo cliente.
- **Por que DTO em vez de entidade no controller?** Define o contrato e evita exposição acidental de campos internos e relacionamentos.
- **Por que CSRF se já existe login?** Sessão identifica o usuário; CSRF protege as alterações contra solicitações forjadas usando o cookie.
- **Por que polling?** É suficiente para a demonstração, simples de operar e funciona com a API REST existente; há latência e custo de consultas periódicas.
- **O health garante que tudo funciona?** Não. Ele verifica a aplicação; catálogo e operações autenticadas exercitam banco, autorização e persistência.
- **Se o backend parar?** As telas mostram erro. Nenhuma gravação é confirmada como sucesso sem resposta correspondente e não há fallback para fixtures.
- **Já é um app de produção?** A entrega está preparada para o ambiente acadêmico local; distribuição release requer endpoint HTTPS e configuração de implantação.
