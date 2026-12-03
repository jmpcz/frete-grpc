import { useState, type FormEvent } from "react"
import { toast } from "sonner"
import { PackageIcon } from "lucide-react"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { useAuth } from "@/auth/AuthContext"
import { getGatewayUrl, setGatewayUrl } from "@/lib/api"
import { mensagemDeErro } from "@/lib/erros"
import { ThemeToggle } from "@/components/ThemeToggle"

export function LoginPage() {
  const { entrar } = useAuth()
  const [email, setEmail] = useState("admin@frete.local")
  const [senha, setSenha] = useState("admin123")
  const [gateway, setGateway] = useState(getGatewayUrl())
  const [carregando, setCarregando] = useState(false)

  async function submeter(e: FormEvent) {
    e.preventDefault()
    setCarregando(true)
    try {
      setGatewayUrl(gateway)
      await entrar(email, senha)
    } catch (err) {
      toast.error("Falha no login", { description: mensagemDeErro(err) })
    } finally {
      setCarregando(false)
    }
  }

  return (
    <div className="relative grid min-h-svh place-items-center bg-muted/30 p-4">
      <div className="absolute right-4 top-4">
        <ThemeToggle />
      </div>
      <Card className="w-full max-w-sm">
        <CardHeader className="items-center text-center">
          <span className="grid size-12 place-items-center rounded-xl bg-primary text-primary-foreground">
            <PackageIcon className="size-6" />
          </span>
          <CardTitle className="text-2xl">FreteJá</CardTitle>
          <CardDescription>Cotação e envio de encomendas</CardDescription>
        </CardHeader>
        <CardContent>
          <form className="space-y-4" onSubmit={submeter}>
            <div className="space-y-1.5">
              <Label htmlFor="email">E-mail</Label>
              <Input id="email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="senha">Senha</Label>
              <Input
                id="senha"
                type="password"
                value={senha}
                onChange={(e) => setSenha(e.target.value)}
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="gw" className="text-xs text-muted-foreground">
                Gateway
              </Label>
              <Input id="gw" value={gateway} onChange={(e) => setGateway(e.target.value)} className="text-xs" />
            </div>
            <Button type="submit" className="w-full" disabled={carregando}>
              {carregando ? "Entrando…" : "Entrar"}
            </Button>
          </form>
        </CardContent>
      </Card>
    </div>
  )
}
