import type { ApiErrorBody } from "@/types/pixguard";
export class ApiError extends Error {
  constructor(
    public status: number,
    public body: ApiErrorBody,
  ) {
    super(body.message);
    this.name = "ApiError";
  }
}
export type RequestOptions = RequestInit & { onResponse?: (response: Response) => void };
export function createHttpClient(
  baseUrl: string | undefined,
  getAccessToken: () => string | undefined = () => undefined,
) {
  return async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
    if (!baseUrl?.trim())
      throw new ApiError(0, {
        code: "API_NOT_CONFIGURED",
        message: "A API Spring Boot ainda não foi configurada.",
      });
    const headers = new Headers(options.headers);
    headers.set("Accept", "application/json");
    if (options.body && !headers.has("Content-Type"))
      headers.set("Content-Type", "application/json");
    const token = getAccessToken();
    if (token) headers.set("Authorization", `Bearer ${token}`);
    let response: Response;
    const { onResponse, ...init } = options;
    try {
      response = await fetch(`${baseUrl.replace(/\/$/, "")}${path}`, {
        ...init,
        headers,
        credentials: "include",
      });
    } catch (error) {
      if (init.signal?.aborted) throw error;
      throw new ApiError(0, {
        code: "NETWORK_ERROR",
        message:
          "Não foi possível conectar ao servidor. Verifique se a API está disponível e tente novamente.",
      });
    }
    if (!response.ok) {
      let body: ApiErrorBody = {
        code: "HTTP_ERROR",
        message: `Falha na requisição (${response.status}).`,
      };
      try {
        const json: unknown = await response.json();
        if (
          json &&
          typeof json === "object" &&
          "message" in json &&
          typeof json.message === "string"
        ) {
          const record = json as Record<string, unknown>;
          const code = typeof record["code"] === "string" ? record["code"] : body.code;
          const fields = record["fieldErrors"];
          const fieldErrors =
            fields &&
            typeof fields === "object" &&
            !Array.isArray(fields) &&
            Object.values(fields).every((v) => typeof v === "string")
              ? (fields as Record<string, string>)
              : undefined;
          body = { code, message: json.message, ...(fieldErrors ? { fieldErrors } : {}) };
        }
      } catch {
        /* Non-JSON error response */
      }
      throw new ApiError(response.status, body);
    }
    onResponse?.(response);
    if (response.status === 204) return undefined as T;
    try {
      return (await response.json()) as T;
    } catch {
      throw new ApiError(response.status, {
        code: "INVALID_RESPONSE",
        message: "O servidor retornou uma resposta inválida.",
      });
    }
  };
}
export const http = createHttpClient(
  import.meta.env["VITE_API_BASE_URL"] || (import.meta.env.DEV ? "/" : undefined),
);
