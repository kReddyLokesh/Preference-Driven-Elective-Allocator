export default function AppLogo({ collapsed = false }) {
  return (
    <div className="app-brand-container">
      <div className="app-brand-logo">
        <svg
          width="32"
          height="32"
          viewBox="0 0 32 32"
          fill="none"
          xmlns="http://www.w3.org/2000/svg"
          className="app-logo-svg"
        >
          <defs>
            <linearGradient id="logo-grad-1" x1="0" y1="0" x2="32" y2="32" gradientUnits="userSpaceOnUse">
              <stop offset="0%" stopColor="#6366f1" />
              <stop offset="50%" stopColor="#06b6d4" />
              <stop offset="100%" stopColor="#a855f7" />
            </linearGradient>
            <linearGradient id="logo-grad-2" x1="32" y1="0" x2="0" y2="32" gradientUnits="userSpaceOnUse">
              <stop offset="0%" stopColor="#38bdf8" />
              <stop offset="100%" stopColor="#818cf8" />
            </linearGradient>
          </defs>

          {/* Outer glowing diamond ring */}
          <rect
            x="4"
            y="4"
            width="24"
            height="24"
            rx="7"
            transform="rotate(45 16 16)"
            stroke="url(#logo-grad-1)"
            strokeWidth="2.5"
            fill="rgba(99, 102, 241, 0.12)"
          />

          {/* Core allocation compass node */}
          <circle cx="16" cy="16" r="4.5" fill="url(#logo-grad-2)" />
          <circle cx="16" cy="8" r="2" fill="#38bdf8" />
          <circle cx="24" cy="16" r="2" fill="#a855f7" />
          <circle cx="16" cy="24" r="2" fill="#6366f1" />
          <circle cx="8" cy="16" r="2" fill="#34d399" />

          {/* Connecting vector paths */}
          <path d="M16 10V14M18 16H22M16 18V22M14 16H10" stroke="white" strokeWidth="1.5" strokeLinecap="round" />
        </svg>
      </div>

      {!collapsed && (
        <div className="app-brand-text">
          <span className="brand-title">
            Elective<span className="brand-highlight">Allocator</span>
          </span>
          <span className="brand-tag">OPTIMIZER</span>
        </div>
      )}
    </div>
  )
}
