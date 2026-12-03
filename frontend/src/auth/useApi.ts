import { api, ApiError, type DadosPacote, type DadosPedido } from "@/lib/api"
import { useAuth } from "./AuthContext"

/** Métodos da API já com o token da sessão e logout automático em 401. */
export function useApi() {
  const { sessao, sair } = useAuth()
  const token = sessao?.token ?? ""

  function wrap<T>(p: Promise<T>): Promise<T> {
    return p.catch((e) => {
      if (e instanceof ApiError && e.status === 401) sair()
      throw e
    })
  }

  return {
    cotar: (d: DadosPacote) => wrap(api.cotar(d, token)),
    criarPedido: (d: DadosPedido) => wrap(api.criarPedido(d, token)),
    listarPedidos: (f: { status?: string; q?: string; page: number; size: number }) =>
      wrap(api.listarPedidos(token, f)),
    resumo: () => wrap(api.resumo(token)),
    mudarStatus: (id: string, status: string) => wrap(api.mudarStatus(id, status, token)),
    trocarSenha: (senhaAtual: string, novaSenha: string) =>
      wrap(api.trocarSenha(senhaAtual, novaSenha, token)),
  }
}
