import { afterEach, describe, expect, it, vi } from "vitest";
import { ApiError, createHttpClient } from "@/services/http";
import type { Analysis } from "@/types/pixguard";
afterEach(() => vi.unstubAllGlobals());
describe("External API boundary", () => {
  it("does not contact an assumed backend when the API is unconfigured", async () => {
    const fetcher = vi.fn();
    vi.stubGlobal("fetch", fetcher);
    await expect(createHttpClient(undefined)("/api/ocorrencias")).rejects.toMatchObject({
      status: 0,
      body: { code: "API_NOT_CONFIGURED" },
    });
    expect(fetcher).not.toHaveBeenCalled();
  });
  it("uses the external score without calculating a local score from answers", async () => {
    const serverResult = {
      id: "real-analysis",
      usuarioId: "42",
      criadoEm: "2026-11-28T00:00:00Z",
      pontuacao: 23,
      risco: "Baixo",
      orientacoes: ["Orientação do servidor"],
      respostas: [{ perguntaId: "q1", valor: true }],
    };
    const fetcher = vi.fn().mockResolvedValue(
      new Response(JSON.stringify(serverResult), {
        status: 201,
        headers: { "Content-Type": "application/json" },
      }),
    );
    vi.stubGlobal("fetch", fetcher);
    const result = await createHttpClient("https://api.example.test/")<Analysis>("/api/analises", {
      method: "POST",
      body: JSON.stringify({ respostas: [{ perguntaId: "q1", valor: true }] }),
    });
    expect(result.pontuacao).toBe(23);
    expect(result.risco).toBe("Baixo");
    expect(fetcher).toHaveBeenCalledWith(
      "https://api.example.test/api/analises",
      expect.objectContaining({ method: "POST" }),
    );
  });
  it("handles a successful DELETE without reading nonexistent JSON", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(new Response(null, { status: 204 })));
    expect(
      await createHttpClient("https://api.example.test")("/api/ocorrencias/42", {
        method: "DELETE",
      }),
    ).toBeUndefined();
  });
  it("preserves an error response for the UI instead of returning demo data", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn().mockResolvedValue(
        new Response(
          JSON.stringify({
            code: "VALIDATION_ERROR",
            message: "Dados inválidos.",
            fieldErrors: { descricao: "Campo obrigatório." },
          }),
          { status: 400 },
        ),
      ),
    );
    await expect(
      createHttpClient("https://api.example.test")("/api/ocorrencias"),
    ).rejects.toMatchObject({
      status: 400,
      body: { code: "VALIDATION_ERROR", fieldErrors: { descricao: "Campo obrigatório." } },
    });
  });
});
