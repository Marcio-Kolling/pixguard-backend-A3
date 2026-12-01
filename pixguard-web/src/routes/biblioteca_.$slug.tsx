import { createFileRoute, Link } from "@tanstack/react-router";
import { ArrowLeft, TriangleAlert, Check, ScanLine } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useQuery } from "@tanstack/react-query";
import { libraryApi, errorMessage } from "@/services/api";
import { ScamIcon, PageHeading } from "@/components/pixguard/common";
import { pageMeta } from "@/lib/page-meta";

export const Route = createFileRoute("/biblioteca_/$slug")({
  head: ({ params }) =>
    pageMeta(
      `Conteúdo educativo: ${params.slug.replaceAll("-", " ")}`,
      "Conheça os sinais de alerta e as recomendações para evitar essa modalidade de fraude no Pix.",
    ),
  component: ScamDetail,
});
function ScamDetail() {
  const { slug } = Route.useParams();
  const query = useQuery({
    queryKey: ["library", slug],
    queryFn: ({ signal }) => libraryApi.detail(slug, signal),
    retry: false,
  });
  if (query.isPending) return <p role="status">Carregando conteúdo…</p>;
  if (query.error)
    return (
      <div role="alert">
        {errorMessage(query.error)}{" "}
        <Button onClick={() => void query.refetch()}>Tentar novamente</Button>{" "}
        <Link to="/biblioteca">Voltar à biblioteca</Link>
      </div>
    );
  const scam = query.data;
  if (!scam)
    return (
      <>
        <PageHeading
          title="Conteúdo indisponível"
          description="Este conteúdo não foi encontrado ou está inativo."
        />
        <Button asChild variant="outline">
          <Link to="/biblioteca">
            <ArrowLeft />
            Voltar à biblioteca
          </Link>
        </Button>
      </>
    );
  return (
    <>
      <Link
        to="/biblioteca"
        className="mb-6 flex items-center gap-2 text-xs font-medium text-primary"
      >
        <ArrowLeft className="size-4" />
        Voltar à biblioteca
      </Link>
      <div className="mb-5 flex size-14 items-center justify-center rounded-lg bg-accent text-primary">
        <ScamIcon scam={scam} className="size-7" />
      </div>
      <PageHeading title={scam.nome} description={scam.resumo} />
      <div className="max-w-4xl">
        <span className="text-xs font-medium text-primary">{scam.categoria}</span>
        <section className="mt-6 border-b pb-7">
          <h2 className="section-title">Como esse golpe acontece</h2>
          <p className="mt-4 text-base leading-relaxed text-muted-foreground">{scam.descricao}</p>
        </section>
        <div className="grid gap-8 py-8 md:grid-cols-2">
          <section>
            <h2 className="section-title flex items-center gap-2">
              <TriangleAlert className="size-5 text-warning" />
              Sinais de alerta
            </h2>
            <ul className="mt-5 space-y-4">
              {scam.sinais.map((s) => (
                <li key={s} className="flex gap-3 text-sm leading-relaxed">
                  <span className="mt-1.5 size-1.5 shrink-0 rounded-full bg-warning" />
                  {s}
                </li>
              ))}
            </ul>
          </section>
          <section>
            <h2 className="section-title flex items-center gap-2">
              <Check className="size-5 text-primary" />
              Como se proteger
            </h2>
            <ul className="mt-5 space-y-4">
              {scam.recomendacoes.map((s) => (
                <li key={s} className="flex gap-3 text-sm leading-relaxed">
                  <Check className="mt-0.5 size-4 shrink-0 text-primary" />
                  {s}
                </li>
              ))}
            </ul>
          </section>
        </div>
        <div className="flex flex-wrap items-center justify-between gap-4 border-y py-6">
          <p className="text-sm font-medium">Recebeu um pedido suspeito?</p>
          <Button asChild>
            <Link to="/analisador">
              <ScanLine />
              Analisar uma situação
            </Link>
          </Button>
        </div>
        <p className="mt-5 text-xs leading-relaxed text-muted-foreground">
          Conteúdo educativo. O PixGuard não confirma crimes, não monitora contas e não realiza
          procedimentos bancários.
        </p>
      </div>
    </>
  );
}
