import { useState, type FormEvent } from "react";
import { Link } from "@tanstack/react-router";
import { Button } from "@/components/ui/button";
import { useSession } from "@/session/provider";
import { sessionApi, errorMessage } from "@/services/api";
export function AccountPanel({ home = false }: { home?: boolean }) {
  const session = useSession();
  const [register, setRegister] = useState(false),
    [pending, setPending] = useState(false),
    [message, setMessage] = useState("");
  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (pending) return;
    const data = new FormData(e.currentTarget);
    setPending(true);
    setMessage("");
    try {
      const nome = String(data.get("nome") ?? ""),
        email = String(data.get("email")),
        senha = String(data.get("senha") ?? "");
      if (session.user) {
        await session.update(nome, email);
        setMessage("Perfil atualizado.");
      } else if (register) {
        await sessionApi.register(nome, email, senha);
        setRegister(false);
        setMessage("Conta criada. Entre com seu e-mail e senha.");
      } else await session.login(email, senha);
    } catch (error) {
      setMessage(errorMessage(error));
    } finally {
      setPending(false);
    }
  }
  async function logout() {
    setPending(true);
    try {
      await session.logout();
      setMessage("");
    } catch (e) {
      setMessage(errorMessage(e));
    } finally {
      setPending(false);
    }
  }
  if (session.pending) return <p>Carregando sessão…</p>;
  if (session.error)
    return (
      <div role="alert">
        {errorMessage(session.error)}
        <Button onClick={() => void session.refresh()}>Tentar novamente</Button>
      </div>
    );
  if (home && session.user)
    return (
      <section className="panel mx-auto w-full max-w-xl space-y-5 p-8">
        <h1 className="text-2xl font-bold">Sua conta PixGuard</h1>
        <p className="text-sm text-muted-foreground">
          Você está conectado como {session.user.nome}.
        </p>
        <Button asChild className="w-full">
          <Link to="/analisador">Analisar uma situação</Link>
        </Button>
        <Button asChild variant="outline" className="w-full">
          <Link to="/ocorrencias">Minhas ocorrências</Link>
        </Button>
        <div className="flex items-center justify-between">
          <Link to="/perfil" className="text-sm text-primary">
            Meu perfil
          </Link>
          <Button variant="ghost" disabled={pending} onClick={() => void logout()}>
            Sair da conta
          </Button>
        </div>
        {message && <p role="status">{message}</p>}
      </section>
    );
  return (
    <section className="panel mx-auto max-w-xl w-full space-y-5 p-8">
      <h1 className="text-2xl font-bold">
        {session.user
          ? "Meu perfil"
          : register
            ? "Criar conta"
            : home
              ? "Entrar no PixGuard"
              : "Entrar"}
      </h1>
      {home && (
        <p className="text-sm text-muted-foreground">
          Acesse sua conta para analisar situações suspeitas e acompanhar suas ocorrências.
        </p>
      )}
      <form
        key={`${session.user?.id ?? "guest"}-${register}`}
        onSubmit={(e) => void submit(e)}
        className="space-y-4"
      >
        {(session.user || register) && (
          <label className="block">
            Nome
            <input className="field" name="nome" required defaultValue={session.user?.nome} />
          </label>
        )}
        <label className="block">
          E-mail
          <input
            className="field"
            name="email"
            type="email"
            autoComplete="email"
            required
            defaultValue={session.user?.email}
          />
        </label>
        {!session.user && (
          <label className="block">
            Senha
            <input
              className="field"
              name="senha"
              type="password"
              autoComplete={register ? "new-password" : "current-password"}
              required
              minLength={register ? 12 : 1}
            />
            {register && <span>Mínimo de 12 caracteres.</span>}
          </label>
        )}
        <Button className="w-full" disabled={pending} type="submit">
          {pending
            ? "Aguarde…"
            : session.user
              ? "Salvar perfil"
              : register
                ? "Criar conta"
                : home
                  ? "Entrar no PixGuard"
                  : "Entrar"}
        </Button>
      </form>
      {message && <p role="status">{message}</p>}
      {session.user ? (
        <div className="flex gap-4">
          <Link to="/analisador">Analisar uma situação</Link>
          <Button disabled={pending} onClick={() => void logout()}>
            Sair
          </Button>
        </div>
      ) : (
        <Button
          disabled={pending}
          variant="outline"
          onClick={() => {
            setRegister((v) => !v);
            setMessage("");
          }}
        >
          {register ? "Já tenho conta" : "Criar uma conta"}
        </Button>
      )}
    </section>
  );
}
