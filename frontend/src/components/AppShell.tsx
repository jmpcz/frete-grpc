import { useState, type ReactNode } from "react"
import {
  LayoutDashboardIcon,
  PackageIcon,
  PlusCircleIcon,
  SettingsIcon,
  LogOutIcon,
  KeyRoundIcon,
} from "lucide-react"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog"
import { ThemeToggle } from "./ThemeToggle"
import { TrocarSenhaDialog } from "./TrocarSenhaDialog"
import { useAuth } from "@/auth/AuthContext"
import { getGatewayUrl, setGatewayUrl } from "@/lib/api"
import { cn } from "@/lib/utils"

export type Pagina = "dashboard" | "pedidos" | "novo"

const NAV: { id: Pagina; label: string; icone: ReactNode }[] = [
  { id: "dashboard", label: "Painel", icone: <LayoutDashboardIcon className="size-4" /> },
  { id: "pedidos", label: "Pedidos", icone: <PackageIcon className="size-4" /> },
  { id: "novo", label: "Novo pedido", icone: <PlusCircleIcon className="size-4" /> },
]
const TITULOS: Record<Pagina, string> = {
  dashboard: "Painel",
  pedidos: "Pedidos",
  novo: "Novo pedido",
}

export function AppShell({
  pagina,
  onNavegar,
  children,
}: {
  pagina: Pagina
  onNavegar: (p: Pagina) => void
  children: ReactNode
}) {
  const { sessao, sair } = useAuth()
  const [gateway, setGateway] = useState(getGatewayUrl())
  const [config, setConfig] = useState(false)
  const [trocarSenha, setTrocarSenha] = useState(false)

  function salvarGateway() {
    setGatewayUrl(gateway)
    setConfig(false)
    window.location.reload()
  }

  const Marca = (
    <div className="flex items-center gap-2 font-bold">
      <span className="grid size-8 place-items-center rounded-lg bg-primary text-primary-foreground">
        <PackageIcon className="size-5" />
      </span>
      FreteJá
    </div>
  )

  const Navegacao = ({ compacto = false }: { compacto?: boolean }) => (
    <nav className={cn("flex gap-1", compacto ? "flex-row" : "flex-col")}>
      {NAV.map((n) => (
        <button
          key={n.id}
          onClick={() => onNavegar(n.id)}
          className={cn(
            "flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-medium transition-colors",
            pagina === n.id
              ? "bg-primary text-primary-foreground"
              : "text-muted-foreground hover:bg-accent hover:text-foreground",
          )}
        >
          {n.icone}
          {n.label}
        </button>
      ))}
    </nav>
  )

  return (
    <div className="flex min-h-svh bg-muted/30">
      {/* Sidebar (desktop) */}
      <aside className="hidden w-60 shrink-0 flex-col border-r bg-background p-4 md:flex">
        <div className="px-2 py-2">{Marca}</div>
        <div className="mt-4 flex-1">
          <Navegacao />
        </div>
        <div className="space-y-3 border-t pt-4">
          <div className="px-2 text-sm">
            <div className="truncate font-medium">{sessao?.email}</div>
            <span className="text-xs text-muted-foreground">{sessao?.role}</span>
          </div>
          <div className="flex flex-wrap gap-1">
            <Button variant="ghost" size="sm" onClick={() => setTrocarSenha(true)}>
              <KeyRoundIcon className="size-4" /> Senha
            </Button>
            <Button variant="ghost" size="icon" aria-label="Configurações" onClick={() => setConfig(true)}>
              <SettingsIcon className="size-5" />
            </Button>
            <ThemeToggle />
            <Button variant="ghost" size="icon" aria-label="Sair" onClick={sair}>
              <LogOutIcon className="size-5" />
            </Button>
          </div>
        </div>
      </aside>

      {/* Conteúdo */}
      <div className="flex min-w-0 flex-1 flex-col">
        {/* Top bar */}
        <header className="sticky top-0 z-10 flex h-14 items-center gap-3 border-b bg-background/95 px-4 backdrop-blur">
          <div className="md:hidden">{Marca}</div>
          <h1 className="hidden text-lg font-semibold md:block">{TITULOS[pagina]}</h1>
          <div className="ml-auto flex items-center gap-1 md:hidden">
            <ThemeToggle />
            <Button variant="ghost" size="icon" aria-label="Sair" onClick={sair}>
              <LogOutIcon className="size-5" />
            </Button>
          </div>
        </header>

        {/* Nav horizontal (mobile) */}
        <div className="overflow-x-auto border-b bg-background px-3 py-2 md:hidden">
          <Navegacao compacto />
        </div>

        <main className="mx-auto w-full max-w-5xl flex-1 p-4 md:p-6">{children}</main>
      </div>

      {/* Dialogs */}
      <TrocarSenhaDialog open={trocarSenha} onOpenChange={setTrocarSenha} />
      <Dialog open={config} onOpenChange={setConfig}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Configurações</DialogTitle>
            <DialogDescription>Endereço do API Gateway.</DialogDescription>
          </DialogHeader>
          <div className="space-y-2">
            <Label htmlFor="gw">Gateway</Label>
            <Input id="gw" value={gateway} onChange={(e) => setGateway(e.target.value)} />
          </div>
          <DialogFooter>
            <Button onClick={salvarGateway}>Salvar e recarregar</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  )
}
