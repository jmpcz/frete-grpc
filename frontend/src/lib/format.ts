export const brl = (centavos: number) =>
  (centavos / 100).toLocaleString("pt-BR", { style: "currency", currency: "BRL" })

export const dataBr = (iso: string) => {
  try {
    return new Date(iso).toLocaleString("pt-BR")
  } catch {
    return iso
  }
}

// Data (yyyy-MM-dd) sem deslocamento de fuso.
export const dataCurta = (iso: string) => {
  const [y, m, d] = (iso || "").split("-")
  return y && m && d ? `${d}/${m}/${y}` : iso
}

export const MODALIDADE: Record<string, string> = {
  ECONOMICO: "Econômico",
  EXPRESSO: "Expresso",
  MESMO_DIA: "Mesmo dia",
}

export const STATUS: Record<string, { label: string; className: string }> = {
  CRIADO: {
    label: "Criado",
    className: "bg-blue-100 text-blue-700 dark:bg-blue-500/15 dark:text-blue-300",
  },
  ENVIADO: {
    label: "Em trânsito",
    className: "bg-amber-100 text-amber-700 dark:bg-amber-500/15 dark:text-amber-300",
  },
  ENTREGUE: {
    label: "Entregue",
    className: "bg-green-100 text-green-700 dark:bg-green-500/15 dark:text-green-300",
  },
  CANCELADO: {
    label: "Cancelado",
    className: "bg-zinc-200 text-zinc-600 dark:bg-zinc-500/15 dark:text-zinc-300",
  },
}

// Proximo status possivel e rotulo da acao (ciclo de vida do pedido).
export const PROXIMO: Record<string, { status: string; acao: string }[]> = {
  CRIADO: [
    { status: "ENVIADO", acao: "Marcar enviado" },
    { status: "CANCELADO", acao: "Cancelar" },
  ],
  ENVIADO: [
    { status: "ENTREGUE", acao: "Marcar entregue" },
    { status: "CANCELADO", acao: "Cancelar" },
  ],
  ENTREGUE: [],
  CANCELADO: [],
}
