export type Risk = "Baixo" | "Moderado" | "Alto";
export type OccurrenceStatus = "Em análise" | "Pendente" | "Concluída";
export interface User {
  id: string;
  nome: string;
  email: string;
  criadoEm: string;
}
export interface ScamType {
  id: string;
  slug: string;
  nome: string;
  categoria: string;
  resumo: string;
  descricao: string;
  sinais: string[];
  recomendacoes: string[];
  icon: "phone" | "shopping" | "user" | "qr" | "gift" | "bank";
}
export interface Occurrence {
  id: string;
  usuarioId: string;
  tipoGolpeId: string;
  descricao: string;
  data: string;
  valor: number;
  status: OccurrenceStatus;
}
export type OccurrenceInput = Omit<Occurrence, "id" | "usuarioId">;
export interface Question {
  id: string;
  texto: string;
  ordem: number;
}
export interface Answer {
  perguntaId: string;
  valor: boolean;
}
export interface AnswerRecord extends Answer {
  id: string;
  analiseId: string;
}
export interface Analysis {
  id: string;
  usuarioId: string;
  criadoEm: string;
  pontuacao: number;
  risco: Risk;
  orientacoes: string[];
  respostas: Answer[];
}
export interface AnalysisInput {
  respostas: Answer[];
}
export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}
export interface ApiErrorBody {
  message: string;
  code: string;
  fieldErrors?: Record<string, string>;
}
