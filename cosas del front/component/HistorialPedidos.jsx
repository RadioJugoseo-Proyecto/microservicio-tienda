import {
  useCallback,
  useEffect,
  useRef,
  useState,
} from 'react'

import {
  cancelarPedidoApi,
  listarMisPedidosApi,
} from '../services/pedidosApi.js'

import { formatearCLP } from '../utils/formatoMoneda.js'

const ETIQUETAS_ESTADO = {
  Pendiente: 'warning text-dark',
  'En preparación': 'info text-dark',
  Enviado: 'primary',
  Entregado: 'success',
  Cancelado: 'danger',
}

const ESTADOS_CANCELABLES = [
  'Pendiente',
  'En preparación',
  'Enviado',
]

function formatearFecha(valor) {
  if (!valor) {
    return '—'
  }

  const fecha = new Date(valor)

  if (Number.isNaN(fecha.getTime())) {
    return '—'
  }

  return fecha.toLocaleString('es-CL')
}

export default function HistorialPedidos() {
  const [estado, setEstado] = useState({
    pedidos: [],
    error: '',
    cargando: true,
  })
  const [aviso, setAviso] = useState(null)
  const [pedidoAbierto, setPedidoAbierto] = useState(null)
  const [cancelandoId, setCancelandoId] = useState(null)

  const cancelandoRef = useRef(false)

  const recargar = useCallback(async () => {
    try {
      const pedidos = await listarMisPedidosApi()
      setEstado({
        pedidos,
        error: '',
        cargando: false,
      })
    } catch (error) {
      setEstado({
        pedidos: [],
        error:
          error.message ||
          'No se pudo cargar tu historial. Inténtalo nuevamente.',
        cargando: false,
      })
    }
  }, [])

  useEffect(() => {
    recargar()
    window.addEventListener('focus', recargar)
    return () => window.removeEventListener('focus', recargar)
  }, [recargar])

  async function solicitarCancelacion(pedido) {
    if (cancelandoRef.current) {
      return
    }

    const motivo = window.prompt(
      `¿Por qué deseas cancelar el pedido #${pedido.id}? ` +
        'Puedes dejar el motivo vacío.',
    )

    if (motivo === null) {
      return
    }

    cancelandoRef.current = true
    setCancelandoId(pedido.id)
    setAviso(null)

    try {
      await cancelarPedidoApi(pedido.id, motivo)
      await recargar()

      setAviso({
        tipo: 'success',
        texto:
          `El pedido #${pedido.id} fue cancelado. ` +
          'Se repusieron las unidades en el catálogo.',
      })
    } catch (error) {
      await recargar()

      setAviso({
        tipo: 'danger',
        texto:
          error.message ||
          'No se pudo cancelar el pedido. Inténtalo nuevamente.',
      })
    } finally {
      cancelandoRef.current = false
      setCancelandoId(null)
    }
  }

  return (
    <section className="pagina-interna">
      <div className="container">
        <h1 className="pagina-titulo h3 mb-1">
          Mis pedidos
        </h1>

        <p className="jugoseo-card-texto mb-4">
          Revisa el estado de tus compras y cancela los pedidos
          que aún no hayan sido entregados.
        </p>

        {aviso && (
          <div
            className={`alert alert-${aviso.tipo}`}
            role="status"
          >
            {aviso.texto}
          </div>
        )}

        {estado.cargando ? (
          <div className="jugoseo-card-texto text-center py-4">
            Cargando pedidos…
          </div>
        ) : estado.error ? (
          <div className="alert alert-danger" role="alert">
            {estado.error}
          </div>
        ) : estado.pedidos.length === 0 ? (
          <div className="jugoseo-card-texto text-center py-4">
            Todavía no tienes pedidos registrados.
          </div>
        ) : (
          <div className="d-flex flex-column gap-3">
            {estado.pedidos.map((pedido) => {
              const cancelable = ESTADOS_CANCELABLES.includes(
                pedido.estado,
              )

              const abierto = pedidoAbierto === pedido.id
              const cancelando = cancelandoId === pedido.id

              return (
                <article
                  className="jugoseo-card p-3"
                  key={pedido.id}
                >
                  <div className="d-flex justify-content-between align-items-start flex-wrap gap-2">
                    <div>
                      <h2 className="jugoseo-card-titulo h6 mb-1">
                        Pedido #{pedido.id}
                      </h2>

                      <p className="jugoseo-card-texto mb-0">
                        Creado:{' '}
                        {formatearFecha(pedido.fechaCreacion)}
                      </p>

                      <p className="jugoseo-card-texto mb-0">
                        Última actualización:{' '}
                        {formatearFecha(pedido.fechaActualizacion)}
                      </p>
                    </div>

                    <div className="text-end">
                      <span
                        className={`badge bg-${
                          ETIQUETAS_ESTADO[pedido.estado] ||
                          'secondary'
                        }`}
                      >
                        {pedido.estado}
                      </span>

                      <p className="jugoseo-card-precio mb-0 mt-2">
                        {formatearCLP(pedido.total)}
                      </p>
                    </div>
                  </div>

                  <div className="d-flex flex-wrap gap-2 mt-3">
                    <button
                      type="button"
                      className="btn btn-sm btn-outline-light"
                      onClick={() => {
                        setPedidoAbierto(
                          abierto ? null : pedido.id,
                        )
                      }}
                      aria-expanded={abierto}
                    >
                      {abierto ? 'Ocultar detalle' : 'Ver detalle'}
                    </button>

                    {cancelable && (
                      <button
                        type="button"
                        className="btn btn-sm btn-outline-danger"
                        onClick={() =>
                          solicitarCancelacion(pedido)
                        }
                        disabled={cancelandoId !== null}
                        aria-busy={cancelando}
                      >
                        {cancelando
                          ? 'Cancelando…'
                          : 'Cancelar pedido'}
                      </button>
                    )}
                  </div>

                  {abierto && (
                    <div className="mt-3">
                      <ul className="list-unstyled mb-2">
                        {pedido.articulos.map((articulo) => (
                          <li
                            key={`${pedido.id}-${articulo.id}`}
                            className="d-flex justify-content-between gap-3 mb-1"
                          >
                            <span>
                              {articulo.nombre} ×{' '}
                              {articulo.cantidad}
                            </span>

                            <span className="jugoseo-card-precio">
                              {formatearCLP(articulo.subtotal)}
                            </span>
                          </li>
                        ))}
                      </ul>

                      {pedido.motivoCancelacion && (
                        <p className="jugoseo-card-texto text-break mb-0">
                          Motivo de cancelación:{' '}
                          {pedido.motivoCancelacion}
                        </p>
                      )}
                    </div>
                  )}
                </article>
              )
            })}
          </div>
        )}
      </div>
    </section>
  )
}