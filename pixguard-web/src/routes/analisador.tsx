import { pageMeta } from "@/lib/page-meta";
import { useRef, useState } from "react";
import { createFileRoute, Link } from "@tanstack/react-router";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import { RiskBadge } from "@/components/pixguard/common";
import { useSession } from "@/session/provider";
import { riskApi, analysisView, errorMessage } from "@/services/api";
import { ApiError } from "@/services/http";
import type { Analysis } from "@/types/pixguard";
export const Route = createFileRoute("/analisador")({
  head: () =>
    pageMeta("Analisador de risco", "Avalie os sinais de risco de uma situação envolvendo Pix."),
  component: Analyzer,
});
function Analyzer() {
  const session = useSession();
  if (session.pending) return <p role="status">Carregando sessão…</p>;
  if (session.error)
    return (
      <div role="alert">
        {errorMessage(session.error)}{" "}
        <Button onClick={() => void session.refresh()}>Tentar novamente</Button>
      </div>
    );
  if (!session.user)
    return (
      <section className="panel p-6">
        <h1>Analisador de risco</h1>
        <p>Entre na sua conta para responder e salvar sua análise.</p>
        <Link to="/perfil">Entrar ou criar conta</Link>
      </section>
    );
  return <Questionnaire key={session.user.id} userId={session.user.id} />;
}
function Questionnaire({ userId }: { userId: number }) {
  const session = useSession(),
    client = useQueryClient();
  const form = useQuery({
    queryKey: ["questionnaire", userId],
    queryFn: ({ signal }) => riskApi.questionnaire(signal),
    retry: false,
    refetchOnWindowFocus: false,
  });
  const [page, setPage] = useState(0);
  const history = useQuery({
    queryKey: ["analyses", userId, page],
    queryFn: ({ signal }) => riskApi.history(page, signal),
    retry: false,
  });
  const [answers, setAnswers] = useState<Record<number, boolean>>({});
  const [result, setResult] = useState<Analysis | null>(null);
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);
  const lock = useRef(false);
  async function submit() {
    if (lock.current || !form.data) return;
    if (form.data.perguntas.some((q) => answers[q.id] === undefined)) {
      setError("Responda todas as perguntas.");
      return;
    }
    lock.current = true;
    setPending(true);
    setError("");
    setResult(null);
    try {
      const data = await riskApi.calculate(
        form.data,
        form.data.perguntas.map((q) => ({ perguntaId: q.id, valor: answers[q.id]! })),
      );
      setResult(analysisView(data));
      void client.invalidateQueries({ queryKey: ["analyses", userId] });
    } catch (e) {
      setError(errorMessage(e));
      if (e instanceof ApiError && e.status === 401) await session.expire();
      if (e instanceof ApiError && e.status === 412) {
        setAnswers({});
        setError("As perguntas foram atualizadas. Responda novamente.");
        await form.refetch();
      }
    } finally {
      lock.current = false;
      setPending(false);
    }
  }
  return (
    <div className="space-y-6">
      <header>
        <h1 className="text-2xl font-bold">Analisador de risco</h1>
        <p>
          Responda sobre a situação que você está avaliando. O resultado é uma orientação educativa.
        </p>
      </header>
      {form.isPending && <p role="status">Carregando perguntas…</p>}
      {form.error && (
        <div role="alert">
          {errorMessage(form.error)}{" "}
          <Button onClick={() => void form.refetch()}>Recarregar perguntas</Button>
        </div>
      )}
      {form.data && !form.error && (
        <form
          className="panel space-y-6 p-6"
          onSubmit={(e) => {
            e.preventDefault();
            void submit();
          }}
        >
          {form.data.perguntas.map((q) => (
            <fieldset key={q.id} disabled={pending}>
              <legend className="mb-2 font-medium">{q.texto}</legend>
              <div className="flex gap-6">
                {[true, false].map((value) => (
                  <label key={String(value)} className="flex items-center gap-2">
                    <input
                      type="radio"
                      required
                      name={`question-${q.id}`}
                      checked={answers[q.id] === value}
                      onChange={() => {
                        setAnswers((a) => ({ ...a, [q.id]: value }));
                        setResult(null);
                      }}
                    />
                    {value ? "Sim" : "Não"}
                  </label>
                ))}
              </div>
            </fieldset>
          ))}
          <Button type="submit" disabled={pending}>
            {pending ? "Calculando…" : "Calcular risco"}
          </Button>
        </form>
      )}
      {error && <p role="alert">{error}</p>}
      {result && (
        <section className="panel space-y-3 p-6" aria-live="polite">
          <h2 className="text-xl font-semibold">Resultado da análise</h2>
          <p className="text-4xl font-bold">{result.pontuacao}/100</p>
          <RiskBadge risk={result.risco} />
          <ul className="list-disc pl-5">
            {result.orientacoes.map((text, i) => (
              <li key={i}>{text}</li>
            ))}
          </ul>
        </section>
      )}
      <section className="panel space-y-3 p-6">
        <h2 className="text-xl font-semibold">Minhas análises</h2>
        {history.isPending && <p>Carregando histórico…</p>}
        {history.error && (
          <div role="alert">
            {errorMessage(history.error)}{" "}
            <Button onClick={() => void history.refetch()}>Tentar novamente</Button>
          </div>
        )}
        {history.data && !history.error && (
          <>
            <ul>
              {history.data.content.map((item) => (
                <li key={item.id} className="border-b py-3">
                  {new Date(item.criadoEm).toLocaleString("pt-BR")} —{" "}
                  {item.situacao === "FINALIZADA"
                    ? `${item.pontuacao}/100 · ${item.classificacao}`
                    : "Rascunho"}
                </li>
              ))}
            </ul>
            {history.data.content.length === 0 && <p>Nenhuma análise nesta página.</p>}
            <div className="flex gap-3">
              <Button disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                Anterior
              </Button>
              <span>Página {page + 1}</span>
              <Button
                disabled={page + 1 >= history.data.totalPages}
                onClick={() => setPage((p) => p + 1)}
              >
                Próxima
              </Button>
            </div>
          </>
        )}
      </section>
    </div>
  );
}
