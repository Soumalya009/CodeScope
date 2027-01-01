export default function Loader() {
  return (
    <div role="status" className="flex flex-col items-center gap-3 p-12">
      <svg viewBox="0 0 32 32" width="56" height="56" aria-hidden="true" fill="none"
        strokeWidth="2.4" strokeLinecap="round">
        <path className="spin" stroke="#ff8152" d="M23.8 8.2A11 11 0 1 0 23.8 23.8" />
        <path className="spin spin-back" stroke="#ffb15c" d="M20.2 11.8A6 6 0 1 0 20.2 20.2" />
        <circle className="pulse" cx="16" cy="16" r="2.4" fill="#bda8ff" />
      </svg>
      <span className="text-sm text-slate-400">Loading</span>
    </div>
  )
}
