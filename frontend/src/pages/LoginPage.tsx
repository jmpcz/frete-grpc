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
  const { entrar, cadastrar } = useAuth()
  const [modo, setModo] = useState<"login" | "registro">("login")
  const [nome, setNome] = useState("")
  const [email, setEmail] = useState("admin@frete.local")
  const [senha, setSenha] = useState("admin123")
  const [gateway, setGateway] = useState(getGatewayUrl())
  const [avancado, setAvancado] = useState(false)
  const [carregando, setCarregando] = useState(false)

  async function submeter(e: FormEvent) {
    e.preventDefault()
    setCarregando(true)
    try {
      setGatewayUrl(gateway)
      if (modo === "login") {
        await entrar(email, senha)
      } else {
        await cadastrar(nome, email, senha)
        toast.success("Conta criada!", { description: "Você já está logado." })
      }
    } catch (err) {
      toast.error(modo === "login" ? "Falha no login" : "Falha no cadastro", {
        description: mensagemDeErro(err),
      })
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
          <CardDescription>
            {modo === "login" ? "Entre para gerenciar seus envios" : "Crie sua conta"}
          </CardDescription>
        </CardHeader>
        <CardContent>
          <form className="space-y-4" onSubmit={submeter}>
            {modo === "registro" && (
              <div className="space-y-1.5">
                <Label htmlFor="nome">Nome</Label>
                <Input id="nome" value={nome} onChange={(e) => setNome(e.target.value)} />
              </div>
            )}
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

            <Button type="submit" className="w-full" disabled={carregando}>
              {carregando ? "Aguarde…" : modo === "login" ? "Entrar" : "Criar conta"}
            </Button>
          </form>

          <div className="mt-4 text-center text-sm">
            {modo === "login" ? (
              <button
                type="button"
                className="text-muted-foreground hover:text-foreground"
                onClick={() => setModo("registro")}
              >
                Não tem conta? <span className="font-semibold text-primary">Criar conta</span>
              </button>
            ) : (
              <button
                type="button"
                className="text-muted-foreground hover:text-foreground"
                onClick={() => setModo("login")}
              >
                Já tem conta? <span className="font-semibold text-primary">Entrar</span>
              </button>
            )}
          </div>

          <div className="mt-4 border-t pt-3 text-center">
            <button
              type="button"
              className="text-xs text-muted-foreground hover:text-foreground"
              onClick={() => setAvancado((v) => !v)}
            >
              {avancado ? "Ocultar avançado" : "Avançado"}
            </button>
            {avancado && (
              <div className="mt-2 space-y-1.5 text-left">
                <Label htmlFor="gw" className="text-xs text-muted-foreground">
                  Endereço do servidor (API Gateway)
                </Label>
                <Input id="gw" value={gateway} onChange={(e) => setGateway(e.target.value)} className="text-xs" />
              </div>
            )}
          </div>
        </CardContent>
      </Card>
    </div>
  )
}
