import { useState } from "react"
import { toast } from "sonner"
import { Button } from "@/components/ui/button"
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { useApi } from "@/auth/useApi"
import { mensagemDeErro } from "@/lib/erros"

export function TrocarSenhaDialog({
  open,
  onOpenChange,
}: {
  open: boolean
  onOpenChange: (o: boolean) => void
}) {
  const api = useApi()
  const [atual, setAtual] = useState("")
  const [nova, setNova] = useState("")
  const [salvando, setSalvando] = useState(false)

  async function salvar() {
    if (nova.length < 6) {
      toast.error("Senha muito curta", { description: "A nova senha deve ter ao menos 6 caracteres." })
      return
    }
    setSalvando(true)
    try {
      await api.trocarSenha(atual, nova)
      toast.success("Senha alterada com sucesso")
      setAtual("")
      setNova("")
      onOpenChange(false)
    } catch (e) {
      toast.error("Não foi possível trocar a senha", { description: mensagemDeErro(e) })
    } finally {
      setSalvando(false)
    }
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Trocar senha</DialogTitle>
          <DialogDescription>Informe a senha atual e a nova senha.</DialogDescription>
        </DialogHeader>
        <div className="space-y-3">
          <div className="space-y-1.5">
            <Label htmlFor="atual">Senha atual</Label>
            <Input id="atual" type="password" value={atual} onChange={(e) => setAtual(e.target.value)} />
          </div>
          <div className="space-y-1.5">
            <Label htmlFor="nova">Nova senha</Label>
            <Input id="nova" type="password" value={nova} onChange={(e) => setNova(e.target.value)} />
          </div>
        </div>
        <DialogFooter>
          <Button onClick={salvar} disabled={salvando}>
            {salvando ? "Salvando…" : "Salvar"}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  )
}
