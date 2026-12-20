/** Small spinner for buttons; use <PageLoading /> for a whole page. */
function Spinner({ dark = false }: { dark?: boolean }) {
  return <span className={`spinner${dark ? ' dark' : ''}`} aria-hidden="true" />
}

export function PageLoading({ label = 'Loading' }: { label?: string }) {
  return (
    <div className="page-loading" role="status">
      <Spinner dark />
      <span className="sr-only">{label}</span>
    </div>
  )
}

export default Spinner
