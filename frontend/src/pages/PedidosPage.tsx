import { useCallback, useEffect, useState } from "react"
import { toast } from "sonner"
import { ChevronLeftIcon, ChevronRightIcon, RefreshCwIcon, SearchIcon } from "lucide-react"
import { Button } from "@/components/ui/button"
import { Card, CardContent } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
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
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import { StatusBadge } from "@/components/StatusBadge"
import { useApi } from "@/auth/useApi"
import { useAuth } from "@/auth/AuthContext"
import { type Pagina, type Pedido } from "@/lib/api"
import { brl, dataBr, dataCurta, MODALIDADE, PROXIMO, STATUS } from "@/lib/format"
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

export function PedidosPage() {
  const api = useApi()
  const { sessao } = useAuth()
  const admin = sessao?.role === "ADMIN"

  const [filtro, setFiltro] = useState("")
  const [busca, setBusca] = useState("")
  const [page, setPage] = useState(0)
  const [dados, setDados] = useState<Pagina<Pedido> | null>(null)
  const [carregando, setCarregando] = useState(true)
  const [detalhe, setDetalhe] = useState<Pedido | null>(null)
  const [cancelar, setCancelar] = useState<Pedido | null>(null)

  const carregar = useCallback(() => {
    setCarregando(true)
    api
      .listarPedidos({ status: filtro, q: busca, page, size: TAMANHO })
      .then(setDados)
      .catch((e) => toast.error("Erro ao carregar", { description: mensagemDeErro(e) }))
      .finally(() => setCarregando(false))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [filtro, busca, page])

  useEffect(() => {
    const t = setTimeout(carregar, 300)
    return () => clearTimeout(t)
  }, [carregar])

  async function mudar(p: Pedido, status: string) {
    try {
      await api.mudarStatus(p.id, status)
      toast.success("Status atualizado", { description: `${p.item} → ${STATUS[status]?.label ?? status}` })
      setDetalhe(null)
      setCancelar(null)
      carregar()
    } catch (e) {
      toast.error("Não foi possível atualizar", { description: mensagemDeErro(e) })
    }
  }

  const total = dados?.total ?? 0
  const paginas = Math.max(1, Math.ceil(total / TAMANHO))

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-3">
        <div className="relative flex-1 min-w-48">
          <SearchIcon className="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" />
          <Input
            className="pl-9"
            placeholder="Buscar por item ou código de rastreio…"
            value={busca}
            onChange={(e) => {
              setPage(0)
              setBusca(e.target.value)
            }}
          />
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
              Nenhum pedido {busca || filtro ? "encontrado" : "ainda"}.
            </div>
          ) : (
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Item / Rastreio</TableHead>
                  <TableHead>Destinatário</TableHead>
                  <TableHead>Rota</TableHead>
                  <TableHead className="text-right">Frete</TableHead>
                  <TableHead>Status</TableHead>
                  <TableHead></TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {dados.conteudo.map((p) => (
                  <TableRow key={p.id} className="cursor-pointer" onClick={() => setDetalhe(p)}>
                    <TableCell>
                      <div className="font-medium">
                        {p.item} <span className="text-muted-foreground">×{p.quantidade}</span>
                      </div>
                      <div className="font-mono text-xs text-muted-foreground">{p.codigoRastreio}</div>
                    </TableCell>
                    <TableCell className="text-muted-foreground">{p.destinatario || "—"}</TableCell>
                    <TableCell className="text-muted-foreground">
                      {p.cepOrigem} → {p.cepDestino}
                    </TableCell>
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
                            onClick={() => (a.status === "CANCELADO" ? setCancelar(p) : mudar(p, a.status))}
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
          Página {page + 1} de {paginas} · {total} pedido(s)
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

      {/* Detalhe */}
      <Dialog open={!!detalhe} onOpenChange={(o) => !o && setDetalhe(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Pedido</DialogTitle>
            {detalhe && (
              <DialogDescription className="font-mono">{detalhe.codigoRastreio}</DialogDescription>
            )}
          </DialogHeader>
          {detalhe && (
            <div className="space-y-4">
              <div className="flex items-center justify-between">
                <div>
                  <div className="font-semibold">
                    {detalhe.item} <span className="text-muted-foreground">×{detalhe.quantidade}</span>
                  </div>
                  <div className="text-sm text-muted-foreground">
                    Para {detalhe.destinatario || "—"} · {detalhe.cepOrigem} → {detalhe.cepDestino} ·{" "}
                    {MODALIDADE[detalhe.modalidade] ?? detalhe.modalidade}
                  </div>
                </div>
                <StatusBadge status={detalhe.status} />
              </div>

              <div className="grid grid-cols-2 gap-3 text-sm">
                <div className="rounded-lg border p-3">
                  <div className="text-muted-foreground">Frete</div>
                  <div className="font-semibold">{brl(detalhe.valorFreteCentavos)}</div>
                </div>
                <div className="rounded-lg border p-3">
                  <div className="text-muted-foreground">Previsão de entrega</div>
                  <div className="font-semibold">{dataCurta(detalhe.previsaoEntrega)}</div>
                </div>
              </div>

              <div>
                <div className="mb-2 text-sm font-medium">Rastreamento</div>
                <ol className="space-y-3">
                  {detalhe.eventos.map((ev, i) => (
                    <li key={i} className="flex gap-3">
                      <div className="flex flex-col items-center">
                        <span className={cn("mt-1 size-2.5 rounded-full", i === detalhe.eventos.length - 1 ? "bg-primary" : "bg-muted-foreground/40")} />
                        {i < detalhe.eventos.length - 1 && <span className="w-px flex-1 bg-muted-foreground/30" />}
                      </div>
                      <div className="pb-1">
                        <div className="text-sm font-medium">{STATUS[ev.status]?.label ?? ev.status}</div>
                        <div className="text-xs text-muted-foreground">{dataBr(ev.em)}</div>
                      </div>
                    </li>
                  ))}
                </ol>
              </div>

              {admin && PROXIMO[detalhe.status]?.length > 0 && (
                <div className="flex gap-2">
                  {PROXIMO[detalhe.status].map((a) => (
                    <Button
                      key={a.status}
                      variant={a.status === "CANCELADO" ? "outline" : "default"}
                      className={cn("flex-1", a.status === "CANCELADO" && "text-destructive")}
                      onClick={() => (a.status === "CANCELADO" ? setCancelar(detalhe) : mudar(detalhe, a.status))}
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

      {/* Confirmar cancelamento */}
      <Dialog open={!!cancelar} onOpenChange={(o) => !o && setCancelar(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Cancelar pedido?</DialogTitle>
            <DialogDescription>
              {cancelar && (
                <>
                  O pedido <b>{cancelar.item}</b> ({cancelar.codigoRastreio}) será cancelado. Esta ação não pode ser desfeita.
                </>
              )}
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button variant="outline" onClick={() => setCancelar(null)}>
              Voltar
            </Button>
            <Button variant="destructive" onClick={() => cancelar && mudar(cancelar, "CANCELADO")}>
              Cancelar pedido
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  )
}
