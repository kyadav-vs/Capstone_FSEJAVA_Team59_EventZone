import { cloneElement, isValidElement, useId, type ReactElement, type ReactNode } from 'react'

interface FormFieldProps {
  label: string
  error?: string
  hint?: ReactNode
  /** One input, select or textarea. FormField adds id and the error link for accessibility. */
  children: ReactElement<Record<string, unknown>>
  className?: string
}

/** Label + input + error text under it. */
function FormField({ label, error, hint, children, className = '' }: FormFieldProps) {
  const id = useId()
  const messageId = `${id}-msg`
  const control = isValidElement(children)
    ? cloneElement(children, {
        id,
        'aria-invalid': error ? true : undefined,
        'aria-describedby': error || hint ? messageId : undefined,
      })
    : children

  return (
    <div className={`form-field${error ? ' has-error' : ''} ${className}`}>
      <label htmlFor={id}>{label}</label>
      {control}
      {error ? (
        <span id={messageId} className="field-error">
          {error}
        </span>
      ) : (
        hint && (
          <span id={messageId} className="field-hint">
            {hint}
          </span>
        )
      )}
    </div>
  )
}

export default FormField
