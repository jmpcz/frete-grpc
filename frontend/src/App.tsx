import { useState } from "react"
import { AuthProvider, useAuth } from "@/auth/AuthContext"
import { Toaster } from "@/components/ui/sonner"
import { AppShell, type Pagina } from "@/components/AppShell"
import { LoginPage } from "@/pages/LoginPage"
import { DashboardPage } from "@/pages/DashboardPage"
import { PedidosPage } from "@/pages/PedidosPage"
import { NovoPedidoPage } from "@/pages/NovoPedidoPage"

function Interno() {
  const { sessao } = useAuth()
  const [pagina, setPagina] = useState<Pagina>("dashboard")

  if (!sessao) return <LoginPage />

  return (
    <AppShell pagina={pagina} onNavegar={setPagina}>
      {pagina === "dashboard" && <DashboardPage />}
      {pagina === "pedidos" && <PedidosPage />}
      {pagina === "novo" && <NovoPedidoPage onCriado={() => setPagina("pedidos")} />}
    </AppShell>
  )
}

export default function App() {
  return (
    <AuthProvider>
      <Interno />
      <Toaster richColors position="top-right" />
    </AuthProvider>
  )
}
