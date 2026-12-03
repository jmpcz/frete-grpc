import { StrictMode } from "react"
import { createRoot } from "react-dom/client"
import "./index.css"
import App from "./App.tsx"

// Tema inicial: preferencia salva ou do sistema.
const temaSalvo = localStorage.getItem("theme")
const prefereDark = window.matchMedia("(prefers-color-scheme: dark)").matches
if (temaSalvo === "dark" || (!temaSalvo && prefereDark)) {
  document.documentElement.classList.add("dark")
}

createRoot(document.getElementById("root")!).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
