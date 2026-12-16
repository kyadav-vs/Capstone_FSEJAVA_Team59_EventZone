import { useCallback, useMemo, useState, type ReactNode } from 'react'
import { ToastContext, type ToastType } from './ToastContext.ts'
import '../components/Toast.css'

interface Toast {
  id: number
  type: ToastType
  message: string
}

const ICONS: Record<ToastType, string> = { success: '✓', error: '!', info: 'i' }
let nextId = 1

/** Small messages at the top right that close by themselves after 3 seconds. */
function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<Toast[]>([])

  const dismiss = useCallback((id: number) => {
    setToasts((list) => list.filter((t) => t.id !== id))
  }, [])

  const show = useCallback(
    (type: ToastType, message: string) => {
      const id = nextId++
      setToasts((list) => (list.some((t) => t.message === message) ? list : [...list, { id, type, message }]))
      setTimeout(() => dismiss(id), 3000)
    },
    [dismiss],
  )

  const value = useMemo(
    () => ({
      success: (m: string) => show('success', m),
      error: (m: string) => show('error', m),
      info: (m: string) => show('info', m),
    }),
    [show],
  )

  return (
    <ToastContext.Provider value={value}>
      {children}
      <div className="toast-stack" aria-live="polite">
        {toasts.map((t) => (
          <div key={t.id} className={`toast toast-${t.type}`} role={t.type === 'error' ? 'alert' : 'status'}>
            <span className="toast-icon" aria-hidden="true">
              {ICONS[t.type]}
            </span>
            <span className="toast-message">{t.message}</span>
            <button type="button" className="icon-btn" aria-label="Close message" onClick={() => dismiss(t.id)}>
              ×
            </button>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  )
}

export default ToastProvider
