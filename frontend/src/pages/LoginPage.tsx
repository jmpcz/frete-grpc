import { useState, type FormEvent } from "react"
import { toast } from "sonner"
import { PackageIcon, TruckIcon, ShieldCheckIcon, BarChart3Icon } from "lucide-react"
import { Button } from "@/components/ui/button"
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card"
import { Input } from "@/components/ui/input"
import { Label } from "@/components/ui/label"
import { useAuth } from "@/auth/AuthContext"
import { api, getGatewayUrl, setGatewayUrl } from "@/lib/api"
import { mensagemDeErro } from "@/lib/erros"
import { ThemeToggle } from "@/components/ThemeToggle"

type Modo = "login" | "registro" | "esqueci" | "redefinir"

export function LoginPage() {
  const { entrar, cadastrar } = useAuth()
  const [modo, setModo] = useState<Modo>("login")
  const [nome, setNome] = useState("")
  const [email, setEmail] = useState("admin@frete.local")
  const [senha, setSenha] = useState("admin123")
  const [token, setToken] = useState("")
  const [novaSenha, setNovaSenha] = useState("")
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
      } else if (modo === "registro") {
        await cadastrar(nome, email, senha)
        toast.success("Conta criada!", { description: "Você já está logado." })
      } else if (modo === "esqueci") {
        const r = await api.esqueciSenha(email)
        setToken(r.token)
        setModo("redefinir")
        toast.info("Token gerado", {
          description: "Em produção iria por e-mail. Preenchemos para você concluir.",
        })
      } else {
        await api.redefinirSenha(token, novaSenha)
        toast.success("Senha redefinida!", { description: "Entre com a nova senha." })
        setSenha("")
        setModo("login")
      }
    } catch (err) {
      toast.error("Ops", { description: mensagemDeErro(err) })
    } finally {
      setCarregando(false)
    }
  }

  const titulo =
    modo === "login"
      ? "Entrar"
      : modo === "registro"
        ? "Criar conta"
        : modo === "esqueci"
          ? "Recuperar senha"
          : "Redefinir senha"

  return (
    <div className="grid min-h-svh lg:grid-cols-2">
      {/* Painel de marca */}
      <div className="relative hidden flex-col justify-between bg-primary p-10 text-primary-foreground lg:flex">
        <div className="flex items-center gap-2 text-xl font-bold">
          <span className="grid size-10 place-items-center rounded-xl bg-white/15">
            <PackageIcon className="size-6" />
          </span>
          FreteJá
        </div>
        <div className="space-y-6">
          <h2 className="text-3xl font-bold leading-tight">
            Cotação e envio de encomendas, do jeito simples.
          </h2>
          <ul className="space-y-3 text-primary-foreground/90">
            <li className="flex items-center gap-3">
              <TruckIcon className="size-5" /> Cotação transparente, com a composição do frete
            </li>
            <li className="flex items-center gap-3">
              <BarChart3Icon className="size-5" /> Painel com indicadores em tempo real
            </li>
            <li className="flex items-center gap-3">
              <ShieldCheckIcon className="size-5" /> Rastreamento ponta a ponta de cada pedido
            </li>
          </ul>
        </div>
        <p className="text-sm text-primary-foreground/70">Sistemas Distribuídos · UFG</p>
      </div>

      {/* Formulário */}
      <div className="relative grid place-items-center bg-muted/30 p-4">
        <div className="absolute right-4 top-4">
          <ThemeToggle />
        </div>
        <Card className="w-full max-w-sm">
          <CardHeader className="text-center">
            <span className="mx-auto grid size-12 place-items-center rounded-xl bg-primary text-primary-foreground lg:hidden">
              <PackageIcon className="size-6" />
            </span>
            <CardTitle className="text-2xl">{titulo}</CardTitle>
            <CardDescription>
              {modo === "login" && "Acesse para gerenciar seus envios"}
              {modo === "registro" && "Leva menos de um minuto"}
              {modo === "esqueci" && "Informe seu e-mail para gerar um token"}
              {modo === "redefinir" && "Defina sua nova senha"}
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

              {modo !== "redefinir" && (
                <div className="space-y-1.5">
                  <Label htmlFor="email">E-mail</Label>
                  <Input id="email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} />
                </div>
              )}

              {(modo === "login" || modo === "registro") && (
                <div className="space-y-1.5">
                  <Label htmlFor="senha">Senha</Label>
                  <Input id="senha" type="password" value={senha} onChange={(e) => setSenha(e.target.value)} />
                </div>
              )}

              {modo === "redefinir" && (
                <>
                  <div className="space-y-1.5">
                    <Label htmlFor="token">Token</Label>
                    <Input id="token" value={token} onChange={(e) => setToken(e.target.value)} />
                  </div>
                  <div className="space-y-1.5">
                    <Label htmlFor="novaSenha">Nova senha</Label>
                    <Input
                      id="novaSenha"
                      type="password"
                      value={novaSenha}
                      onChange={(e) => setNovaSenha(e.target.value)}
                    />
                  </div>
                </>
              )}

              <Button type="submit" className="w-full" disabled={carregando}>
                {carregando ? "Aguarde…" : titulo}
              </Button>
            </form>

            <div className="mt-4 space-y-1 text-center text-sm">
              {modo === "login" && (
                <>
                  <button type="button" className="text-muted-foreground hover:text-foreground" onClick={() => setModo("registro")}>
                    Não tem conta? <span className="font-semibold text-primary">Criar conta</span>
                  </button>
                  <br />
                  <button type="button" className="text-xs text-muted-foreground hover:text-foreground" onClick={() => setModo("esqueci")}>
                    Esqueci minha senha
                  </button>
                </>
              )}
              {modo !== "login" && (
                <button type="button" className="text-muted-foreground hover:text-foreground" onClick={() => setModo("login")}>
                  Voltar para <span className="font-semibold text-primary">Entrar</span>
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
    </div>
  )
}
