import { useCallback, useEffect, useState } from "react"
import { toast } from "sonner"
import { ChevronLeftIcon, ChevronRightIcon, RefreshCwIcon } from "lucide-react"
import { Button } from "@/components/ui/button"
import { Card, CardContent } from "@/components/ui/card"
import { Skeleton } from "@/components/ui/skeleton"
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table"
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import { StatusBadge } from "@/components/StatusBadge"
import { useApi } from "@/auth/useApi"
import { useAuth } from "@/auth/AuthContext"
import { type Pagina, type Pedido } from "@/lib/api"
import { brl, dataBr, MODALIDADE, PROXIMO, STATUS } from "@/lib/format"
import { mensagemDeErro } from "@/lib/erros"
import { cn } from "@/lib/utils"

const TAMANHO = 10
const FILTROS: { valor: string; label: string }[] = [
  { valor: "", label: "Todos" },
  { valor: "CRIADO", label: "Criados" },
  { valor: "ENVIADO", label: "Em trânsito" },
  { valor: "ENTREGUE", label: "Entregues" },
  { valor: "CANCELADO", label: "Cancelados" },
]
const TRILHA = ["CRIADO", "ENVIADO", "ENTREGUE"]

export function PedidosPage() {
  const api = useApi()
  const { sessao } = useAuth()
  const admin = sessao?.role === "ADMIN"

  const [filtro, setFiltro] = useState("")
  const [page, setPage] = useState(0)
  const [dados, setDados] = useState<Pagina<Pedido> | null>(null)
  const [carregando, setCarregando] = useState(true)
  const [detalhe, setDetalhe] = useState<Pedido | null>(null)

  const carregar = useCallback(() => {
    setCarregando(true)
    api
      .listarPedidos({ status: filtro, page, size: TAMANHO })
      .then(setDados)
      .catch((e) => toast.error("Erro ao carregar", { description: mensagemDeErro(e) }))
      .finally(() => setCarregando(false))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [filtro, page])

  useEffect(() => {
    carregar()
  }, [carregar])

  async function mudar(p: Pedido, status: string) {
    try {
      await api.mudarStatus(p.id, status)
      toast.success("Status atualizado", { description: `${p.item} → ${STATUS[status]?.label ?? status}` })
      carregar()
      setDetalhe(null)
    } catch (e) {
      toast.error("Não foi possível atualizar", { description: mensagemDeErro(e) })
    }
  }

  const total = dados?.total ?? 0
  const paginas = Math.max(1, Math.ceil(total / TAMANHO))

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold">Pedidos</h1>
          <p className="text-sm text-muted-foreground">{total} pedido(s) no banco.</p>
        </div>
        <Button variant="outline" size="sm" onClick={carregar}>
          <RefreshCwIcon className="size-4" /> Atualizar
        </Button>
      </div>

      <div className="flex flex-wrap gap-2">
        {FILTROS.map((f) => (
          <Button
            key={f.valor}
            size="sm"
            variant={filtro === f.valor ? "default" : "secondary"}
            onClick={() => {
              setPage(0)
              setFiltro(f.valor)
            }}
          >
            {f.label}
          </Button>
        ))}
      </div>

      <Card>
        <CardContent className="p-0">
          {carregando ? (
            <div className="space-y-2 p-4">
              {Array.from({ length: 5 }).map((_, i) => (
                <Skeleton key={i} className="h-10" />
              ))}
            </div>
          ) : !dados || dados.conteudo.length === 0 ? (
            <div className="p-10 text-center text-muted-foreground">
              Nenhum pedido {filtro ? "neste filtro" : "ainda"}.
            </div>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Item</TableHead>
                  <TableHead>Rota</TableHead>
                  <TableHead>Modalidade</TableHead>
                  <TableHead className="text-right">Frete</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead></TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {dados.conteudo.map((p) => (
                  <TableRow
                    key={p.id}
                    className="cursor-pointer"
                    onClick={() => setDetalhe(p)}
                  >
                    <TableCell className="font-medium">
                      {p.item} <span className="text-muted-foreground">×{p.quantidade}</span>
                    </TableCell>
                    <TableCell className="text-muted-foreground">
                      {p.cepOrigem} → {p.cepDestino}
                    </TableCell>
                    <TableCell>{MODALIDADE[p.modalidade] ?? p.modalidade}</TableCell>
                    <TableCell className="text-right font-semibold tabular-nums">
                      {brl(p.valorFreteCentavos)}
                    </TableCell>
                    <TableCell>
                      <StatusBadge status={p.status} />
                    </TableCell>
                    <TableCell className="text-right" onClick={(e) => e.stopPropagation()}>
                      {admin &&
                        PROXIMO[p.status]?.map((a) => (
                          <Button
                            key={a.status}
                            variant={a.status === "CANCELADO" ? "ghost" : "secondary"}
                            size="sm"
                            className={cn("ml-1", a.status === "CANCELADO" && "text-destructive")}
                            onClick={() => mudar(p, a.status)}
                          >
                            {a.acao}
                          </Button>
                        ))}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </CardContent>
      </Card>

      <div className="flex items-center justify-end gap-2">
        <span className="text-sm text-muted-foreground">
          Página {page + 1} de {paginas}
        </span>
        <Button variant="outline" size="icon" disabled={page <= 0} onClick={() => setPage((p) => p - 1)}>
          <ChevronLeftIcon className="size-4" />
        </Button>
        <Button
          variant="outline"
          size="icon"
          disabled={page + 1 >= paginas}
          onClick={() => setPage((p) => p + 1)}
        >
          <ChevronRightIcon className="size-4" />
        </Button>
      </div>

      <Dialog open={!!detalhe} onOpenChange={(o) => !o && setDetalhe(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Pedido</DialogTitle>
          </DialogHeader>
          {detalhe && (
            <div className="space-y-4">
              <div className="flex items-center justify-between">
                <div>
                  <div className="font-semibold">
                    {detalhe.item} <span className="text-muted-foreground">×{detalhe.quantidade}</span>
                  </div>
                  <div className="text-sm text-muted-foreground">
                    {detalhe.cepOrigem} → {detalhe.cepDestino} · {MODALIDADE[detalhe.modalidade] ?? detalhe.modalidade}
                  </div>
                </div>
                <StatusBadge status={detalhe.status} />
              </div>

              <div className="flex justify-between rounded-lg border p-3 text-sm">
                <span className="text-muted-foreground">Frete</span>
                <span className="font-semibold">{brl(detalhe.valorFreteCentavos)}</span>
              </div>

              <Timeline status={detalhe.status} />

              <div className="text-xs text-muted-foreground">
                Criado em {dataBr(detalhe.criadoEm)} · prazo {detalhe.prazoDiasUteis} dia(s)
              </div>

              {admin && PROXIMO[detalhe.status]?.length > 0 && (
                <div className="flex gap-2">
                  {PROXIMO[detalhe.status].map((a) => (
                    <Button
                      key={a.status}
                      variant={a.status === "CANCELADO" ? "outline" : "default"}
                      className={cn("flex-1", a.status === "CANCELADO" && "text-destructive")}
                      onClick={() => mudar(detalhe, a.status)}
                    >
                      {a.acao}
                    </Button>
                  ))}
                </div>
              )}
            </div>
          )}
        </DialogContent>
      </Dialog>
    </div>
  )
}

function Timeline({ status }: { status: string }) {
  if (status === "CANCELADO") {
    return <div className="rounded-lg bg-muted p-3 text-sm text-muted-foreground">Pedido cancelado.</div>
  }
  const atual = TRILHA.indexOf(status)
  return (
    <div className="flex items-center">
      {TRILHA.map((s, i) => (
        <div key={s} className="flex flex-1 items-center last:flex-none">
          <div className="flex flex-col items-center">
            <div
              className={cn(
                "size-3 rounded-full",
                i <= atual ? "bg-primary" : "bg-muted-foreground/30",
              )}
            />
            <span className="mt-1 text-xs text-muted-foreground">{STATUS[s].label}</span>
          </div>
          {i < TRILHA.length - 1 && (
            <div className={cn("h-0.5 flex-1", i < atual ? "bg-primary" : "bg-muted-foreground/30")} />
          )}
        </div>
      ))}
    </div>
  )
}
