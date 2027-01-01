import { useEffect, useRef, useState } from 'react'
import { api } from '../../lib/api'

type Google = {
  accounts: { id: {
    initialize: (options: { client_id: string; callback: (r: { credential: string }) => void }) => void
    renderButton: (parent: HTMLElement, options: Record<string, string | number>) => void
  } }
}

const SCRIPT = 'https://accounts.google.com/gsi/client'

function loadScript() {
  return new Promise<Google>((resolve, reject) => {
    const ready = () => (window as unknown as { google?: Google }).google
    const existing = ready()
    if (existing) return resolve(existing)
    const script = document.createElement('script')
    script.src = SCRIPT
    script.onload = () => resolve(ready()!)
    script.onerror = () => {
      script.remove()
      reject(new Error('Could not load Google sign-in'))
    }
    document.head.appendChild(script)
  })
}

export default function GoogleButton({ onCredential }: { onCredential: (credential: string) => void }) {
  const [clientId, setClientId] = useState('')
  const holder = useRef<HTMLDivElement>(null)
  // Google keeps the first callback, so point it at the latest one.
  const callback = useRef(onCredential)

  useEffect(() => {
    callback.current = onCredential
  })

  useEffect(() => {
    async function load() {
      const res = await api.get<{ clientId: string }>('/api/auth/google')
      setClientId(res.data.clientId)
    }
    // No button is better than a broken one: password sign-in still works.
    load().catch(() => {})
  }, [])

  useEffect(() => {
    if (!clientId) return
    loadScript()
      .then((google) => {
        if (!holder.current) return
        google.accounts.id.initialize({
          client_id: clientId,
          callback: (r) => callback.current(r.credential),
        })
        google.accounts.id.renderButton(holder.current, {
          theme: 'filled_black', size: 'large', shape: 'pill', text: 'continue_with',
          // Fill the form, up to the widest button Google allows.
          width: Math.min(400, holder.current.offsetWidth || 400),
        })
      })
      .catch(() => {})
  }, [clientId])

  if (!clientId) return null
  return (
    <div className="space-y-4">
      <div className="flex items-center gap-3 text-sm text-slate-400">
        <span className="h-px flex-1 bg-slate-800" />
        or
        <span className="h-px flex-1 bg-slate-800" />
      </div>
      {/* A light colour scheme here stops a white box appearing behind Google's frame. */}
      <div ref={holder} className="flex min-h-11 justify-center" style={{ colorScheme: 'light' }} />
    </div>
  )
}
