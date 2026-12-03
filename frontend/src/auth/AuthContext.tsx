import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from "react"
import { api, ApiError } from "@/lib/api"

export interface Sessao {
  token: string
  email: string
  role: string
}

interface AuthCtx {
  sessao: Sessao | null
  entrar: (email: string, senha: string) => Promise<void>
  cadastrar: (nome: string, email: string, senha: string) => Promise<void>
  sair: () => void
}

const Ctx = createContext<AuthCtx | null>(null)

function decodificar(token: string): Sessao | null {
  try {
    const payload = JSON.parse(atob(token.split(".")[1].replace(/-/g, "+").replace(/_/g, "/")))
    if (payload.exp && payload.exp * 1000 < Date.now()) return null
    return { token, email: payload.sub, role: payload.role ?? "USER" }
  } catch {
    return null
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [sessao, setSessao] = useState<Sessao | null>(() => {
    const t = localStorage.getItem("token")
    return t ? decodificar(t) : null
  })

  useEffect(() => {
    if (sessao) localStorage.setItem("token", sessao.token)
    else localStorage.removeItem("token")
  }, [sessao])

  const valor = useMemo<AuthCtx>(
    () => ({
      sessao,
      entrar: async (email, senha) => {
        const { token } = await api.login(email, senha)
        const s = decodificar(token)
        if (!s) throw new ApiError(401, { mensagem: "Token invalido" })
        setSessao(s)
      },
      cadastrar: async (nome, email, senha) => {
        await api.register(nome, email, senha)
        const { token } = await api.login(email, senha)
        const s = decodificar(token)
        if (!s) throw new ApiError(401, { mensagem: "Token invalido" })
        setSessao(s)
      },
      sair: () => setSessao(null),
    }),
    [sessao],
  )

  return <Ctx.Provider value={valor}>{children}</Ctx.Provider>
}

export function useAuth() {
  const ctx = useContext(Ctx)
  if (!ctx) throw new Error("useAuth fora do AuthProvider")
  return ctx
}
