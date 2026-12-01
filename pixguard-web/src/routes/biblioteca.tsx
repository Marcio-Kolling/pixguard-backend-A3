import { useState, useRef } from "react";
import { createFileRoute, Link } from "@tanstack/react-router";
import {
  Search,
  ArrowUpRight,
  SlidersHorizontal,
  Plus,
  Pencil,
  Trash2,
  ShieldCheck,
} from "lucide-react";
import { toast } from "sonner";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogDescription,
} from "@/components/ui/dialog";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useSession } from "@/session/provider";
import { libraryApi, errorMessage, type LibraryScam } from "@/services/api";
import { PageHeading, ScamIcon, EmptyState } from "@/components/pixguard/common";
import { ScamEditor } from "@/components/pixguard/scam-editor";
import { pageMeta } from "@/lib/page-meta";

import securityImage from "@/assets/pixguard-security.png.asset.json";
export const Route = createFileRoute("/biblioteca")({
  head: () =>
    pageMeta(
      "Biblioteca de golpes",
      "Reconheça modalidades de fraude no Pix, sinais de alerta e recomendações de segurança.",
    ),
  component: Library,
});
function Library() {
  const session = useSession();
  const client = useQueryClient();
  const admin = session.user?.perfil === "ADMIN" && !session.error;
  const catalog = useQuery({
    queryKey: ["library"],
    queryFn: ({ signal }) => libraryApi.list(signal),
    retry: false,
  });
  const scams = catalog.data ?? [];
  const [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  const lock = useRef(false);
  async function deleted() {
    if (!remove || lock.current) return;
    lock.current = true;
    setBusy(true);
    setError("");
    try {
      await libraryApi.remove(remove.id);
      setRemove(null);
      toast.success("Conteúdo removido do catálogo ativo.");
      await client.invalidateQueries({ queryKey: ["library"] });
      await client.invalidateQueries({ queryKey: ["occurrence-types"] });
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      lock.current = false;
      setBusy(false);
    }
  }

  const [query, setQuery] = useState("");
  const [category, setCategory] = useState("Todos");
  const [manage, setManage] = useState(false);
  const [edit, setEdit] = useState<LibraryScam | null | undefined>(undefined);
  const [remove, setRemove] = useState<LibraryScam | null>(null);
  const canManage = admin && manage;
  const filtered = scams.filter(
    (s) =>
      (category === "Todos" || s.categoria === category) &&
      `${s.nome} ${s.resumo}`.toLowerCase().includes(query.toLowerCase()),
  );
  if (catalog.isPending) return <p role="status">Carregando biblioteca…</p>;
  if (catalog.error)
    return (
      <div role="alert">
        {errorMessage(catalog.error)}
        <Button onClick={() => void catalog.refetch()}>Tentar novamente</Button>
      </div>
    );
  return (
    <>
      <PageHeading
        title="Biblioteca de golpes"
        description="Conheça as armadilhas. Reconheça os sinais. Proteja suas escolhas."
      >
        {admin && (
          <Button variant="outline" onClick={() => setManage(!manage)} aria-pressed={manage}>
            <SlidersHorizontal />
            {manage ? "Sair da administração" : "Gerenciar conteúdos"}
          </Button>
        )}
      </PageHeading>
      <div className="mb-7 flex items-center justify-between gap-4 border-b pb-6">
        <div className="max-w-lg">
          <div className="mb-3 flex items-center gap-2 text-xs font-semibold text-primary">
            <ShieldCheck className="size-4" />
            CONHECIMENTO QUE PROTEGE
          </div>
          <h2 className="text-2xl font-bold">Golpes mudam. A atenção fica.</h2>
          <p className="mt-3 text-sm leading-relaxed text-muted-foreground">
            Entenda as abordagens mais comuns e saiba o que observar antes de confiar em uma
            mensagem, uma oferta ou um pedido de Pix.
          </p>
        </div>
        <img
          src={securityImage.url}
          alt="Escudo e cadeado de segurança"
          className="hidden h-40 w-56 object-cover mix-blend-multiply sm:block"
        />
      </div>
      {canManage && (
        <div className="demo-notice mb-5 flex flex-wrap items-center justify-between gap-3 rounded-md p-4">
          <p className="text-xs">Administração do catálogo · Acesso autorizado pelo backend.</p>
          <Button size="sm" onClick={() => setEdit(null)}>
            <Plus />
            Novo conteúdo
          </Button>
        </div>
      )}
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div className="flex flex-wrap gap-2">
          {["Todos", ...new Set(scams.map((scam) => scam.categoria))].map((c) => (
            <Button
              key={c}
              size="sm"
              variant={category === c ? "default" : "ghost"}
              aria-pressed={category === c}
              onClick={() => setCategory(c)}
            >
              {c}
            </Button>
          ))}
        </div>
        <div className="relative w-full sm:w-64">
          <Search className="absolute top-3 left-3 size-4 text-muted-foreground" />
          <input
            className="field pl-10"
            placeholder="Buscar um golpe…"
            aria-label="Buscar na biblioteca"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
        </div>
      </div>
      {filtered.length ? (
        <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-3">
          {filtered.map((s, i) => (
            <article className="panel flex flex-col p-6" key={s.id}>
              <div className="mb-6 flex items-center justify-between">
                <span
                  className={`flex size-12 items-center justify-center rounded-lg ${i % 3 === 0 ? "bg-accent text-primary" : i % 3 === 1 ? "bg-info-soft text-info" : "bg-warning-soft text-warning"}`}
                >
                  <ScamIcon scam={s} className="size-6" />
                </span>
                <span className="text-[10px] text-muted-foreground">{s.categoria}</span>
              </div>
              <h3 className="text-lg font-bold">{s.nome}</h3>
              <p className="mt-2 min-h-12 text-sm leading-relaxed text-muted-foreground">
                {s.resumo}
              </p>
              <Link
                to="/biblioteca/$slug"
                params={{ slug: s.slug }}
                className="mt-5 flex items-center justify-between border-t pt-4 text-xs font-semibold text-primary"
              >
                Conhecer este golpe
                <ArrowUpRight className="size-4" />
              </Link>
              {canManage && (
                <div className="mt-3 flex justify-end gap-2">
                  <Button
                    variant="ghost"
                    size="icon"
                    title="Editar conteúdo"
                    aria-label={`Editar ${s.nome}`}
                    onClick={() => setEdit(s)}
                  >
                    <Pencil />
                  </Button>
                  <Button
                    variant="ghost"
                    size="icon"
                    title="Excluir conteúdo"
                    aria-label={`Excluir ${s.nome}`}
                    className="text-danger"
                    onClick={() => setRemove(s)}
                  >
                    <Trash2 />
                  </Button>
                </div>
              )}
            </article>
          ))}
        </div>
      ) : (
        <EmptyState
          title="Nenhum conteúdo encontrado"
          description="Experimente buscar outro termo ou escolher outra categoria."
        />
      )}

      {admin && edit !== undefined && <ScamEditor scam={edit} onClose={() => setEdit(undefined)} />}
      <Dialog
        open={admin && remove !== null}
        onOpenChange={(open) => {
          if (!open && !busy) {
            setRemove(null);
            setError("");
          }
        }}
      >
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Excluir conteúdo?</DialogTitle>
            <DialogDescription>
              A exclusão é permanente. Conteúdos vinculados a ocorrências não podem ser excluídos.
            </DialogDescription>
          </DialogHeader>
          {error && <p role="alert">{error}</p>}
          <p className="text-sm">
            Deseja excluir <strong>{remove?.nome}</strong>?
          </p>
          <div className="flex justify-end gap-3">
            <Button disabled={busy} variant="outline" onClick={() => setRemove(null)}>
              Cancelar
            </Button>
            <Button variant="destructive" disabled={busy} onClick={() => void deleted()}>
              <Trash2 />
              Excluir conteúdo
            </Button>
          </div>
        </DialogContent>
      </Dialog>
    </>
  );
}
