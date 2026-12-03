import { Badge } from "@/components/ui/badge"
import { STATUS } from "@/lib/format"
import { cn } from "@/lib/utils"

export function StatusBadge({ status }: { status: string }) {
  const s = STATUS[status] ?? { label: status, className: "" }
  return (
    <Badge variant="secondary" className={cn("border-0 font-semibold", s.className)}>
      {s.label}
    </Badge>
  )
}
