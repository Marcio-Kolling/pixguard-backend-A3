import { createFileRoute } from "@tanstack/react-router";
import { pageMeta } from "@/lib/page-meta";
import { AccountPanel } from "@/components/pixguard/account-panel";
export const Route = createFileRoute("/perfil")({
  head: () => pageMeta("Meu perfil", "Gerencie sua conta PixGuard."),
  component: AccountPanel,
});
