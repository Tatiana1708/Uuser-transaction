// Empty base means same origin: Vite proxies /api in dev, and in production
// the frontend is served by Spring Boot or nginx on the same host.
const API_BASE = (import.meta.env.VITE_API_URL || '').replace(/\/$/, '')

async function request(path, { signal } = {}) {
  let response
  try {
    response = await fetch(`${API_BASE}${path}`, {
      headers: { Accept: 'application/json' },
      signal,
    })
  } catch (error) {
    if (error.name === 'AbortError') throw error
    throw new Error(
      "Impossible de joindre l'API. Vérifiez que le backend tourne sur le port 8080.",
    )
  }

  if (!response.ok) {
    let message = `Erreur HTTP ${response.status}`
    try {
      const body = await response.json()
      if (body?.message) message = body.message
    } catch {
      // Non-JSON error body: keep the HTTP message.
    }
    throw new Error(message)
  }

  return response.json()
}

function query(params) {
  return new URLSearchParams(params).toString()
}

export function fetchTopClients({ start, end, limit = 10, signal }) {
  return request(`/api/clients/top?${query({ start, end, limit })}`, { signal })
}

export function fetchSummary({ start, end, signal }) {
  return request(`/api/clients/summary?${query({ start, end })}`, { signal })
}

export function fetchHealth({ signal } = {}) {
  return request('/api/health', { signal })
}
