import { useCallback, useEffect, useRef, useState } from 'react'
import { getErrorMessage } from '../services/apiClient.ts'

interface AsyncState<T> {
  data: T | null
  loading: boolean
  error: string
  /** Load again (e.g. after saving). */
  reload: () => void
  /** Change the loaded data without reloading. */
  setData: (data: T) => void
}

interface Result<T> {
  key: string
  data: T | null
  error: string
}

/**
 * Loads data when the page opens and whenever deps change.
 * const { data, loading, error, reload } = useAsync(() => eventService.getEvent(id), [id])
 */
export function useAsync<T>(load: () => Promise<T>, deps: (string | number | boolean | undefined)[]): AsyncState<T> {
  const [version, setVersion] = useState(0)
  const key = `${JSON.stringify(deps)}#${version}`
  const [result, setResult] = useState<Result<T>>({ key: '', data: null, error: '' })
  const loadRef = useRef(load)

  useEffect(() => {
    loadRef.current = load
  })

  useEffect(() => {
    let active = true
    loadRef
      .current()
      .then((data) => {
        if (active) setResult({ key, data, error: '' })
      })
      .catch((err: unknown) => {
        if (active) setResult((r) => ({ key, data: r.data, error: getErrorMessage(err) }))
      })
    return () => {
      active = false
    }
  }, [key])

  const reload = useCallback(() => setVersion((v) => v + 1), [])
  const setData = useCallback((data: T) => setResult((r) => ({ ...r, data })), [])
  const loading = result.key !== key
  return { data: result.data, loading, error: loading ? '' : result.error, reload, setData }
}
