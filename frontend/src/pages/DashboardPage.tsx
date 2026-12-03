import { useEffect, useState, type ReactNode } from "react"
import { PackageIcon, TruckIcon, CheckCircleIcon, DollarSignIcon } from "lucide-react"
import { Bar, BarChart, Cell, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { Skeleton } from "@/components/ui/skeleton"
import { useApi } from "@/auth/useApi"
import { type Resumo } from "@/lib/api"
import { brl, STATUS } from "@/lib/format"
import { mensagemDeErro } from "@/lib/erros"
import { toast } from "sonner"

const CORES: Record<string, string> = {
  CRIADO: "#3b82f6",
  ENVIADO: "#f59e0b",
  ENTREGUE: "#22c55e",
  CANCELADO: "#94a3b8",
}

function Kpi({ titulo, valor, icone }: { titulo: string; valor: string; icone: ReactNode }) {
  return (
    <Card>
      <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
        <CardTitle className="text-sm font-medium text-muted-foreground">{titulo}</CardTitle>
        <span className="text-muted-foreground">{icone}</span>
      </CardHeader>
      <CardContent>
        <div className="text-2xl font-bold">{valor}</div>
      </CardContent>
    </Card>
  )
}

export function DashboardPage() {
  const api = useApi()
  const [resumo, setResumo] = useState<Resumo | null>(null)
  const [carregando, setCarregando] = useState(true)

  useEffect(() => {
    api
      .resumo()
      .then(setResumo)
      .catch((e) => toast.error("Erro ao carregar o painel", { description: mensagemDeErro(e) }))
      .finally(() => setCarregando(false))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  if (carregando) {
    return (
      <div className="space-y-6">
        <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
          {Array.from({ length: 4 }).map((_, i) => (
            <Skeleton key={i} className="h-28" />
          ))}
        </div>
        <Skeleton className="h-80" />
      </div>
    )
  }

  const por = resumo?.porStatus ?? {}
  const dados = Object.keys(STATUS).map((s) => ({ nome: STATUS[s].label, valor: por[s] ?? 0, cor: CORES[s] }))

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        <Kpi titulo="Pedidos" valor={String(resumo?.totalPedidos ?? 0)} icone={<PackageIcon className="size-5" />} />
        <Kpi titulo="Total em frete" valor={brl(resumo?.totalFreteCentavos ?? 0)} icone={<DollarSignIcon className="size-5" />} />
        <Kpi titulo="Em trânsito" valor={String(por.ENVIADO ?? 0)} icone={<TruckIcon className="size-5" />} />
        <Kpi titulo="Entregues" valor={String(por.ENTREGUE ?? 0)} icone={<CheckCircleIcon className="size-5" />} />
      </div>

      <Card>
        <CardHeader>
          <CardTitle className="text-base">Pedidos por status</CardTitle>
        </CardHeader>
        <CardContent>
          {(resumo?.totalPedidos ?? 0) === 0 ? (
            <div className="py-12 text-center text-muted-foreground">
              Nenhum pedido ainda. Crie um pedido para ver os números aqui.
            </div>
          ) : (
            <ResponsiveContainer width="100%" height={300}>
              <BarChart data={dados} margin={{ top: 8, right: 8, bottom: 8, left: -16 }}>
                <XAxis dataKey="nome" tickLine={false} axisLine={false} fontSize={12} />
                <YAxis allowDecimals={false} tickLine={false} axisLine={false} fontSize={12} />
                <Tooltip
                  cursor={{ fill: "var(--accent)" }}
                  contentStyle={{
                    background: "var(--popover)",
                    border: "1px solid var(--border)",
                    borderRadius: 8,
                    color: "var(--popover-foreground)",
                  }}
                />
                <Bar dataKey="valor" radius={[6, 6, 0, 0]}>
                  {dados.map((d) => (
                    <Cell key={d.nome} fill={d.cor} />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          )}
        </CardContent>
      </Card>
    </div>
  )
}
