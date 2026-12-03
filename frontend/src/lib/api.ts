// Cliente HTTP do API Gateway. Base configuravel por env (build) ou localStorage (runtime).

export function getGatewayUrl(): string {
  const saved = localStorage.getItem("gatewayUrl")
  const env = import.meta.env.VITE_GATEWAY_URL as string | undefined
  return (saved || env || "http://localhost:8080").replace(/\/+$/, "")
}

export function setGatewayUrl(url: string) {
  localStorage.setItem("gatewayUrl", url.replace(/\/+$/, ""))
}

export interface Problem {
  type?: string
  title?: string
  status?: number
  detail?: string
  mensagem?: string
  errors?: Record<string, string>
}

export class ApiError extends Error {
  status: number
  problem?: Problem
  constructor(status: number, problem?: Problem) {
    super(problem?.detail || problem?.mensagem || `HTTP ${status}`)
    this.status = status
    this.problem = problem
  }
}

interface Opcoes {
  method?: string
  body?: unknown
  token?: string
}

async function request<T>(path: string, opts: Opcoes = {}): Promise<T> {
  const res = await fetch(getGatewayUrl() + path, {
    method: opts.method ?? "GET",
    headers: {
      "Content-Type": "application/json",
      ...(opts.token ? { Authorization: `Bearer ${opts.token}` } : {}),
    },
    body: opts.body ? JSON.stringify(opts.body) : undefined,
  })
  const texto = await res.text()
  const dados = texto ? JSON.parse(texto) : null
  if (!res.ok) throw new ApiError(res.status, dados as Problem)
  return dados as T
}

// ---------- tipos de dominio ----------
export interface TokenResponse {
  token: string
}

export interface Componente {
  descricao: string
  valorCentavos: number
}

export interface Cotacao {
  valorTotalCentavos: number
  prazoDiasUteis: number
  pesoTaxadoGramas: number
  pesoCubadoAplicado: boolean
  versaoTabela: string
  composicao: Componente[]
}

export interface EventoRastreio {
  status: string
  em: string
}

export interface Pedido {
  id: string
  codigoRastreio: string
  item: string
  quantidade: number
  destinatario: string
  cepOrigem: string
  cepDestino: string
  modalidade: string
  valorFreteCentavos: number
  prazoDiasUteis: number
  previsaoEntrega: string
  status: string
  criadoEm: string
  eventos: EventoRastreio[]
}

export interface Pagina<T> {
  conteudo: T[]
  total: number
  page: number
  size: number
}

export interface Resumo {
  totalPedidos: number
  totalFreteCentavos: number
  porStatus: Record<string, number>
}

export interface DadosPacote {
  cepOrigem: string
  cepDestino: string
  modalidade: string
  pesoGramas: number
  comprimentoCm: number
  larguraCm: number
  alturaCm: number
  valorDeclaradoCentavos?: number
}

export interface DadosPedido extends DadosPacote {
  item: string
  quantidade: number
  destinatario?: string
}

export interface UsuarioCriado {
  id: string
  email: string
  role: string
}

export const api = {
  login: (email: string, senha: string) =>
    request<TokenResponse>("/api/v1/auth/login", { method: "POST", body: { email, senha } }),
  register: (nome: string, email: string, senha: string) =>
    request<UsuarioCriado>("/api/v1/auth/register", { method: "POST", body: { nome, email, senha } }),
  cotar: (dados: DadosPacote, token: string) =>
    request<Cotacao>("/api/v1/cotacoes", { method: "POST", body: dados, token }),
  criarPedido: (dados: DadosPedido, token: string) =>
    request<Pedido>("/api/v1/pedidos", { method: "POST", body: dados, token }),
  listarPedidos: (token: string, f: { status?: string; q?: string; page: number; size: number }) =>
    request<Pagina<Pedido>>(
      `/api/v1/pedidos?status=${encodeURIComponent(f.status ?? "")}&q=${encodeURIComponent(f.q ?? "")}&page=${f.page}&size=${f.size}`,
      { token },
    ),
  resumo: (token: string) => request<Resumo>("/api/v1/pedidos/resumo", { token }),
  mudarStatus: (id: string, status: string, token: string) =>
    request<Pedido>(`/api/v1/pedidos/${id}/status`, { method: "PATCH", body: { status }, token }),
  trocarSenha: (senhaAtual: string, novaSenha: string, token: string) =>
    request<{ mensagem: string }>("/api/v1/auth/trocar-senha", {
      method: "POST",
      body: { senhaAtual, novaSenha },
      token,
    }),
  esqueciSenha: (email: string) =>
    request<{ token: string; mensagem: string }>("/api/v1/auth/esqueci-senha", {
      method: "POST",
      body: { email },
    }),
  redefinirSenha: (token: string, novaSenha: string) =>
    request<{ mensagem: string }>("/api/v1/auth/redefinir-senha", {
      method: "POST",
      body: { token, novaSenha },
    }),
}
