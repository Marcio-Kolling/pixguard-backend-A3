import { createContext, useContext, useState, type ReactNode } from "react";
import { demoAnalyses, demoOccurrences, demoScams, demoUser } from "./data";
import type { Analysis, Occurrence, OccurrenceInput, ScamType, User } from "@/types/pixguard";
interface DemoContextValue {
  occurrences: Occurrence[];
  analyses: Analysis[];
  scams: ScamType[];
  user: User;
  signedIn: boolean;
  saveOccurrence: (data: OccurrenceInput, id?: string) => void;
  deleteOccurrence: (id: string) => void;
  addAnalysis: (analysis: Analysis) => void;
  saveScam: (scam: ScamType) => void;
  deleteScam: (id: string) => void;
  updateUser: (name: string, email: string) => void;
  setSignedIn: (value: boolean) => void;
}
const DemoContext = createContext<DemoContextValue | null>(null);
export function DemoProvider({ children }: { children: ReactNode }) {
  const [occurrences, setOccurrences] = useState(demoOccurrences);
  const [analyses, setAnalyses] = useState(demoAnalyses);
  const [scams, setScams] = useState(demoScams);
  const [user, setUser] = useState(demoUser);
  const [signedIn, setSignedIn] = useState(true);
  const saveOccurrence = (data: OccurrenceInput, id?: string) =>
    setOccurrences((items) =>
      id
        ? items.map((item) => (item.id === id ? { ...item, ...data } : item))
        : [{ ...data, id: `PG-${Date.now()}`, usuarioId: user.id }, ...items],
    );
  const saveScam = (scam: ScamType) =>
    setScams((items) =>
      items.some((item) => item.id === scam.id)
        ? items.map((item) => (item.id === scam.id ? scam : item))
        : [...items, scam],
    );
  return (
    <DemoContext.Provider
      value={{
        occurrences,
        analyses,
        scams,
        user,
        signedIn,
        saveOccurrence,
        deleteOccurrence: (id) => setOccurrences((items) => items.filter((item) => item.id !== id)),
        addAnalysis: (analysis) => setAnalyses((items) => [analysis, ...items]),
        saveScam,
        deleteScam: (id) => setScams((items) => items.filter((item) => item.id !== id)),
        updateUser: (nome, email) => setUser((current) => ({ ...current, nome, email })),
        setSignedIn,
      }}
    >
      {children}
    </DemoContext.Provider>
  );
}
export function useDemo() {
  const value = useContext(DemoContext);
  if (!value) throw new Error("O contexto demonstrativo não está disponível.");
  return value;
}
