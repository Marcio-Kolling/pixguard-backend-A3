import { useSession } from "@/session/provider";
import { useState, type ReactNode } from "react";
import { Link, useRouterState } from "@tanstack/react-router";
import {
  LayoutDashboard,
  ScanLine,
  FileText,
  BookOpen,
  LifeBuoy,
  UserRound,
  ChevronDown,
  ChevronRight,
  Bell,
  Menu,
  ShieldCheck,
  ArrowUpRight,
  X,
} from "lucide-react";
import { Button } from "@/components/ui/button";
import { Brand } from "./common";
const navigation = [
  { to: "/", label: "Início", icon: LayoutDashboard },
  { to: "/analisador", label: "Analisador de risco", icon: ScanLine },
  { to: "/ocorrencias", label: "Ocorrências", icon: FileText },
  { to: "/biblioteca", label: "Biblioteca de golpes", icon: BookOpen },
  { to: "/orientacoes", label: "Orientação pós-golpe", icon: LifeBuoy },
] as const;
export function AppShell({ children }: { children: ReactNode }) {
  const [open, setOpen] = useState(false);
  const [notifications, setNotifications] = useState(false);
  const session = useSession();
  const user = session.user ?? { nome: "Entrar" };
  const pathname = useRouterState({ select: (state) => state.location.pathname });
  const title =
    navigation.find((item) => (item.to === "/" ? pathname === "/" : pathname.startsWith(item.to)))
      ?.label ?? "Meu perfil";
  if (pathname === "/")
    return (
      <div className="flex min-h-screen flex-col bg-background">
        <a href="#main-content" className="sr-only focus:not-sr-only">
          Ir para o conteúdo
        </a>
        <header className="border-b bg-card">
          <div className="mx-auto flex max-w-6xl items-center justify-between gap-4 px-6 py-5">
            <Link to="/" aria-label="PixGuard início">
              <Brand />
            </Link>
            <Link to="/biblioteca" className="text-sm font-medium text-primary">
              Conheça os golpes
            </Link>
          </div>
        </header>
        <main id="main-content" className="flex flex-1 items-center px-6 py-8">
          {children}
        </main>
        <footer className="border-t px-6 py-5 text-center text-xs text-muted-foreground">
          PixGuard · Plataforma educativa. Não realiza operações bancárias.
        </footer>
      </div>
    );
  return (
    <>
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:top-2 focus:left-2 focus:z-50 focus:bg-card focus:p-3"
      >
        Ir para o conteúdo
      </a>
      {open && <div className="mobile-scrim" onClick={() => setOpen(false)} />}
      <aside className={`app-sidebar ${open ? "is-open" : ""}`} aria-label="Menu principal">
        <div className="px-6 pt-8 pb-9">
          <Link to="/" onClick={() => setOpen(false)}>
            <Brand />
          </Link>
        </div>
        <div className="px-6 pb-3 kicker">Seu espaço de proteção</div>
        <nav className="space-y-1 px-3">
          {navigation.map((item) => (
            <Link
              key={item.to}
              to={item.to}
              onClick={() => setOpen(false)}
              className={`sidebar-link ${(item.to === "/" ? pathname === "/" : pathname.startsWith(item.to)) ? "active" : ""}`}
            >
              <item.icon className="size-[18px]" />
              {item.label}
            </Link>
          ))}
        </nav>
        <div className="mx-6 mt-6 border-t border-navy-foreground/10 pt-5">
          <p className="kicker mb-3">Minha conta</p>
          <Link
            to="/perfil"
            onClick={() => setOpen(false)}
            className={`sidebar-link -mx-3 ${pathname === "/perfil" ? "active" : ""}`}
          >
            <UserRound className="size-[18px]" />
            Meu perfil
          </Link>
        </div>
        <div className="mt-auto px-5 pb-5">
          <div className="border-t border-navy-foreground/10 pt-5">
            <ShieldCheck className="mb-3 size-6 text-primary" />
            <p className="text-[13px] font-semibold">Informação é proteção.</p>
            <p className="mt-2 text-xs leading-relaxed text-sidebar-subtle">
              Conheça os sinais de alerta e faça escolhas mais seguras.
            </p>
            <Link
              to="/biblioteca"
              className="mt-3 flex items-center gap-1.5 text-xs font-medium text-primary"
            >
              Explore a biblioteca <ArrowUpRight className="size-3.5" />
            </Link>
          </div>
          <div className="mt-7 flex items-center justify-between text-[10px] text-sidebar-subtle">
            <Link
              to="/projeto"
              onClick={() => setOpen(false)}
              title="Arquitetura e contrato da API"
            >
              Sobre o projeto
            </Link>
            <span>Projeto acadêmico</span>
          </div>
        </div>
      </aside>
      <div className="app-main">
        <header className="relative flex h-[76px] items-center justify-between gap-3 border-b bg-card px-5 md:px-9">
          <div className="flex items-center gap-3">
            <Button
              variant="ghost"
              size="icon"
              aria-label="Abrir menu"
              className="md:hidden"
              onClick={() => setOpen(!open)}
            >
              <Menu />
            </Button>
            <span className="hidden text-xs text-muted-foreground sm:inline">Meu espaço</span>
            <ChevronRight className="hidden size-3.5 text-muted-foreground sm:block" />
            <span className="text-xs font-medium">{title}</span>
          </div>
          <div className="flex items-center gap-4 md:gap-6">
            <Button
              variant="ghost"
              size="icon"
              aria-label="Notificações"
              title="Notificações"
              onClick={() => setNotifications(!notifications)}
              className="relative"
            >
              <Bell className="text-muted-foreground" />
              <span className="absolute top-2 right-2 size-1.5 rounded-full bg-primary" />
            </Button>
            <Link to="/perfil" className="flex items-center gap-2.5 border-l pl-4 md:pl-6">
              <span className="flex size-8 shrink-0 items-center justify-center rounded-full bg-accent text-xs font-semibold text-primary">
                {user.nome
                  .split(" ")
                  .map((n) => n.charAt(0))
                  .slice(0, 2)
                  .join("")}
              </span>
              <span className="hidden text-xs font-semibold lg:block">{user.nome}</span>
              <ChevronDown className="hidden size-3.5 text-muted-foreground lg:block" />
            </Link>
          </div>
          {notifications && (
            <div className="panel absolute top-16 right-5 z-30 w-[min(350px,calc(100vw-2rem))] p-5">
              <div className="mb-3 flex items-center justify-between">
                <h2 className="section-title">Notificações</h2>
                <Button
                  size="icon"
                  variant="ghost"
                  aria-label="Fechar notificações"
                  onClick={() => setNotifications(false)}
                >
                  <X />
                </Button>
              </div>
              <p className="text-sm">Nenhuma notificação disponível.</p>
              <p className="mt-2 text-xs text-muted-foreground">
                Nenhum alerta bancário real é monitorado pelo PixGuard.
              </p>
            </div>
          )}
        </header>
        <main id="main-content" className="page-content">
          {children}
        </main>
        <footer className="mx-5 flex flex-wrap justify-between gap-2 border-t py-5 text-[10px] text-muted-foreground md:mx-9">
          <span>PixGuard · Mais consciência, mais segurança.</span>
          <span>Plataforma educativa. Não realiza operações bancárias.</span>
        </footer>
      </div>
    </>
  );
}
