# Conferência da entrega — 1 de dezembro de 2026

## Concluído nesta revisão

- Biblioteca Web integrada à API: listagem paginada completa, consulta por slug, busca e categorias dos dados reais.
- Criação, edição e exclusão de conteúdo pela sessão ADMIN, com CSRF, invalidação de cache e mensagens de erro. Exclusão com dependências é recusada pelo servidor.
- Retirada do provider demonstrativo das rotas e das indicações incorretas de modo demonstrativo.
- Documentação de execução dos três projetos consolidada no README principal do repositório.
- Arquitetura documentada e roteiro de aproximadamente 20 minutos para quatro pessoas, sem alteração de código ao vivo.

## Evidências

- Web: 29 testes aprovados; TypeScript sem erros; build concluído; ESLint sem erros, com 11 avisos existentes de Fast Refresh.
- Android: assembleDebug, testDebugUnitTest e lintDebug concluídos. Relatórios disponíveis registram 12 testes locais e um teste real de integração, sem falhas nem testes ignorados. Gradle reutiliza tarefas atualizadas quando aplicável.
- API em execução: health healthy; catálogo consultado pelo proxy Web com seis conteúdos; detalhe por slug corresponde ao ID da listagem.
- Navegador: biblioteca pública e detalhes carregados; página de detalhes conferida em largura estreita, com conteúdo legível e sem controles administrativos para visitante.

## Antes da entrega formal

- Preencher nomes completos e contribuições reais dos quatro integrantes no README principal. Essas informações não foram fornecidas.
- Conferir o acesso do professor ao repositório unificado, que contém backend, Web e Android.
- Ensaiar o roteiro no equipamento da apresentação, principalmente as telas autenticadas, rotação e fonte ampliada do Android. A revisão visual desta etapa não cobriu todos esses estados nem o CRUD administrativo autenticado no navegador.

A integração funcional e a documentação estão preparadas para a demonstração acadêmica local. Não se trata de validação integral de produção. O APK release ainda exige URL HTTPS real, conforme o README principal.
