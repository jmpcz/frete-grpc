import { ApiError } from "./api"

/** Mensagem legivel a partir de um erro (inclui erros de validacao por campo). */
export function mensagemDeErro(e: unknown): string {
  if (e instanceof ApiError) {
    const p = e.problem
    if (p?.errors && Object.keys(p.errors).length) {
      return Object.entries(p.errors)
        .map(([campo, msg]) => `${campo}: ${msg}`)
        .join(" · ")
    }
    return p?.detail || p?.mensagem || e.message
  }
  if (e instanceof Error) return e.message
  return "Erro inesperado"
}
