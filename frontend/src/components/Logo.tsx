export default function Logo() {
  return (
    <p className="flex items-center gap-2 text-xl font-semibold" style={{ fontFamily: 'Sora, sans-serif' }}>
      <svg viewBox="0 0 32 32" width="32" height="32" aria-hidden="true">
        <defs>
          <linearGradient id="logo-ring" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stopColor="#ffb15c" />
            <stop offset="1" stopColor="#ff8152" />
          </linearGradient>
        </defs>
        <g fill="none" stroke="url(#logo-ring)" strokeWidth="2.6" strokeLinecap="round">
          <path d="M23.8 8.2A11 11 0 1 0 23.8 23.8" />
          <path d="M20.2 11.8A6 6 0 1 0 20.2 20.2" />
        </g>
        <circle cx="16" cy="16" r="2.6" fill="#bda8ff" />
      </svg>
      <span>Code<span className="text-cyan-400">Scope</span></span>
    </p>
  )
}
