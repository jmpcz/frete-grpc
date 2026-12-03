import { useState, type ChangeEvent } from "react"
import { toast } from "sonner"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { Separator } from "@/components/ui/separator"
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select"
import { useApi } from "@/auth/useApi"
import { type Cotacao, type DadosPacote } from "@/lib/api"
import { brl } from "@/lib/format"
import { mensagemDeErro } from "@/lib/erros"

const campos = {
  item: "Notebook",
  quantidade: "1",
  destinatario: "Maria Silva",
  cepOrigem: "74000000",
  cepDestino: "01000000",
  modalidade: "EXPRESSO",
  pesoGramas: "2200",
  comprimentoCm: "40",
  larguraCm: "30",
  alturaCm: "8",
  valorDeclarado: "7500",
}

export function NovoPedidoPage({ onCriado }: { onCriado: () => void }) {
  const api = useApi()
  const [form, setForm] = useState({ ...campos })
  const [cotacao, setCotacao] = useState<Cotacao | null>(null)
  const [calculando, setCalculando] = useState(false)
  const [confirmando, setConfirmando] = useState(false)

  const set = (k: keyof typeof campos) => (e: ChangeEvent<HTMLInputElement>) =>
    setForm((f) => ({ ...f, [k]: e.target.value }))

  function dadosPacote(): DadosPacote {
    return {
      cepOrigem: form.cepOrigem,
      cepDestino: form.cepDestino,
      modalidade: form.modalidade,
      pesoGramas: Number(form.pesoGramas),
      comprimentoCm: Number(form.comprimentoCm),
      larguraCm: Number(form.larguraCm),
      alturaCm: Number(form.alturaCm),
      valorDeclaradoCentavos: form.valorDeclarado ? Math.round(Number(form.valorDeclarado) * 100) : 0,
    }
  }

  async function calcular() {
    setCalculando(true)
    try {
      setCotacao(await api.cotar(dadosPacote()))
    } catch (e) {
      toast.error("Não foi possível cotar", { description: mensagemDeErro(e) })
    } finally {
      setCalculando(false)
    }
  }

  async function confirmar() {
    setConfirmando(true)
    try {
      const p = await api.criarPedido({
        ...dadosPacote(),
        item: form.item,
        quantidade: Number(form.quantidade),
        destinatario: form.destinatario,
      })
      toast.success("Pedido criado!", {
        description: `${p.item ?? form.item} · ${brl(p.valorFreteCentavos)} · prazo ${p.prazoDiasUteis} dia(s)`,
      })
      setCotacao(null)
      onCriado()
    } catch (e) {
      toast.error("Não foi possível criar o pedido", { description: mensagemDeErro(e) })
    } finally {
      setConfirmando(false)
    }
  }

  return (
    <div className="grid gap-6 lg:grid-cols-[1.1fr_1fr]">
      <Card>
        <CardHeader>
          <CardTitle>Simular envio</CardTitle>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div className="col-span-2 space-y-1.5">
              <Label>Item</Label>
              <Input value={form.item} onChange={set("item")} />
            </div>
            <div className="col-span-2 space-y-1.5">
              <Label>Destinatário</Label>
              <Input value={form.destinatario} onChange={set("destinatario")} />
            </div>
            <div className="space-y-1.5">
              <Label>Quantidade</Label>
              <Input type="number" value={form.quantidade} onChange={set("quantidade")} />
            </div>
            <div className="space-y-1.5">
              <Label>Modalidade</Label>
              <Select value={form.modalidade} onValueChange={(v) => setForm((f) => ({ ...f, modalidade: v ?? "" }))}>
                <SelectTrigger>
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="ECONOMICO">Econômico</SelectItem>
                  <SelectItem value="EXPRESSO">Expresso</SelectItem>
                  <SelectItem value="MESMO_DIA">Mesmo dia</SelectItem>
                </SelectContent>
              </Select>
            </div>
            <div className="space-y-1.5">
              <Label>CEP origem</Label>
              <Input value={form.cepOrigem} onChange={set("cepOrigem")} />
            </div>
            <div className="space-y-1.5">
              <Label>CEP destino</Label>
              <Input value={form.cepDestino} onChange={set("cepDestino")} />
            </div>
            <div className="space-y-1.5">
              <Label>Peso (g)</Label>
              <Input type="number" value={form.pesoGramas} onChange={set("pesoGramas")} />
            </div>
            <div className="space-y-1.5">
              <Label>Valor declarado (R$)</Label>
              <Input type="number" value={form.valorDeclarado} onChange={set("valorDeclarado")} />
            </div>
            <div className="space-y-1.5">
              <Label>Comprimento (cm)</Label>
              <Input type="number" value={form.comprimentoCm} onChange={set("comprimentoCm")} />
            </div>
            <div className="space-y-1.5">
              <Label>Largura (cm)</Label>
              <Input type="number" value={form.larguraCm} onChange={set("larguraCm")} />
            </div>
            <div className="space-y-1.5">
              <Label>Altura (cm)</Label>
              <Input type="number" value={form.alturaCm} onChange={set("alturaCm")} />
            </div>
          </div>
          <Button className="w-full" onClick={calcular} disabled={calculando}>
            {calculando ? "Calculando…" : "Calcular frete"}
          </Button>
        </CardContent>
      </Card>

      <Card className={cotacao ? "" : "opacity-60"}>
        <CardHeader>
          <CardTitle>Cotação</CardTitle>
        </CardHeader>
        <CardContent>
          {!cotacao ? (
            <p className="text-sm text-muted-foreground">
              Calcule o frete para ver a composição do preço e confirmar o pedido.
            </p>
          ) : (
            <div className="space-y-4">
              <div>
                <div className="text-3xl font-extrabold text-primary">{brl(cotacao.valorTotalCentavos)}</div>
                <div className="text-sm text-muted-foreground">
                  Prazo {cotacao.prazoDiasUteis} dia(s) útil(eis) · peso taxado {cotacao.pesoTaxadoGramas} g
                  {cotacao.pesoCubadoAplicado ? " (cubado)" : ""}
                </div>
              </div>
              <Separator />
              <div className="space-y-1.5">
                {cotacao.composicao.map((c, i) => (
                  <div key={i} className="flex justify-between text-sm">
                    <span className="text-muted-foreground">{c.descricao}</span>
                    <span className="font-medium tabular-nums">{brl(c.valorCentavos)}</span>
                  </div>
                ))}
              </div>
              <Button className="w-full" onClick={confirmar} disabled={confirmando}>
                {confirmando ? "Confirmando…" : "Confirmar pedido"}
              </Button>
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
