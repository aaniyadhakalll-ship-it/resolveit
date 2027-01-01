// A tiny hook for "load some data when the page opens (or when inputs change)".
// It tracks loading / data / error, and gives back a reload() function.

import { useCallback, useEffect, useState, type DependencyList } from 'react'

interface AsyncState<T> {
  data: T | undefined
  error: unknown
  loading: boolean
}

export function useAsync<T>(load: () => Promise<T>, deps: DependencyList) {
  const [state, setState] = useState<AsyncState<T>>({ data: undefined, error: undefined, loading: true })
  const [version, setVersion] = useState(0)

  useEffect(() => {
    let cancelled = false // ignore results that arrive after the inputs changed
    setState((s) => ({ ...s, loading: true, error: undefined }))
    load()
      .then((data) => {
        if (!cancelled) setState({ data, error: undefined, loading: false })
      })
      .catch((error: unknown) => {
        if (!cancelled) setState((s) => ({ ...s, error, loading: false }))
      })
    return () => {
      cancelled = true
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [...deps, version])

  const reload = useCallback(() => setVersion((v) => v + 1), [])
  return { ...state, reload, setData: (data: T) => setState({ data, error: undefined, loading: false }) }
}
