import { useState } from 'react'
import { useNavigate } from 'react-router'
import { api } from '../../lib/api'

export default function RemoveRepository({ id }: { id: string }) {
  const [confirming, setConfirming] = useState(false)
  const [error, setError] = useState('')
  const navigate = useNavigate()

  async function remove() {
    try {
      await api.delete(`/api/repositories/${id}`)
      navigate('/repositories')
    } catch {
      setError('Could not remove the repository.')
    }
  }

  return (
    <div className="mt-3 text-sm">
      {confirming ? (
        <>
          <span>Remove it from CodeScope? GitHub is not affected.</span>
          <button onClick={remove} className="ml-3 text-red-400">Yes, remove</button>
          <button onClick={() => setConfirming(false)} className="ml-3 text-slate-300">Cancel</button>
        </>
      ) : (
        <button onClick={() => setConfirming(true)} className="text-red-400">Remove from CodeScope</button>
      )}
      {error && <p role="alert" className="text-red-400">{error}</p>}
    </div>
  )
}
