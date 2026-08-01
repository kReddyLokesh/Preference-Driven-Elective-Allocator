import { useMemo } from 'react'

/**
 * The signature ambient element: a field of floating glass tiles that drift
 * in 3D, rendered once behind all page content. Deterministic per-mount
 * layout (useMemo, no re-randomization on re-render) so it doesn't jump
 * around every time a page re-fetches data.
 *
 * Purely decorative: aria-hidden, pointer-events disabled at the CSS level
 * (.floating-field { pointer-events: none }), and z-index 0 so it always
 * sits behind .page content (z-index 1).
 *
 * Count is deliberately modest (9 tiles) -- per the design brief's own
 * restraint principle, this is atmosphere, not a light show. It also stays
 * hidden below 800px (see .floating-field media query) since a busy 3D
 * background fights for space on small screens where every pixel goes to
 * actual content.
 */
export default function FloatingField() {
  const tiles = useMemo(() => {
    const count = 9
    return Array.from({ length: count }, (_, i) => {
      const size = 40 + ((i * 37) % 90)
      return {
        id: i,
        size,
        top: (i * 53 + 7) % 100,
        left: (i * 71 + 13) % 100,
        duration: 18 + ((i * 5) % 14),
        delay: -(i * 2.3),
        opacity: 0.35 + ((i * 0.07) % 0.35),
      }
    })
  }, [])

  return (
    <div className="floating-field" aria-hidden="true">
      {tiles.map((t) => (
        <div
          key={t.id}
          className="floating-tile"
          style={{
            width: t.size,
            height: t.size,
            top: `${t.top}%`,
            left: `${t.left}%`,
            opacity: t.opacity,
            '--drift-duration': `${t.duration}s`,
            '--drift-delay': `${t.delay}s`,
          }}
        />
      ))}
    </div>
  )
}
