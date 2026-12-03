import { useState } from "react";
import { Icon } from "./Icon";
import type { IconName } from "./Icon";

interface WorkflowButtonProps {
  label: string;
  onRun: () => Promise<void>;
  tone?: "primary" | "secondary" | "danger" | "ghost";
  icon?: IconName;
}

export function WorkflowButton({ label, onRun, tone = "secondary", icon }: WorkflowButtonProps) {
  const [busy, setBusy] = useState(false);

  return (
    <button
      type="button"
      className={`button button-${tone} button-small`}
      disabled={busy}
      onClick={async () => {
        setBusy(true);
        try {
          await onRun();
        } finally {
          setBusy(false);
        }
      }}
    >
      {busy ? <span className="button-spinner" aria-hidden="true" /> : icon ? <Icon name={icon} size={14} /> : null}
      {busy ? "Working" : label}
    </button>
  );
}
