import type { ReactNode } from "react";
import {
  ShieldCheck,
  ArrowUpRight,
  Phone,
  ShoppingBag,
  Landmark,
  QrCode,
  Gift,
  UserRound,
  Search,
} from "lucide-react";
import type { Risk, OccurrenceStatus, ScamType } from "@/types/pixguard";
export const money = (value: number) =>
  new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" }).format(value);
export const dateLabel = (value: string) =>
  new Date(`${value.slice(0, 10)}T12:00:00`).toLocaleDateString("pt-BR");
export const scamIcons = {
  phone: Phone,
  shopping: ShoppingBag,
  bank: Landmark,
  qr: QrCode,
  gift: Gift,
  user: UserRound,
};
export function ScamIcon({
  scam,
  className = "size-5",
}: {
  scam: Pick<ScamType, "icon">;
  className?: string;
}) {
  const Icon = scamIcons[scam.icon];
  return <Icon className={className} />;
}
export function Brand() {
  return (
    <div className="flex items-center gap-2.5">
      <div className="flex size-9 items-center justify-center rounded-lg bg-primary">
        <ShieldCheck className="size-6 text-primary-foreground" />
      </div>
      <span className="text-[23px] font-bold">
        Pix<span className="text-primary">Guard</span>
        <span className="ml-0.5 text-primary">.</span>
      </span>
    </div>
  );
}
export function PageHeading({
  title,
  description,
  children,
}: {
  title: string;
  description: string;
  children?: ReactNode;
}) {
  return (
    <div className="page-heading">
      <div>
        <h1>{title}</h1>
        <p>{description}</p>
      </div>
      {children}
    </div>
  );
}
export function RiskBadge({ risk }: { risk: Risk }) {
  return <span className={`risk-pill risk-${risk}`}>{risk}</span>;
}
export function StatusBadge({ status }: { status: OccurrenceStatus }) {
  return (
    <span
      className={`risk-pill ${status === "Em análise" ? "status-analysis" : status === "Pendente" ? "status-pending" : "status-done"}`}
    >
      {status}
    </span>
  );
}
export function EmptyState({ title, description }: { title: string; description: string }) {
  return (
    <div className="py-14 text-center">
      <Search className="mx-auto mb-3 size-8 text-muted-foreground" />
      <h3 className="font-semibold">{title}</h3>
      <p className="mt-2 text-sm text-muted-foreground">{description}</p>
    </div>
  );
}
export function DemoNote({ children }: { children?: ReactNode }) {
  return (
    <p className="text-xs leading-relaxed text-muted-foreground">
      {children ??
        "Dados demonstrativos. As alterações são temporárias e serão descartadas ao recarregar a página."}
    </p>
  );
}
