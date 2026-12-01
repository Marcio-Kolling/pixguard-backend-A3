import { afterEach, expect, it, vi } from "vitest";
import { riskApi, analysisView, sessionApi } from "@/services/api";
afterEach(() => vi.unstubAllGlobals());
const json = (data: unknown, headers: Record<string, string> = {}) =>
  new Response(JSON.stringify(data), { headers });
it.each([0, 36, 100])(
  "preserves server score %i and sends answers with ETag and CSRF",
  async (score) => {
    const fetcher = vi
      .fn()
      .mockResolvedValueOnce(
        json(
          { versaoModelo: "V1", perguntas: [{ id: 1, texto: "Pergunta", ordem: 1, versao: 0 }] },
          { ETag: '"version-1"' },
        ),
      )
      .mockResolvedValueOnce(json({ token: "csrf-current", headerName: "X-CSRF-TOKEN" }))
      .mockResolvedValueOnce(
        json({
          id: 9,
          usuarioId: 1,
          situacao: "FINALIZADA",
          criadoEm: "2026-12-01",
          pontuacao: score,
          classificacao: score < 30 ? "BAIXO" : score < 70 ? "MODERADO" : "ALTO",
          orientacoes: [],
          respostas: [],
        }),
      );
    vi.stubGlobal("fetch", fetcher);
    const form = await riskApi.questionnaire();
    const result = await riskApi.calculate(form, [{ perguntaId: 1, valor: false }]);
    expect(analysisView(result).pontuacao).toBe(score);
    const options = fetcher.mock.calls[2]![1] as RequestInit;
    expect(new Headers(options.headers).get("If-Match")).toBe('"version-1"');
    expect(new Headers(options.headers).get("X-CSRF-TOKEN")).toBe("csrf-current");
    expect(options.credentials).toBe("include");
    expect(JSON.parse(options.body as string)).toEqual({
      respostas: [{ perguntaId: 1, valor: false }],
    });
  },
);
it("submits login as form data with session cookies", async () => {
  const fetcher = vi
    .fn()
    .mockResolvedValueOnce(json({ token: "token", headerName: "X-CSRF-TOKEN" }))
    .mockResolvedValueOnce(new Response(null, { status: 204 }))
    .mockResolvedValueOnce(json({ id: 1, nome: "Teste" }));
  vi.stubGlobal("fetch", fetcher);
  await sessionApi.login("a+b@example.test", "password");
  const options = fetcher.mock.calls[1]![1] as RequestInit;
  expect(new Headers(options.headers).get("Content-Type")).toBe(
    "application/x-www-form-urlencoded",
  );
  expect(new URLSearchParams(options.body as string).get("email")).toBe("a+b@example.test");
});
it("propagates backend failures without a demo result", async () => {
  vi.stubGlobal(
    "fetch",
    vi
      .fn()
      .mockResolvedValue(
        new Response(JSON.stringify({ message: "Indisponível" }), { status: 503 }),
      ),
  );
  await expect(riskApi.questionnaire()).rejects.toMatchObject({ status: 503 });
});
