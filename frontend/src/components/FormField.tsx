import { useId } from "react";
import type { FormFieldType, SelectOption } from "../types";

interface FormFieldProps {
  label: string;
  name: string;
  type?: FormFieldType;
  value: string | boolean;
  onChange: (value: string | boolean) => void;
  options?: SelectOption[];
  required?: boolean;
  placeholder?: string;
  help?: string;
  error?: string;
  min?: number;
  max?: number;
  step?: number;
  disabled?: boolean;
  autoComplete?: string;
}

export function FormField({
  label,
  name,
  type = "text",
  value,
  onChange,
  options,
  required = false,
  placeholder,
  help,
  error,
  min,
  max,
  step,
  disabled = false,
  autoComplete
}: FormFieldProps) {
  const generatedId = useId();
  const id = `${name}-${generatedId}`;
  const helpId = `${id}-help`;
  const errorId = `${id}-error`;
  const describedBy = [help ? helpId : "", error ? errorId : ""].filter(Boolean).join(" ") || undefined;

  if (type === "checkbox") {
    return (
      <div className="form-field form-field-checkbox">
        <label className="checkbox-label" htmlFor={id}>
          <input
            id={id}
            name={name}
            type="checkbox"
            checked={Boolean(value)}
            onChange={(event) => onChange(event.target.checked)}
            disabled={disabled}
            required={required}
            aria-describedby={describedBy}
          />
          <span>{label}</span>
        </label>
        {help ? (
          <p id={helpId} className="field-help">
            {help}
          </p>
        ) : null}
        {error ? (
          <p id={errorId} className="field-error" role="alert">
            {error}
          </p>
        ) : null}
      </div>
    );
  }

  return (
    <div className="form-field">
      <label className="field-label" htmlFor={id}>
        {label}
        {required ? <span className="required-mark" aria-hidden="true"> *</span> : null}
      </label>
      {type === "textarea" ? (
        <textarea
          id={id}
          name={name}
          value={String(value)}
          onChange={(event) => onChange(event.target.value)}
          placeholder={placeholder}
          required={required}
          disabled={disabled}
          rows={4}
          aria-describedby={describedBy}
          aria-invalid={error ? true : undefined}
        />
      ) : type === "select" ? (
        <select
          id={id}
          name={name}
          value={String(value)}
          onChange={(event) => onChange(event.target.value)}
          required={required}
          disabled={disabled}
          aria-describedby={describedBy}
          aria-invalid={error ? true : undefined}
        >
          <option value="">{placeholder ?? "Select an option"}</option>
          {(options ?? []).map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
      ) : (
        <input
          id={id}
          name={name}
          type={type}
          value={String(value)}
          onChange={(event) => onChange(event.target.value)}
          placeholder={placeholder}
          required={required}
          disabled={disabled}
          min={min}
          max={max}
          step={step}
          autoComplete={autoComplete}
          aria-describedby={describedBy}
          aria-invalid={error ? true : undefined}
        />
      )}
      {help ? (
        <p id={helpId} className="field-help">
          {help}
        </p>
      ) : null}
      {error ? (
        <p id={errorId} className="field-error" role="alert">
          {error}
        </p>
      ) : null}
    </div>
  );
}
