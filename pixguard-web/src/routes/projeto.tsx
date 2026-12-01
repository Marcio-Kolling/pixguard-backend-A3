import { createFileRoute } from "@tanstack/react-router";
import { PageHeading } from "@/components/pixguard/common";
import { pageMeta } from "@/lib/page-meta";
export const Route = createFileRoute("/projeto")({
  head: () => pageMeta("Sobre o projeto", "Arquitetura e integração do PixGuard."),
  component: Project,
});
function Project() {
  return (
    <>
      <PageHeading
        title="Sobre o PixGuard"
        description="Plataforma acadêmica de educação e prevenção de fraudes no Pix."
      />
      <section className="panel space-y-4 p-6">
        <h2 className="text-xl font-semibold">Uma API, duas plataformas</h2>
        <p>
          O Web React/TypeScript e o Android nativo Kotlin consultam a mesma API REST Java Spring
          Boot. Os registros são persistidos no MySQL com JPA/Hibernate.
        </p>
        <p>
          Cadastro, login, perfil, ocorrências, análise de risco e biblioteca utilizam a API real. A
          administração do catálogo exige perfil ADMIN.
        </p>
        <p>
          A pontuação é calculada no servidor e tem finalidade educativa. O PixGuard não confirma
          crimes, monitora contas ou realiza operações bancárias.
        </p>
        <p>
          As ocorrências são privadas por usuário. A atualização entre plataformas usa consultas
          periódicas de cinco segundos enquanto as telas estão ativas.
        </p>
        <p>
          Autenticação por sessão, cookies e CSRF. Nenhuma senha é armazenada em texto puro no
          banco.
        </p>
      </section>
    </>
  );
}
