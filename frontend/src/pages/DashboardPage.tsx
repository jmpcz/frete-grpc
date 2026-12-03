import { useEffect, useState, type ReactNode } from "react"
import { PackageIcon, TruckIcon, CheckCircleIcon, DollarSignIcon } from "lucide-react"
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card"
import { Skeleton } from "@/components/ui/skeleton"
import { useApi } from "@/auth/useApi"
import { type Resumo } from "@/lib/api"
import { brl, STATUS } from "@/lib/format"
import { mensagemDeErro } from "@/lib/erros"
import { toast } from "sonner"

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
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        {Array.from({ length: 4 }).map((_, i) => (
          <Skeleton key={i} className="h-28" />
        ))}
      </div>
    )
  }

  const por = resumo?.porStatus ?? {}
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-xl font-bold">Painel</h1>
        <p className="text-sm text-muted-foreground">Indicadores dos pedidos (direto do banco).</p>
      </div>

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
        <CardContent className="flex flex-wrap gap-3">
          {Object.keys(STATUS).map((s) => (
            <div key={s} className="flex items-center gap-2 rounded-lg border px-3 py-2">
              <span className={`size-2.5 rounded-full ${STATUS[s].className}`} />
              <span className="text-sm">{STATUS[s].label}</span>
              <span className="font-semibold">{por[s] ?? 0}</span>
            </div>
          ))}
        </CardContent>
      </Card>
    </div>
  )
}
