import { useTilt } from '../hooks/useTilt'

/**
 * Wraps children in a .tilt-card + .panel-style surface with pointer-driven
 * 3D tilt and a glow that follows the cursor. Exists specifically so
 * useTilt() (a hook) can be called once per card safely -- calling hooks
 * directly inside a .map() callback would violate the Rules of Hooks, since
 * the number of cards varies. Use this wrapper anywhere a list of cards
 * needs the tilt treatment (elective cards, offer cards, etc.) rather than
 * duplicating the hook-in-a-loop workaround per page.
 */
export default function TiltCard({ as: Tag = 'div', className = '', maxDegrees = 6, children, ...rest }) {
  const { ref, onMouseMove, onMouseLeave } = useTilt(maxDegrees)

  return (
    <Tag
      ref={ref}
      className={`tilt-card ${className}`}
      onMouseMove={onMouseMove}
      onMouseLeave={onMouseLeave}
      {...rest}
    >
      <span className="tilt-card-glow" />
      {children}
    </Tag>
  )
}
