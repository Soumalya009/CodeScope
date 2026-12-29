export default function PatchView({ patch }: { patch: string }) {
  const start = patch.indexOf('\n@@')
  if (start < 0) return <p className="p-3 text-sm text-slate-400">No text changes to show.</p>

  return (
    <pre className="overflow-x-auto p-3 text-xs">
      {patch.slice(start + 1).split('\n').map((line, i) => (
        <div key={i} className={
          line.startsWith('+') ? 'bg-green-950 text-green-300'
            : line.startsWith('-') ? 'bg-red-950 text-red-300'
              : line.startsWith('@@') ? 'text-cyan-400' : ''
        }>{line || ' '}</div>
      ))}
    </pre>
  )
}
