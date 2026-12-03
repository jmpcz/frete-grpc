import { useState, type ReactNode } from "react"
import { PackageIcon, SettingsIcon, LogOutIcon } from "lucide-react"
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
import { useAuth } from "@/auth/AuthContext"
import { getGatewayUrl, setGatewayUrl } from "@/lib/api"
import { cn } from "@/lib/utils"

export type Pagina = "dashboard" | "pedidos" | "novo"

const NAV: { id: Pagina; label: string }[] = [
  { id: "dashboard", label: "Dashboard" },
  { id: "pedidos", label: "Pedidos" },
  { id: "novo", label: "Novo pedido" },
]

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
  const [aberto, setAberto] = useState(false)

  function salvarGateway() {
    setGatewayUrl(gateway)
    setAberto(false)
    window.location.reload()
  }

  return (
    <div className="min-h-svh bg-muted/30">
      <header className="sticky top-0 z-10 border-b bg-background/95 backdrop-blur">
        <div className="mx-auto flex h-14 max-w-6xl items-center gap-4 px-4">
          <div className="flex items-center gap-2 font-bold">
            <span className="grid size-8 place-items-center rounded-lg bg-primary text-primary-foreground">
              <PackageIcon className="size-5" />
            </span>
            FreteJá
          </div>

          <nav className="ml-4 flex items-center gap-1">
            {NAV.map((n) => (
              <Button
                key={n.id}
                variant="ghost"
                size="sm"
                className={cn(
                  "text-muted-foreground",
                  pagina === n.id && "bg-accent text-foreground",
                )}
                onClick={() => onNavegar(n.id)}
              >
                {n.label}
              </Button>
            ))}
          </nav>

          <div className="ml-auto flex items-center gap-1.5">
            <span className="hidden text-sm text-muted-foreground sm:inline">
              {sessao?.email}{" "}
              <span className="rounded bg-accent px-1.5 py-0.5 text-xs font-semibold text-foreground">
                {sessao?.role}
              </span>
            </span>
            <ThemeToggle />
            <Button
              variant="ghost"
              size="icon"
              aria-label="Configurações"
              onClick={() => setAberto(true)}
            >
              <SettingsIcon className="size-5" />
            </Button>
            <Dialog open={aberto} onOpenChange={setAberto}>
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
            <Button variant="ghost" size="icon" aria-label="Sair" onClick={sair}>
              <LogOutIcon className="size-5" />
            </Button>
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-6xl px-4 py-6">{children}</main>
    </div>
  )
}
