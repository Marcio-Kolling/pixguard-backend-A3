import { useState, useRef, type FormEvent } from "react";
import { toast } from "sonner";
import { LoaderCircle } from "lucide-react";
import { useQueryClient } from "@tanstack/react-query";
import { libraryApi, errorMessage, type LibraryScam } from "@/services/api";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogDescription,
} from "@/components/ui/dialog";

export function ScamEditor({ scam, onClose }: { scam: LibraryScam | null; onClose: () => void }) {
  const client = useQueryClient();
  const lock = useRef(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (lock.current) return;
    const data = new FormData(e.currentTarget);
    const nome = String(data.get("nome")).trim();
    const slug =
      scam?.slug ??
      nome
        .normalize("NFD")
        .replace(/[\u0300-\u036f]/g, "")
        .toLowerCase()
        .replace(/[^a-z0-9]+/g, "-")
        .replace(/^-|-$/g, "");
    if (!slug) {
      setError("Escolha um título único para este conteúdo.");
      return;
    }
    setBusy(true);
    lock.current = true;
    setError("");
    try {
      await libraryApi.save(
        {
          ativo: scam?.ativo ?? true,
          nivelPericulosidade: scam?.nivelPericulosidade ?? null,
          slug,
          nome,
          categoria: String(data.get("categoria")),
          resumo: String(data.get("resumo")),
          descricao: String(data.get("descricao")),
          sinais: String(data.get("sinais"))
            .split("\n")
            .map((line) => line.trim())
            .filter(Boolean),
          recomendacoes: String(data.get("recomendacoes"))
            .split("\n")
            .map((line) => line.trim())
            .filter(Boolean),
          icon: scam?.icon ?? "phone",
        },
        scam?.id,
      );
      await client.invalidateQueries({ queryKey: ["library"] });
      await client.invalidateQueries({ queryKey: ["occurrence-types"] });
      toast.success("Conteúdo salvo.");
      onClose();
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      lock.current = false;
      setBusy(false);
    }
  }
  return (
    <Dialog
      open
      onOpenChange={(open) => {
        if (!open && !busy) onClose();
      }}
    >
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{scam ? "Editar conteúdo" : "Novo conteúdo educativo"}</DialogTitle>
          <DialogDescription>
            Publique orientações educativas para os usuários do PixGuard.
          </DialogDescription>
        </DialogHeader>
        <form className="space-y-4" onSubmit={submit}>
          {[
            { name: "nome", label: "Título", value: scam?.nome },
            { name: "resumo", label: "Resumo", value: scam?.resumo },
          ].map((f) => (
            <div key={f.name}>
              <label className="field-label" htmlFor={`scam-${f.name}`}>
                {f.label}
              </label>
              <input
                id={`scam-${f.name}`}
                className="field"
                name={f.name}
                defaultValue={f.value}
                maxLength={f.name === "nome" ? 120 : 300}
                required
              />
            </div>
          ))}
          <div>
            <label htmlFor="scam-category" className="field-label">
              Categoria
            </label>
            <input
              maxLength={80}
              required
              id="scam-category"
              className="field"
              name="categoria"
              defaultValue={scam?.categoria ?? "Engenharia social"}
            />
          </div>
          {[
            { name: "descricao", label: "Descrição", value: scam?.descricao },
            {
              name: "sinais",
              label: "Sinais de alerta (um por linha)",
              value: scam?.sinais.join("\n"),
            },
            {
              name: "recomendacoes",
              label: "Recomendações (uma por linha)",
              value: scam?.recomendacoes.join("\n"),
            },
          ].map((f) => (
            <div key={f.name}>
              <label className="field-label" htmlFor={`scam-${f.name}`}>
                {f.label}
              </label>
              <textarea
                id={`scam-${f.name}`}
                className="field min-h-20"
                name={f.name}
                defaultValue={f.value}
                required
              />
            </div>
          ))}
          {error && (
            <p role="alert" className="text-sm text-danger">
              {error}
            </p>
          )}

          <div className="flex justify-end gap-3">
            <Button type="button" disabled={busy} variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button disabled={busy} type="submit">
              {busy && <LoaderCircle className="animate-spin" />}Salvar conteúdo
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}
