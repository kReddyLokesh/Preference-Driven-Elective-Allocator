import { useCallback, useRef } from 'react'

/**
 * Drives the .tilt-card 3D hover effect (see index.css) by writing --rx/--ry
 * (rotation) and --mx/--my (glow position) custom properties directly to the
 * DOM node on mouse move, rather than through React state -- a tilt effect
 * needs to update on every pixel of mouse movement, and routing that through
 * setState would force a re-render per mousemove event for no benefit, since
 * nothing about the component's actual rendered output depends on tilt angle
 * except this one CSS variable.
 *
 * Uses onMouseMove/onMouseLeave (not Pointer Events) deliberately: this is a
 * desktop-hover-only effect by design. The ambient FloatingField background
 * already hides itself below 800px (see index.css's .floating-field media
 * query), and a touch "hover" has no real analog anyway, so there's nothing
 * gained from unifying mouse/touch/pen input here.
 *
 * Respects prefers-reduced-motion by simply not attaching the effect at all
 * -- the .tilt-card class still applies its static hover shadow/border
 * transition from CSS, just without the rotation.
 */
export function useTilt(maxDegrees = 6) {
  const ref = useRef(null)
  const reduceMotion = useRef(
    typeof window !== 'undefined' && window.matchMedia('(prefers-reduced-motion: reduce)').matches
  )

  const onMouseMove = useCallback(
    (e) => {
      if (reduceMotion.current || !ref.current) return
      const rect = ref.current.getBoundingClientRect()
      const px = (e.clientX - rect.left) / rect.width // 0..1
      const py = (e.clientY - rect.top) / rect.height // 0..1

      const ry = (px - 0.5) * maxDegrees * 2
      const rx = (0.5 - py) * maxDegrees * 2

      ref.current.style.setProperty('--rx', `${rx.toFixed(2)}deg`)
      ref.current.style.setProperty('--ry', `${ry.toFixed(2)}deg`)
      ref.current.style.setProperty('--mx', `${(px * 100).toFixed(1)}%`)
      ref.current.style.setProperty('--my', `${(py * 100).toFixed(1)}%`)
    },
    [maxDegrees]
  )

  const onMouseLeave = useCallback(() => {
    if (!ref.current) return
    ref.current.style.setProperty('--rx', '0deg')
    ref.current.style.setProperty('--ry', '0deg')
  }, [])

  return { ref, onMouseMove, onMouseLeave }
}
