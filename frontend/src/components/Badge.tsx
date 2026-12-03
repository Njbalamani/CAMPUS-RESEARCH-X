import type { ReactNode } from "react";
import { statusTone } from "../utils/data";

type BadgeTone = "success" | "warning" | "danger" | "info" | "neutral" | "accent";

export function Badge({ children, tone = "neutral" }: { children: ReactNode; tone?: BadgeTone }) {
  return <span className={`badge badge-${tone}`}>{children}</span>;
}

export function StatusBadge({ status }: { status: unknown }) {
  const label = String(status ?? "Unknown")
    .replace(/_/g, " ")
    .toLowerCase()
    .replace(/\b\w/g, (character) => character.toUpperCase());
  return <Badge tone={statusTone(status) as BadgeTone}>{label}</Badge>;
}
