import { http, ApiError, type RequestOptions } from "./http";
import type {
  Analysis,
  Occurrence,
  OccurrenceInput,
  PageResponse,
  ScamType,
} from "@/types/pixguard";
export interface SessionUser {
  id: number;
  nome: string;
  email: string;
  perfil: "USUARIO" | "ADMIN";
  ativo: boolean;
  criadoEm: string;
}
export interface Questionnaire {
  versaoModelo: string;
  perguntas: { id: number; texto: string; ordem: number; versao: number }[];
  etag: string;
}
export interface ServerAnalysis {
  id: number;
  usuarioId: number;
  situacao: "RASCUNHO" | "FINALIZADA";
  criadoEm: string;
  pontuacao: number | null;
  classificacao: "BAIXO" | "MODERADO" | "ALTO" | null;
  orientacoes: string[];
  respostas: { perguntaId: number; valor: boolean }[];
}
// Every mutation obtains a token for the current cookie session. Never retry a write automatically.
async function sessionWrite<T>(path: string, options: RequestOptions): Promise<T> {
  const csrf = await http<{ token: string; headerName: string }>("/api/auth/csrf");
  const headers = new Headers(options.headers);
  headers.set(csrf.headerName, csrf.token);
  return http<T>(path, { ...options, headers });
}
export const sessionApi = {
  me: (signal?: AbortSignal) => http<SessionUser>("/api/auth/me", signal ? { signal } : {}),
  login: async (email: string, senha: string) => {
    await sessionWrite<void>("/api/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams({ email, senha }).toString(),
    });
    return sessionApi.me();
  },
  register: (nome: string, email: string, senha: string) =>
    sessionWrite<SessionUser>("/api/usuarios", {
      method: "POST",
      body: JSON.stringify({ nome, email, senha }),
    }),
  logout: () => sessionWrite<void>("/api/auth/logout", { method: "POST" }),
  update: (id: number, nome: string, email: string) =>
    sessionWrite<SessionUser>(`/api/usuarios/${id}`, {
      method: "PUT",
      body: JSON.stringify({ nome, email }),
    }),
};
export const riskApi = {
  questionnaire: async (signal?: AbortSignal): Promise<Questionnaire> => {
    let etag: string | null = null;
    const data = await http<Omit<Questionnaire, "etag">>("/api/perguntas/formulario", {
      ...(signal ? { signal } : {}),
      onResponse: (response) => {
        etag = response.headers.get("ETag");
      },
    });
    if (!etag || !data.perguntas?.length)
      throw new ApiError(0, {
        code: "INVALID_QUESTIONNAIRE",
        message: "Não foi possível carregar um questionário válido. Tente novamente.",
      });
    return { ...data, etag };
  },
  calculate: (form: Questionnaire, respostas: { perguntaId: number; valor: boolean }[]) =>
    sessionWrite<ServerAnalysis>("/api/analises/calcular", {
      method: "POST",
      headers: { "If-Match": form.etag },
      body: JSON.stringify({ respostas }),
    }),
  history: (page: number, signal?: AbortSignal) =>
    http<PageResponse<ServerAnalysis>>(
      `/api/analises?page=${page}&size=10`,
      signal ? { signal } : {},
    ),
};
export function analysisView(data: ServerAnalysis): Analysis {
  if (data.situacao !== "FINALIZADA" || data.pontuacao === null || data.classificacao === null)
    throw new ApiError(0, {
      code: "INVALID_ANALYSIS",
      message: "A análise ainda não foi finalizada.",
    });
  const labels = { BAIXO: "Baixo", MODERADO: "Moderado", ALTO: "Alto" } as const;
  return {
    id: String(data.id),
    usuarioId: String(data.usuarioId),
    criadoEm: data.criadoEm,
    pontuacao: data.pontuacao,
    risco: labels[data.classificacao],
    orientacoes: data.orientacoes,
    respostas: data.respostas.map((r) => ({ perguntaId: String(r.perguntaId), valor: r.valor })),
  };
}
export function errorMessage(error: unknown): string {
  if (error instanceof ApiError)
    return [error.message, ...Object.values(error.body.fieldErrors ?? {})].join(" ");
  return "Não foi possível concluir a operação. Tente novamente.";
}

