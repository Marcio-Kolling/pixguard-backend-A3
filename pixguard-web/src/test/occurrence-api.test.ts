import { afterEach, expect, it, vi } from "vitest";
import { occurrenceApi } from "@/services/api";
afterEach(() => vi.unstubAllGlobals());
const json = (v: unknown) => new Response(JSON.stringify(v));
const record = {
  id: 1,
  usuarioId: 2,
  tipoGolpeId: 3,
  status: "EM_ANALISE",
  data: "2026-11-30",
  valor: 12.5,
  descricao: "Descrição de teste",
};
it("loads all pages and translates backend identifiers and status", async () => {
  const fetcher = vi
    .fn()
    .mockResolvedValueOnce(json({ content: [record], totalPages: 2 }))
    .mockResolvedValueOnce(
      json({ content: [{ ...record, id: 2, status: "CONCLUIDA" }], totalPages: 2 }),
    );
  vi.stubGlobal("fetch", fetcher);
  const rows = await occurrenceApi.list();
  expect(rows).toHaveLength(2);
  expect(rows[0]).toMatchObject({ id: "1", tipoGolpeId: "3", status: "Em análise" });
  expect(rows[1]?.status).toBe("Concluída");
  expect(fetcher.mock.calls[1]?.[0]).toContain("page=1");
});
it.each([undefined, "1"])(
  "saves using backend enum, numeric type and fresh CSRF (%s)",
  async (id) => {
    const fetcher = vi
      .fn()
      .mockResolvedValueOnce(json({ token: "csrf", headerName: "X-CSRF-TOKEN" }))
      .mockResolvedValueOnce(json(record));
    vi.stubGlobal("fetch", fetcher);
    await occurrenceApi.save(
      {
        tipoGolpeId: "3",
        status: "Pendente",
        data: "2026-11-30",
        valor: 12.5,
        descricao: "Descrição de teste",
      },
      id,
    );
    const opts = fetcher.mock.calls[1]![1] as RequestInit;
    expect(opts.method).toBe(id ? "PUT" : "POST");
    expect(new Headers(opts.headers).get("X-CSRF-TOKEN")).toBe("csrf");
    expect(JSON.parse(opts.body as string)).toMatchObject({ tipoGolpeId: 3, status: "PENDENTE" });
    expect(opts.credentials).toBe("include");
  },
);
it("deletes with CSRF and accepts 204", async () => {
  const fetcher = vi
    .fn()
    .mockResolvedValueOnce(json({ token: "csrf", headerName: "X-CSRF-TOKEN" }))
    .mockResolvedValueOnce(new Response(null, { status: 204 }));
  vi.stubGlobal("fetch", fetcher);
  await occurrenceApi.remove("1");
  expect(fetcher.mock.calls[1]![1].method).toBe("DELETE");
});
it("does not return partial or demo data if a later page fails", async () => {
  vi.stubGlobal(
    "fetch",
    vi
      .fn()
      .mockResolvedValueOnce(json({ content: [record], totalPages: 2 }))
      .mockResolvedValueOnce(new Response(null, { status: 500 })),
  );
  await expect(occurrenceApi.list()).rejects.toMatchObject({ status: 500 });
});
