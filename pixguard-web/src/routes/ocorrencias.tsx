import { useOccurrenceRecords } from "@/services/use-occurrence-records";
import { useState, useRef, useEffect, type FormEvent } from "react";
import { createFileRoute, Link } from "@tanstack/react-router";
import {
  Plus,
  Search,
  Eye,
  Pencil,
  Trash2,
  ChevronLeft,
  ChevronRight,
  FileText,
  LoaderCircle,
  SlidersHorizontal,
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
import { occurrenceApi, errorMessage } from "@/services/api";
import { ApiError } from "@/services/http";
import {
  PageHeading,
  StatusBadge,
  ScamIcon,
  money,
  dateLabel,
  EmptyState,
} from "@/components/pixguard/common";
import { pageMeta } from "@/lib/page-meta";
import type { Occurrence, OccurrenceStatus, ScamType } from "@/types/pixguard";
export const Route = createFileRoute("/ocorrencias")({
  head: () =>
    pageMeta(
      "Ocorrências",
      "Registre, consulte e acompanhe situações suspeitas de fraude envolvendo Pix.",
    ),
  component: Occurrences,
});
function Occurrences() {
  const session = useSession();
  if (session.pending) return <p role="status">Carregando sessão…</p>;
  if (session.error)
    return (
      <div role="alert">
        {errorMessage(session.error)}
        <Button onClick={() => void session.refresh()}>Tentar novamente</Button>
      </div>
    );
  if (!session.user)
    return (
      <section className="panel p-6">
        <h1>Ocorrências</h1>
        <p>Entre para gerenciar seus registros.</p>
        <Link to="/perfil">Entrar ou criar conta</Link>
      </section>
    );
  return <AuthenticatedOccurrences key={session.user.id} userId={session.user.id} />;
}
function AuthenticatedOccurrences({ userId }: { userId: number }) {
  const session = useSession(),
    client = useQueryClient();
  const [mode, setMode] = useState<"new" | "edit" | "view" | "delete" | null>(null);
  const records = useOccurrenceRecords(userId, mode === null);
  const catalog = useQuery({
    queryKey: ["occurrence-types"],
    queryFn: ({ signal }) => occurrenceApi.types(signal),
    retry: false,
  });
  const occurrences = [...(records.data ?? [])].sort((a, b) => Number(b.id) - Number(a.id)),
    scams = catalog.data ?? [];
  const [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  const lock = useRef(false);
  async function failed(e: unknown) {
    setError(errorMessage(e));
    if (e instanceof ApiError && e.status === 401) await session.expire();
  }
  async function remove(id: string) {
    if (lock.current) return;
    lock.current = true;
    setBusy(true);
    setError("");
    try {
      await occurrenceApi.remove(id);
      setMode(null);
      toast.success("Ocorrência excluída.");
      await client.invalidateQueries({ queryKey: ["occurrences", userId] });
    } catch (e) {
      await failed(e);
    } finally {
      setBusy(false);
      lock.current = false;
    }
  }

  const [search, setSearch] = useState("");
  const [status, setStatus] = useState("");
  const [type, setType] = useState("");
  const [page, setPage] = useState(1);

  const [selected, setSelected] = useState<Occurrence | null>(null);
  useEffect(() => {
    if (records.error instanceof ApiError && records.error.status === 401) void session.expire();
  }, [records.error, session]);
  const filtered = occurrences.filter(
    (o) =>
      (!status || o.status === status) &&
      (!type || o.tipoGolpeId === type) &&
      `${o.id} ${o.descricao} ${scams.find((s) => s.id === o.tipoGolpeId)?.nome}`
        .toLowerCase()
        .includes(search.toLowerCase()),
  );
  const pages = Math.max(1, Math.ceil(filtered.length / 6));
  const current = Math.min(page, pages);
  const visible = filtered.slice((current - 1) * 6, current * 6);
  function open(action: "edit" | "view" | "delete", o: Occurrence) {
    setSelected(o);
    setMode(action);
  }
  if (records.isPending || catalog.isPending) return <p role="status">Carregando ocorrências…</p>;
  if ((!records.data && records.error) || catalog.error)
    return (
      <div role="alert">
        {errorMessage(records.error ?? catalog.error)}
        <Button
          onClick={() => {
            void records.refetch();
            void catalog.refetch();
          }}
        >
          Tentar novamente
        </Button>
        <Link to="/perfil">Minha conta</Link>
      </div>
    );
  return (
    <>
      <PageHeading
        title="Ocorrências"
        description="Organize os registros e acompanhe cada situação suspeita."
      >
        <Button
          onClick={() => {
            setSelected(null);
            setMode("new");
          }}
        >
          <Plus />
          Registrar ocorrência
        </Button>
      </PageHeading>
      <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
        <p className="text-xs text-muted-foreground" role="status">
          {records.isFetching
            ? "Atualizando ocorrências…"
            : records.error
              ? "Não foi possível atualizar. Exibindo a última consulta."
              : "Atualização automática a cada 5 segundos."}
        </p>
        <Button
          variant="outline"
          disabled={records.isFetching}
          onClick={() => void records.refetch()}
        >
          Atualizar agora
        </Button>
      </div>
      <div className="mb-6 grid gap-4 sm:grid-cols-3">
        {[
          {
            name: "Total de registros",
            value: occurrences.length,
            tone: "text-info",
            icon: FileText,
          },
          {
            name: "Em acompanhamento",
            value: occurrences.filter((o) => o.status !== "Concluída").length,
            tone: "text-warning",
            icon: SlidersHorizontal,
          },
          {
            name: "Valores informados",
            value: money(occurrences.reduce((s, o) => s + o.valor, 0)),
            tone: "text-primary",
            icon: FileText,
          },
        ].map((item) => (
          <div className="panel p-5" key={item.name}>
            <div className="flex justify-between">
              <p className="text-xs text-muted-foreground">{item.name}</p>
              <item.icon className={`size-4 ${item.tone}`} />
            </div>
            <p className="mt-3 text-2xl font-bold">{item.value}</p>
          </div>
        ))}
      </div>
      <section className="panel overflow-hidden">
        <div className="flex flex-wrap items-center gap-3 p-5">
          <div className="relative min-w-48 flex-1">
            <Search className="absolute top-3 left-3 size-4 text-muted-foreground" />
            <input
              className="field pl-10"
              placeholder="Buscar por tipo, descrição ou registro…"
              aria-label="Buscar ocorrências"
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(1);
              }}
            />
          </div>
          <select
            className="field w-full sm:w-44"
            aria-label="Filtrar por status"
            value={status}
            onChange={(e) => {
              setStatus(e.target.value);
              setPage(1);
            }}
          >
            <option value="">Todos os status</option>
            <option>Em análise</option>
            <option>Pendente</option>
            <option>Concluída</option>
          </select>
          <select
            className="field w-full sm:w-48"
            aria-label="Filtrar por tipo de golpe"
            value={type}
            onChange={(e) => {
              setType(e.target.value);
              setPage(1);
            }}
          >
            <option value="">Todos os tipos</option>
            {scams.map((s) => (
              <option value={s.id} key={s.id}>
                {s.nome}
              </option>
            ))}
          </select>
        </div>
        {visible.length ? (
          <div className="table-scroll">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Registro / Tipo de golpe</th>
                  <th>Data</th>
                  <th>Valor</th>
                  <th>Status</th>
                  <th className="text-right">Ações</th>
                </tr>
              </thead>
              <tbody>
                {visible.map((o) => {
                  const s = scams.find((s) => s.id === o.tipoGolpeId);
                  return (
                    <tr key={o.id}>
                      <td>
                        <div className="flex items-center gap-3">
                          <span className="flex size-9 shrink-0 items-center justify-center rounded bg-muted text-muted-foreground">
                            {s && <ScamIcon scam={s} />}
                          </span>
                          <div>
                            <span className="font-medium">{s?.nome ?? "Tipo removido"}</span>
                            <span className="mt-1 block text-[10px] text-muted-foreground">
                              {o.id}
                            </span>
                          </div>
                        </div>
                      </td>
                      <td className="text-muted-foreground">{dateLabel(o.data)}</td>
                      <td className="font-medium">{money(o.valor)}</td>
                      <td>
                        <StatusBadge status={o.status} />
                      </td>
                      <td>
                        <div className="flex justify-end gap-1">
                          <Button
                            size="icon"
                            variant="ghost"
                            aria-label={`Visualizar ${o.id}`}
                            title="Visualizar"
                            onClick={() => open("view", o)}
                          >
                            <Eye />
                          </Button>
                          <Button
                            size="icon"
                            variant="ghost"
                            aria-label={`Editar ${o.id}`}
                            title="Editar"
                            onClick={() => open("edit", o)}
                          >
                            <Pencil />
                          </Button>
                          <Button
                            size="icon"
                            variant="ghost"
                            aria-label={`Excluir ${o.id}`}
                            title="Excluir"
                            onClick={() => open("delete", o)}
                            className="text-danger"
                          >
                            <Trash2 />
                          </Button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        ) : (
          <EmptyState
            title="Nenhuma ocorrência encontrada"
            description="Experimente outra busca ou registre uma nova ocorrência."
          />
        )}
        <div className="flex flex-wrap items-center justify-between gap-3 border-t px-5 py-4">
          <p className="text-xs text-muted-foreground">
            {filtered.length} registros · Página {current} de {pages}
          </p>
          <div className="flex gap-2">
            <Button
              variant="outline"
              size="icon"
              aria-label="Página anterior"
              disabled={current <= 1}
              onClick={() => setPage(current - 1)}
            >
              <ChevronLeft />
            </Button>
            <Button
              variant="outline"
              size="icon"
              aria-label="Próxima página"
              disabled={current >= pages}
              onClick={() => setPage(current + 1)}
            >
              <ChevronRight />
            </Button>
          </div>
        </div>
      </section>
      {error && <p role="alert">{error}</p>}
      <Dialog
        open={mode !== null}
        onOpenChange={(open) => {
          if (!open && !busy) {
            setMode(null);
            setError("");
          }
        }}
      >
        <DialogContent>
          {error && <p role="alert">{error}</p>}
          <DialogHeader>
            <DialogTitle>
              {mode === "new"
                ? "Registrar ocorrência"
                : mode === "edit"
                  ? "Editar ocorrência"
                  : mode === "delete"
                    ? "Excluir ocorrência?"
                    : "Detalhes da ocorrência"}
            </DialogTitle>
            <DialogDescription>
              {mode === "delete"
                ? "O registro será excluído da sua conta."
                : mode === "view"
                  ? selected?.id
                  : "Não inclua senhas, documentos ou dados bancários sensíveis."}
            </DialogDescription>
          </DialogHeader>
          {(mode === "new" || mode === "edit") && (
            <OccurrenceEditor
              key={selected?.id ?? "new"}
              occurrence={selected}
              scams={scams}
              onBusy={setBusy}
              onError={failed}
              onSaved={() => void client.invalidateQueries({ queryKey: ["occurrences", userId] })}
              onClose={() => setMode(null)}
            />
          )}{" "}
          {mode === "view" && selected && (
            <div className="space-y-5">
              <div>
                <p className="field-label">Tipo de golpe</p>
                <p className="text-sm">
                  {scams.find((s) => s.id === selected.tipoGolpeId)?.nome ?? "Tipo removido"}
                </p>
              </div>
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <p className="field-label">Data</p>
                  <p className="text-sm">{dateLabel(selected.data)}</p>
                </div>
                <div>
                  <p className="field-label">Valor</p>
                  <p className="text-sm">{money(selected.valor)}</p>
                </div>
              </div>
              <div>
                <p className="field-label">Descrição</p>
                <p className="break-words text-sm leading-relaxed text-muted-foreground">
                  {selected.descricao}
                </p>
              </div>
              <StatusBadge status={selected.status} />
              <Button variant="outline" onClick={() => setMode("edit")} className="w-full">
                <Pencil />
                Editar registro
              </Button>
            </div>
          )}
          {mode === "delete" && selected && (
            <>
              <p className="text-sm">
                Deseja excluir <strong>{selected.id}</strong>? Esta ação não pode ser desfeita.
              </p>
              <div className="flex justify-end gap-3">
                <Button disabled={busy} variant="outline" onClick={() => setMode(null)}>
                  Cancelar
                </Button>
                <Button
                  variant="destructive"
                  disabled={busy}
                  onClick={() => void remove(selected.id)}
                >
                  <Trash2 />
                  Excluir registro
                </Button>
              </div>
            </>
          )}
        </DialogContent>
      </Dialog>
    </>
  );
}
function OccurrenceEditor({
  occurrence,
  onClose,
  scams,
  onBusy,
  onError,
  onSaved,
}: {
  occurrence: Occurrence | null;
  onClose: () => void;
  scams: ScamType[];
  onBusy: (v: boolean) => void;
  onError: (e: unknown) => Promise<void>;
  onSaved: () => void;
}) {
  const lock = useRef(false);
  const [loading, setLoading] = useState(false);
  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (lock.current) return;
    const form = new FormData(e.currentTarget);
    const statusValue = String(form.get("status"));
    const nextStatus: OccurrenceStatus =
      statusValue === "Pendente"
        ? "Pendente"
        : statusValue === "Concluída"
          ? "Concluída"
          : "Em análise";
    lock.current = true;
    setLoading(true);
    onBusy(true);
    try {
      await occurrenceApi.save(
        {
          tipoGolpeId: String(form.get("tipo")),
          descricao: String(form.get("descricao")),
          data: String(form.get("data")),
          valor: Number(form.get("valor")),
          status: nextStatus,
        },
        occurrence?.id,
      );
      onSaved();
      toast.success(occurrence ? "Registro atualizado." : "Ocorrência registrada.");
      onClose();
    } catch (e) {
      await onError(e);
    } finally {
      lock.current = false;
      setLoading(false);
      onBusy(false);
    }
  }
  return (
    <form onSubmit={submit} className="space-y-4">
      <div>
        <label className="field-label" htmlFor="occ-type">
          Tipo de golpe
        </label>
        <select
          id="occ-type"
          name="tipo"
          className="field"
          defaultValue={occurrence?.tipoGolpeId ?? ""}
          required
        >
          <option value="" disabled>
            Selecione um tipo
          </option>
          {occurrence && !scams.some((s) => s.id === occurrence.tipoGolpeId) && (
            <option value={occurrence.tipoGolpeId}>Tipo inativo (manter atual)</option>
          )}
          {scams.map((s) => (
            <option key={s.id} value={s.id}>
              {s.nome}
            </option>
          ))}
        </select>
      </div>
      <div>
        <label htmlFor="occ-description" className="field-label">
          Descrição
        </label>
        <textarea
          id="occ-description"
          name="descricao"
          className="field min-h-28 resize-y"
          placeholder="Conte o que aconteceu…"
          required
          minLength={10}
          maxLength={10000}
          defaultValue={occurrence?.descricao}
        />
      </div>
      <div className="grid grid-cols-2 gap-4">
        <div>
          <label className="field-label" htmlFor="occ-date">
            Data da ocorrência
          </label>
          <input
            type="date"
            id="occ-date"
            name="data"
            className="field"
            required
            defaultValue={occurrence?.data ?? new Date().toISOString().slice(0, 10)}
          />
        </div>
        <div>
          <label className="field-label" htmlFor="occ-value">
            Valor envolvido (R$)
          </label>
          <input
            type="number"
            step="0.01"
            min="0"
            id="occ-value"
            name="valor"
            className="field"
            placeholder="0,00"
            required
            defaultValue={occurrence?.valor}
          />
        </div>
      </div>
      <div>
        <label className="field-label" htmlFor="occ-status">
          Status
        </label>
        <select
          id="occ-status"
          name="status"
          className="field"
          defaultValue={occurrence?.status ?? "Em análise"}
        >
          <option>Em análise</option>
          <option>Pendente</option>
          <option>Concluída</option>
        </select>
      </div>

      <div className="flex justify-end gap-3">
        <Button type="button" disabled={loading} variant="outline" onClick={onClose}>
          Cancelar
        </Button>
        <Button type="submit" disabled={loading}>
          {loading && <LoaderCircle className="animate-spin" />}
          {loading ? "Salvando…" : "Salvar ocorrência"}
        </Button>
      </div>
    </form>
  );
}
