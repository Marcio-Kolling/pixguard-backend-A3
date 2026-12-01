import { useState } from "react";
import { createFileRoute, Link } from "@tanstack/react-router";
import {
  LifeBuoy,
  Landmark,
  FileText,
  Camera,
  LockKeyhole,
  ShieldCheck,
  ArrowUpRight,
  Info,
  ChevronDown,
  Check,
} from "lucide-react";
import { Checkbox } from "@/components/ui/checkbox";
import { Button } from "@/components/ui/button";
import { PageHeading } from "@/components/pixguard/common";
import { pageMeta } from "@/lib/page-meta";
export const Route = createFileRoute("/orientacoes")({
  head: () =>
    pageMeta(
      "Orientação pós-golpe",
      "Medidas educativas após uma suspeita de golpe no Pix, contato com o banco e informações sobre o MED.",
    ),
  component: Guidance,
});
const steps = [
  {
    title: "Entre em contato com seu banco",
    text: "Use o aplicativo ou um canal oficial da sua instituição. Informe a suspeita de fraude e peça orientações sobre a contestação da transferência.",
    icon: Landmark,
  },
  {
    title: "Pergunte sobre o MED",
    text: "Solicite ao seu banco a avaliação do Mecanismo Especial de Devolução. Faça isso o quanto antes e guarde o número de protocolo.",
    icon: ShieldCheck,
  },
  {
    title: "Preserve as evidências",
    text: "Guarde mensagens, números de telefone, links, comprovantes e informações da transação. Não publique seus dados pessoais.",
    icon: Camera,
  },
  {
    title: "Registre um boletim de ocorrência",
    text: "Procure a Polícia Civil ou a delegacia eletrônica do seu estado. Descreva os fatos e apresente as evidências disponíveis.",
    icon: FileText,
  },
  {
    title: "Reforce a segurança das suas contas",
    text: "Se compartilhou informações de acesso, altere suas senhas pelos canais oficiais e avise o banco. Ative a verificação em duas etapas quando disponível.",
    icon: LockKeyhole,
  },
];
function Guidance() {
  const [checked, setChecked] = useState<number[]>([]);
  const [expanded, setExpanded] = useState<number | null>(0);
  const questions = [
    {
      q: "O que é o Mecanismo Especial de Devolução (MED)?",
      a: "É um mecanismo do Pix voltado a situações de suspeita de fraude e falhas operacionais. A solicitação e a análise são feitas pelas instituições financeiras envolvidas, conforme as regras do Banco Central.",
    },
    {
      q: "O MED garante que o dinheiro será devolvido?",
      a: "Não. A instituição avalia o caso, e a recuperação depende das condições previstas nas regras e dos recursos disponíveis. A devolução pode ser parcial ou não ocorrer.",
    },
    {
      q: "O MED resolve desacordos comerciais?",
      a: "O MED não substitui os canais de atendimento ao consumidor nem é destinado, em regra, a desacordos comerciais. Explique a situação ao banco para receber a orientação adequada.",
    },
    {
      q: "O PixGuard pode abrir uma solicitação de MED?",
      a: "Não. O PixGuard é uma ferramenta educativa. Não acessa contas bancárias, não abre pedidos de MED e não registra boletins oficiais.",
    },
  ];
  return (
    <>
      <PageHeading
        title="Orientação pós-golpe"
        description="Respire. Você não precisa enfrentar essa situação sem orientação."
      />
      <div className="mb-7 flex gap-3 rounded-md border border-warning/20 bg-warning-soft p-4">
        <Info className="mt-0.5 size-5 shrink-0 text-warning" />
        <p className="text-sm leading-relaxed">
          Se você suspeita de fraude,{" "}
          <strong>entre em contato imediatamente com seu banco por um canal oficial.</strong> O
          PixGuard não realiza procedimentos bancários nem garante devoluções.
        </p>
      </div>
      <div className="grid items-start gap-8 lg:grid-cols-[1.35fr_1fr]">
        <section>
          <div className="mb-5 flex items-center justify-between">
            <h2 className="section-title">Primeiras medidas</h2>
            <span className="text-xs font-medium text-primary">
              {checked.length} de {steps.length} concluídas
            </span>
          </div>
          <div className="mb-6 h-1.5 overflow-hidden rounded-full bg-muted">
            <div
              className={`h-full bg-primary ${["w-0", "w-1/5", "w-2/5", "w-3/5", "w-4/5", "w-full"][checked.length]}`}
            />
          </div>
          <div className="divide-y">
            {steps.map((s, i) => (
              <div key={s.title} className="flex gap-4 py-6 first:pt-0">
                <span className="flex size-10 shrink-0 items-center justify-center rounded-lg bg-accent text-primary">
                  <s.icon className="size-5" />
                </span>
                <div className="flex-1">
                  <label
                    htmlFor={`step-${i}`}
                    className={`text-sm font-semibold ${checked.includes(i) ? "text-muted-foreground line-through" : ""}`}
                  >
                    {i + 1}. {s.title}
                  </label>
                  <p className="mt-2 text-xs leading-relaxed text-muted-foreground">{s.text}</p>
                </div>
                <Checkbox
                  id={`step-${i}`}
                  checked={checked.includes(i)}
                  onCheckedChange={(value) =>
                    setChecked((items) =>
                      value === true ? [...items, i] : items.filter((n) => n !== i),
                    )
                  }
                  aria-label={`Concluir: ${s.title}`}
                  className="mt-1"
                />
              </div>
            ))}
          </div>
          {checked.length === steps.length && (
            <p
              className="mt-3 flex items-center gap-2 text-sm font-medium text-primary"
              role="status"
            >
              <Check className="size-4" />
              Checklist concluído nesta sessão.
            </p>
          )}
          <p className="mt-4 text-xs text-muted-foreground">
            As marcações são pessoais e temporárias; não representam solicitações oficiais.
          </p>
        </section>
        <div>
          <section className="panel p-6">
            <div className="mb-5 flex size-11 items-center justify-center rounded-lg bg-info-soft text-info">
              <LifeBuoy className="size-6" />
            </div>
            <h2 className="section-title">Entenda o MED</h2>
            <div className="mt-4 divide-y">
              {questions.map((q, i) => (
                <div key={q.q}>
                  <Button
                    variant="ghost"
                    className="h-auto w-full justify-between whitespace-normal px-0 py-4 text-left text-sm"
                    aria-expanded={expanded === i}
                    aria-controls={`med-${i}`}
                    onClick={() => setExpanded(expanded === i ? null : i)}
                  >
                    {q.q}
                    <ChevronDown
                      className={`shrink-0 transition-transform ${expanded === i ? "rotate-180" : ""}`}
                    />
                  </Button>
                  {expanded === i && (
                    <p
                      id={`med-${i}`}
                      className="pb-4 text-xs leading-relaxed text-muted-foreground"
                    >
                      {q.a}
                    </p>
                  )}
                </div>
              ))}
            </div>
            <a
              href="https://www.bcb.gov.br/estabilidadefinanceira/pix"
              target="_blank"
              rel="noopener noreferrer"
              className="mt-5 flex items-center gap-2 text-xs font-semibold text-primary"
            >
              Informações oficiais do Banco Central
              <ArrowUpRight className="size-4" />
            </a>
          </section>
          <div className="mt-6 border-t pt-6">
            <h3 className="text-sm font-semibold">Mantenha suas informações organizadas</h3>
            <p className="mt-2 text-xs leading-relaxed text-muted-foreground">
              Registre a situação no PixGuard para acompanhar suas anotações. Isso não substitui o
              registro oficial.
            </p>
            <Button variant="outline" asChild className="mt-4">
              <Link to="/ocorrencias">
                <FileText />
                Minhas ocorrências
              </Link>
            </Button>
          </div>
        </div>
      </div>
    </>
  );
}
