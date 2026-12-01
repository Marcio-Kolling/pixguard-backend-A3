import type { Analysis, Occurrence, Question, ScamType, User } from "@/types/pixguard";
export const demoUser: User = {
  id: "demo-user",
  nome: "Gabriel Silva",
  email: "gabriel.silva@exemplo.com",
  criadoEm: "2026-11-01",
};
export const demoScams: ScamType[] = [
  {
    id: "s1",
    slug: "falso-familiar",
    nome: "Falso familiar",
    categoria: "Engenharia social",
    resumo: "Uma mensagem de alguém conhecido. Um número que não é dele.",
    descricao:
      "O golpista usa a foto e o nome de uma pessoa próxima, diz que trocou de número e pede uma transferência urgente.",
    sinais: [
      "Número de telefone desconhecido",
      "Pedido de dinheiro com urgência",
      "Recusa em atender uma chamada de voz",
    ],
    recomendacoes: [
      "Ligue para o número que você já conhece.",
      "Confirme a identidade por outro canal.",
      "Não transfira antes de verificar.",
    ],
    icon: "phone",
  },
  {
    id: "s2",
    slug: "falsa-compra",
    nome: "Falsa compra",
    categoria: "Compras online",
    resumo: "Ofertas irresistíveis podem esconder lojas que não existem.",
    descricao:
      "Uma loja falsa anuncia produtos com preços muito abaixo do mercado e solicita pagamento via Pix, sem entregar o produto.",
    sinais: [
      "Preço muito abaixo do mercado",
      "Pagamento exclusivo por Pix",
      "Ausência de informações verificáveis da empresa",
    ],
    recomendacoes: [
      "Pesquise a reputação da loja.",
      "Confira o destinatário antes de pagar.",
      "Desconfie de promoções com prazo muito curto.",
    ],
    icon: "shopping",
  },
  {
    id: "s3",
    slug: "falsa-central",
    nome: "Falsa central bancária",
    categoria: "Engenharia social",
    resumo: "Seu banco não pede uma transferência para proteger sua conta.",
    descricao:
      "Criminosos fingem ser funcionários do banco e pedem uma transferência para uma suposta conta segura.",
    sinais: [
      "Pedido de senha ou código",
      "Transferência para uma conta de segurança",
      "Ligação que provoca medo e urgência",
    ],
    recomendacoes: [
      "Encerre a ligação.",
      "Entre em contato pelo aplicativo oficial do banco.",
      "Nunca compartilhe senhas ou códigos.",
    ],
    icon: "bank",
  },
  {
    id: "s4",
    slug: "qr-code-falso",
    nome: "QR Code adulterado",
    categoria: "Pagamentos",
    resumo: "O código parece certo, mas o dinheiro vai para outra pessoa.",
    descricao:
      "Um QR Code legítimo pode ser substituído por outro que direciona o pagamento a um destinatário diferente.",
    sinais: [
      "Nome do recebedor diferente do esperado",
      "Adesivo por cima do código original",
      "Código enviado por fonte desconhecida",
    ],
    recomendacoes: [
      "Confira o nome do destinatário.",
      "Confirme o código com o estabelecimento.",
      "Não pague se houver divergência.",
    ],
    icon: "qr",
  },
  {
    id: "s5",
    slug: "premio-falso",
    nome: "Prêmio falso",
    categoria: "Engenharia social",
    resumo: "Pagar uma taxa para receber um prêmio é um sinal de alerta.",
    descricao:
      "A vítima recebe uma mensagem sobre um prêmio e é instruída a pagar uma taxa via Pix para liberá-lo.",
    sinais: [
      "Sorteio do qual você não participou",
      "Cobrança antecipada para liberar prêmio",
      "Links desconhecidos",
    ],
    recomendacoes: [
      "Não pague taxas para resgatar prêmios.",
      "Verifique a promoção nos canais oficiais.",
      "Não forneça seus dados.",
    ],
    icon: "gift",
  },
  {
    id: "s6",
    slug: "comprovante-falso",
    nome: "Comprovante falso",
    categoria: "Pagamentos",
    resumo: "Uma imagem de comprovante não confirma o recebimento.",
    descricao:
      "O golpista apresenta um comprovante adulterado ou de agendamento como se a transferência já tivesse ocorrido.",
    sinais: [
      "Valor não aparece no saldo",
      "Comprovante com dados inconsistentes",
      "Pressão para entregar o produto",
    ],
    recomendacoes: [
      "Confira o saldo no aplicativo do banco.",
      "Não confie apenas em imagens.",
      "Entregue somente após confirmar o crédito.",
    ],
    icon: "user",
  },
];
export const demoOccurrences: Occurrence[] = Array.from({ length: 12 }, (_, i) => ({
  id: `PG-${String(1048 - i)}`,
  usuarioId: "demo-user",
  tipoGolpeId: ["s1", "s2", "s3", "s4", "s1", "s2", "s5", "s1", "s6", "s3", "s2", "s1"][i] ?? "s1",
  descricao:
    [
      "Recebi uma mensagem solicitando um Pix urgente de um número desconhecido.",
      "Compra em uma loja online sem confirmação de entrega.",
      "Ligação de uma suposta central solicitando transferência.",
    ][i % 3] ?? "Situação suspeita registrada.",
  data: `2026-11-${String(27 - i * 2).padStart(2, "0")}`,
  valor: [850, 1200, 2500, 350, 480, 890, 200, 1500, 600, 1800, 750, 120][i] ?? 100,
  status: i < 3 ? "Em análise" : i < 5 ? "Pendente" : "Concluída",
}));
export const demoQuestions: Question[] = [
  { id: "q1", ordem: 1, texto: "Alguém pediu que você fizesse um Pix com urgência?" },
  { id: "q2", ordem: 2, texto: "O contato veio de um número ou perfil desconhecido?" },
  { id: "q3", ordem: 3, texto: "A pessoa pediu para manter a transferência em segredo?" },
  { id: "q4", ordem: 4, texto: "O nome do destinatário é diferente do nome informado?" },
  {
    id: "q5",
    ordem: 5,
    texto: "Você recebeu uma oferta ou promessa de retorno muito acima do normal?",
  },
];
export const demoAnalyses: Analysis[] = Array.from({ length: 28 }, (_, i) => ({
  id: `AN-${200 - i}`,
  usuarioId: "demo-user",
  criadoEm: `2026-11-${String(28 - i).padStart(2, "0")}T10:30:00`,
  pontuacao: i < 5 ? 85 : i < 13 ? 45 : 15,
  risco: i < 5 ? "Alto" : i < 13 ? "Moderado" : "Baixo",
  orientacoes: [
    "Confirme a identidade do destinatário por um canal confiável.",
    "Não faça transferências sob pressão.",
  ],
  respostas: [],
}));
// A fixed educational fixture, not a client-side scoring engine. The real API owns scoring.
export const demoAnalysisResult = {
  pontuacao: 85,
  risco: "Alto" as const,
  orientacoes: [
    "Não realize a transferência antes de confirmar a identidade do contato.",
    "Entre em contato com a pessoa ou instituição por um canal oficial.",
    "Se já transferiu, avise seu banco imediatamente e preserve as evidências.",
  ],
};
