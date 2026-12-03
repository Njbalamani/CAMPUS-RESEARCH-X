import { useState } from "react";
import { useToast } from "../context/ToastContext";
import { api, getErrorMessage } from "../services/api";
import { Icon } from "./Icon";

interface ExportButtonProps {
  path: string;
  filename: string;
  label?: string;
  className?: string;
  disabled?: boolean;
}

export function ExportButton({
  path,
  filename,
  label = "Export CSV",
  className = "button button-secondary",
  disabled = false
}: ExportButtonProps) {
  const toast = useToast();
  const [exporting, setExporting] = useState(false);

  const handleExport = async () => {
    if (exporting) {
      return;
    }
    setExporting(true);
    try {
      await api.download(path, filename);
      toast.success(`Exported ${filename}.`);
    } catch (error: unknown) {
      toast.error(getErrorMessage(error));
    } finally {
      setExporting(false);
    }
  };

  return (
    <button
      type="button"
      className={className}
      onClick={() => void handleExport()}
      disabled={disabled || exporting}
      aria-label={exporting ? `Exporting ${filename}` : label}
    >
      {exporting ? <span className="button-spinner" aria-hidden="true" /> : <Icon name="download" size={16} />}
      {exporting ? "Exporting" : label}
    </button>
  );
}
