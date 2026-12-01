import { createContext, useContext, type ReactNode } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { sessionApi, type SessionUser } from "@/services/api";
import { ApiError } from "@/services/http";
const sessionKey = ["session"];
function useSessionState() {
  const client = useQueryClient();
  const query = useQuery({
    queryKey: sessionKey,
    queryFn: async ({ signal }) => {
      try {
        return await sessionApi.me(signal);
      } catch (error) {
        if (error instanceof ApiError && error.status === 401) return null;
        throw error;
      }
    },
    retry: false,
    staleTime: 30_000,
  });
  async function setUser(user: SessionUser | null) {
    await client.cancelQueries({ queryKey: sessionKey });
    await client.cancelQueries({ queryKey: ["analyses"] });
    client.removeQueries({ queryKey: ["analyses"] });
    await client.cancelQueries({ queryKey: ["occurrences"] });
    client.removeQueries({ queryKey: ["occurrences"] });
    client.setQueryData(sessionKey, user);
  }
  return {
    user: query.data ?? null,
    pending: query.isPending,
    error: query.error,
    refresh: query.refetch,
    login: async (email: string, senha: string) => setUser(await sessionApi.login(email, senha)),
    logout: async () => {
      await sessionApi.logout();
      await setUser(null);
    },
    expire: () => setUser(null),
    update: async (nome: string, email: string) => {
      if (query.data) await setUser(await sessionApi.update(query.data.id, nome, email));
    },
  };
}
const SessionContext = createContext<ReturnType<typeof useSessionState> | null>(null);
export function SessionProvider({ children }: { children: ReactNode }) {
  const value = useSessionState();
  return <SessionContext.Provider value={value}>{children}</SessionContext.Provider>;
}
export function useSession() {
  const value = useContext(SessionContext);
  if (!value) throw new Error("Sessão indisponível.");
  return value;
}
