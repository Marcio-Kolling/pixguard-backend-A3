import { act, renderHook, cleanup } from "@testing-library/react";
import { QueryClient, QueryClientProvider, focusManager } from "@tanstack/react-query";
import { afterEach, expect, it, vi } from "vitest";
import type { ReactNode } from "react";
import { useOccurrenceRecords } from "@/services/use-occurrence-records";
import { occurrenceApi } from "@/services/api";
afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
  vi.useRealTimers();
  focusManager.setFocused(undefined);
});
it("refreshes remote changes while visible and pauses during editing", async () => {
  vi.useFakeTimers();
  focusManager.setFocused(true);
  const record = {
    id: "1",
    usuarioId: "1",
    tipoGolpeId: "1",
    descricao: "Alteração feita no Android",
    data: "2026-12-01",
    valor: 23,
    status: "Pendente" as const,
  };
  const list = vi
    .spyOn(occurrenceApi, "list")
    .mockResolvedValueOnce([])
    .mockResolvedValue([record]);
  const client = new QueryClient({ defaultOptions: { queries: { retry: false, gcTime: 0 } } });
  const wrapper = ({ children }: { children: ReactNode }) => (
    <QueryClientProvider client={client}>{children}</QueryClientProvider>
  );
  const hook = renderHook(({ syncing }) => useOccurrenceRecords(1, syncing), {
    wrapper,
    initialProps: { syncing: true },
  });
  await act(async () => {
    await vi.advanceTimersByTimeAsync(10);
  });
  expect(hook.result.current.data).toEqual([]);
  await act(async () => {
    await vi.advanceTimersByTimeAsync(5010);
  });
  expect(hook.result.current.data).toEqual([record]);
  hook.rerender({ syncing: false });
  const calls = list.mock.calls.length;
  await act(async () => {
    await vi.advanceTimersByTimeAsync(10000);
  });
  expect(list).toHaveBeenCalledTimes(calls);
  hook.unmount();
  client.clear();
});
