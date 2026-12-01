import { afterEach, expect, it, vi } from "vitest";
import { libraryApi } from "@/services/api";
afterEach(() => vi.unstubAllGlobals());
const json = (data: unknown) => new Response(JSON.stringify(data));
const item = {
  id: 9,
  slug: "teste",
  nome: "Teste",
  categoria: "Educação",
  resumo: "Resumo",
  descricao: "Descrição",
  icon: "phone" as const,
  ativo: true,
  nivelPericulosidade: "ALTO",
  sinais: ["Urgência"],
  recomendacoes: ["Verifique"],
};
it("loads the complete paginated catalog with numeric identifiers mapped for UI", async () => {
  const fetcher = vi
    .fn()
    .mockResolvedValueOnce(json({ content: [item], totalPages: 2 }))
    .mockResolvedValueOnce(json({ content: [{ ...item, id: 10 }], totalPages: 2 }));
  vi.stubGlobal("fetch", fetcher);
  expect((await libraryApi.list()).map((s) => s.id)).toEqual(["9", "10"]);
  expect(fetcher.mock.calls[1]![0]).toContain("page=1");
});
it("does not substitute fixtures or partial data after server failure", async () => {
  vi.stubGlobal(
    "fetch",
    vi
      .fn()
      .mockResolvedValueOnce(json({ content: [item], totalPages: 2 }))
      .mockResolvedValueOnce(new Response(null, { status: 500 })),
  );
  await expect(libraryApi.list()).rejects.toMatchObject({ status: 500 });
});
it("looks up a slug through the real detail endpoint", async () => {
  const fetcher = vi.fn().mockResolvedValueOnce(json(item));
  vi.stubGlobal("fetch", fetcher);
  expect(await libraryApi.detail("teste")).toMatchObject({ id: "9", slug: "teste" });
  expect(fetcher.mock.calls[0]![0]).toContain("/api/tipos-golpe/por-slug/teste");
});
it.each([undefined, "9"])("saves with session and fresh CSRF (%s)", async (id) => {
  const fetcher = vi
    .fn()
    .mockResolvedValueOnce(json({ token: "fresh", headerName: "X-CSRF-TOKEN" }))
    .mockResolvedValueOnce(json(item));
  vi.stubGlobal("fetch", fetcher);
  const { id: _, ...body } = item;
  await libraryApi.save(body, id);
  const options = fetcher.mock.calls[1]![1] as RequestInit;
  expect(options.method).toBe(id ? "PUT" : "POST");
  expect(options.credentials).toBe("include");
  expect(new Headers(options.headers).get("X-CSRF-TOKEN")).toBe("fresh");
  expect(JSON.parse(options.body as string)).toEqual(body);
});
it("preserves a deletion conflict without retrying the write", async () => {
  const fetcher = vi
    .fn()
    .mockResolvedValueOnce(json({ token: "fresh", headerName: "X-CSRF-TOKEN" }))
    .mockResolvedValueOnce(
      new Response(JSON.stringify({ code: "CONFLICT", message: "Tipo possui ocorrências." }), {
        status: 409,
      }),
    );
  vi.stubGlobal("fetch", fetcher);
  await expect(libraryApi.remove("9")).rejects.toMatchObject({ status: 409 });
  expect(fetcher).toHaveBeenCalledTimes(2);
  expect(fetcher.mock.calls[1]![1].method).toBe("DELETE");
});