const occurrenceStatuses = {
  EM_ANALISE: "Em análise",
  PENDENTE: "Pendente",
  CONCLUIDA: "Concluída",
} as const;
type ServerOccurrence = Omit<Occurrence, "id" | "usuarioId" | "tipoGolpeId" | "status"> & {
  id: number;
  usuarioId: number;
  tipoGolpeId: number;
  status: keyof typeof occurrenceStatuses;
};
function occurrenceView(o: ServerOccurrence): Occurrence {
  return {
    ...o,
    id: String(o.id),
    usuarioId: String(o.usuarioId),
    tipoGolpeId: String(o.tipoGolpeId),
    status: occurrenceStatuses[o.status],
  };
}
function occurrenceBody(input: OccurrenceInput) {
  return {
    ...input,
    tipoGolpeId: Number(input.tipoGolpeId),
    status:
      input.status === "Em análise"
        ? "EM_ANALISE"
        : input.status === "Pendente"
          ? "PENDENTE"
          : "CONCLUIDA",
  };
}
export const occurrenceApi = {
  // Load every server page before exposing local filters and totals.
  list: async (signal?: AbortSignal) => {
    const result: Occurrence[] = [];
    let page = 0;
    let pages = 1;
    do {
      const data = await http<PageResponse<ServerOccurrence>>(
        `/api/ocorrencias?page=${page}&size=100`,
        signal ? { signal } : {},
      );
      result.push(...data.content.map(occurrenceView));
      pages = data.totalPages;
      page++;
    } while (page < pages);
    return result;
  },
  types: async (signal?: AbortSignal) =>
    (
      await http<(Omit<ScamType, "id"> & { id: number })[]>(
        "/api/public/tipos-golpe",
        signal ? { signal } : {},
      )
    ).map((t) => ({ ...t, id: String(t.id) })),
  save: async (input: OccurrenceInput, id?: string) =>
    occurrenceView(
      await sessionWrite<ServerOccurrence>(
        id ? `/api/ocorrencias/${encodeURIComponent(id)}` : "/api/ocorrencias",
        { method: id ? "PUT" : "POST", body: JSON.stringify(occurrenceBody(input)) },
      ),
    ),
  remove: (id: string) =>
    sessionWrite<void>(`/api/ocorrencias/${encodeURIComponent(id)}`, { method: "DELETE" }),
};

export type LibraryScam = ScamType & { ativo: boolean; nivelPericulosidade: string | null };
type ServerScam = Omit<LibraryScam, "id"> & { id: number };
const scamView = (s: ServerScam): LibraryScam => ({ ...s, id: String(s.id) });
export const libraryApi = {
  list: async (signal?: AbortSignal) => {
    const all: LibraryScam[] = [];
    let page = 0,
      pages = 1;
    do {
      const data = await http<PageResponse<ServerScam>>(
        `/api/tipos-golpe?page=${page}&size=100`,
        signal ? { signal } : {},
      );
      all.push(...data.content.map(scamView));
      pages = data.totalPages;
      page++;
    } while (page < pages);
    return all;
  },
  detail: async (slug: string, signal?: AbortSignal) =>
    scamView(
      await http<ServerScam>(
        `/api/tipos-golpe/por-slug/${encodeURIComponent(slug)}`,
        signal ? { signal } : {},
      ),
    ),
  save: async (data: Omit<LibraryScam, "id">, id?: string) =>
    scamView(
      await sessionWrite<ServerScam>(
        id ? `/api/tipos-golpe/${encodeURIComponent(id)}` : "/api/tipos-golpe",
        { method: id ? "PUT" : "POST", body: JSON.stringify(data) },
      ),
    ),
  remove: (id: string) =>
    sessionWrite<void>(`/api/tipos-golpe/${encodeURIComponent(id)}`, { method: "DELETE" }),
};
