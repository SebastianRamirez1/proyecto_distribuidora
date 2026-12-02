import { useEffect, useId, useRef } from 'react'

const ENFOCABLES =
  'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])'

export default function Modal({ isOpen, onClose, title, children, maxWidth = 'max-w-lg' }) {
  const titleId = useId()
  const dialogRef = useRef(null)
  const onCloseRef = useRef(onClose)

  useEffect(() => {
    onCloseRef.current = onClose
  }, [onClose])

  useEffect(() => {
    if (!isOpen) return undefined
    const opener = document.activeElement
    const dialog = dialogRef.current

    // Foco inicial: primer control del cuerpo, o el propio diálogo
    const primero = dialog?.querySelector(`.modal-body :is(${ENFOCABLES})`)
    ;(primero ?? dialog)?.focus()

    const handler = (e) => {
      if (e.key === 'Escape') {
        onCloseRef.current()
        return
      }
      if (e.key !== 'Tab' || !dialog) return
      // Trampa de foco: Tab y Shift+Tab no salen del diálogo
      const items = [...dialog.querySelectorAll(ENFOCABLES)]
      if (items.length === 0) {
        e.preventDefault()
        return
      }
      const first = items[0]
      const last = items[items.length - 1]
      if (e.shiftKey && (document.activeElement === first || document.activeElement === dialog)) {
        e.preventDefault()
        last.focus()
      } else if (!e.shiftKey && document.activeElement === last) {
        e.preventDefault()
        first.focus()
      }
    }
    document.addEventListener('keydown', handler)
    return () => {
      document.removeEventListener('keydown', handler)
      // Devuelve el foco a quien abrió el diálogo
      if (opener instanceof HTMLElement && opener.isConnected) opener.focus()
    }
  }, [isOpen])

  if (!isOpen) return null

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      {/* Backdrop: el cierre por teclado es Escape */}
      <div className="absolute inset-0 bg-black/40" onClick={onClose} aria-hidden="true" />

      <div
        ref={dialogRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        tabIndex={-1}
        className={`relative bg-white rounded-xl shadow-xl w-full ${maxWidth} max-h-[90vh] overflow-y-auto focus:outline-none`}
      >
        <div className="flex items-center justify-between px-6 py-4 border-b border-slate-200">
          <h2 id={titleId} className="font-semibold text-slate-800 text-lg">
            {title}
          </h2>
          <button
            type="button"
            onClick={onClose}
            aria-label="Cerrar"
            className="text-slate-500 hover:text-slate-700 text-2xl leading-none transition-colors min-w-11 min-h-11 rounded-lg"
          >
            <span aria-hidden="true">×</span>
          </button>
        </div>
        <div className="modal-body px-6 py-5">{children}</div>
      </div>
    </div>
  )
}
