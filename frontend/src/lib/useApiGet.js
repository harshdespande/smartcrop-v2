import { useCallback, useEffect, useState } from 'react'
import { api } from './api.js'

export function useApiGet(path) {
  const [state, setState] = useState({ key: null, data: null, error: '' })
  const [version, setVersion] = useState(0)
  const key = `${path}#${version}`

  useEffect(() => {
    if (!path) return undefined
    let alive = true
    api(path)
      .then((data) => alive && setState({ key, data, error: '' }))
      .catch((err) => alive && setState({ key, data: null, error: err.message }))
    return () => {
      alive = false
    }
  }, [path, key])

  const reload = useCallback(() => setVersion((v) => v + 1), [])
  const current = state.key === key
  return {
    data: current ? state.data : null,
    error: current ? state.error : '',
    loading: Boolean(path) && !current,
    reload,
  }
}
