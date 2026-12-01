import { createFileRoute } from "@tanstack/react-router";
import { ShieldCheck } from "lucide-react";
import { AccountPanel } from "@/components/pixguard/account-panel";
import { pageMeta } from "@/lib/page-meta";
export const Route = createFileRoute("/")({
  head: () =>
    pageMeta("Entrar", "Entre no PixGuard para analisar riscos e acompanhar suas ocorrências."),
  component: Home,
});
function Home() {
  return (
    <div className="mx-auto grid w-full max-w-5xl items-center gap-10 py-8 lg:grid-cols-2 lg:gap-20">
      <section className="space-y-5">
        <span className="inline-flex rounded-2xl bg-accent p-4 text-primary">
          <ShieldCheck className="size-10" aria-hidden="true" />
        </span>
        <p className="text-xs font-semibold uppercase tracking-widest text-primary">
          Informação é proteção
        </p>
        <h2 className="text-3xl font-bold leading-tight sm:text-4xl">
          Mais consciência.
          <br />
          Mais segurança com Pix.
        </h2>
        <p className="max-w-md text-base leading-relaxed text-muted-foreground">
          Reconheça sinais de golpes, avalie situações suspeitas e organize seus registros em um só
          lugar.
        </p>
      </section>
      <AccountPanel home />
    </div>
  );
}
