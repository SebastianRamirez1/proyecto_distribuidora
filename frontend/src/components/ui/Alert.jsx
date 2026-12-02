export default function Alert({ type = 'error', message, onClose }) {
  if (!message) return null

  const styles = {
    error: 'bg-red-50 border-red-300 text-red-700',
    success: 'bg-emerald-50 border-emerald-300 text-emerald-700',
    info: 'bg-blue-50 border-blue-300 text-blue-700',
    warning: 'bg-amber-50 border-amber-300 text-amber-700',
  }

  const icons = {
    error: '❌',
    success: '✅',
    info: 'ℹ️',
    warning: '⚠️',
  }

  return (
    <div
      role={type === 'error' ? 'alert' : 'status'}
      className={`flex items-start gap-2 border rounded-lg px-4 py-3 text-sm mb-4 ${styles[type]}`}
    >
      <span aria-hidden="true">{icons[type]}</span>
      <span className="flex-1">{message}</span>
      {onClose && (
        <button
          type="button"
          onClick={onClose}
          aria-label="Cerrar aviso"
          className="ml-2 opacity-70 hover:opacity-100 text-lg leading-none min-w-6 min-h-6 rounded"
        >
          <span aria-hidden="true">×</span>
        </button>
      )}
    </div>
  )
}
