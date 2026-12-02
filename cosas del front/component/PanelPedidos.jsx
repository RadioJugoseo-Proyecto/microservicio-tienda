import { useCallback, useEffect, useState } from 'react'

import {
  cambiarEstadoPedidoApi,
  cancelarPedidoApi,
  listarTodosPedidosApi,
  obtenerSiguienteEstado,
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

export default function PanelPedidos() {
  const [estado, setEstado] = useState({
    pedidos: [],
    error: '',
    cargando: true,
  })
  const [aviso, setAviso] = useState(null)
  const [procesandoId, setProcesandoId] = useState(null)

  const cargarPedidos = useCallback(async () => {
    try {
      const pedidos = await listarTodosPedidosApi()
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
          'No se pudieron cargar los pedidos.',
        cargando: false,
      })
    }
  }, [])

  useEffect(() => {
    cargarPedidos()
  }, [cargarPedidos])

  async function avanzarEstado(pedido) {
    const siguiente = obtenerSiguienteEstado(pedido.estado)
    if (!siguiente) {
      return
    }

    setProcesandoId(pedido.id)
    setAviso(null)

    try {
      await cambiarEstadoPedidoApi(pedido.id, siguiente)
      await cargarPedidos()
      setAviso({
        tipo: 'success',
        texto: `Pedido #${pedido.id} actualizado a "${siguiente}".`,
      })
    } catch (error) {
      setAviso({
        tipo: 'danger',
        texto: error.message || 'No se pudo actualizar el estado.',
      })
    } finally {
      setProcesandoId(null)
    }
  }

  async function cancelar(pedido) {
    const motivo = window.prompt(
      `Motivo de cancelación para el pedido #${pedido.id} (opcional):`,
    )

    if (motivo === null) {
      return
    }

    setProcesandoId(pedido.id)
    setAviso(null)

    try {
      await cancelarPedidoApi(pedido.id, motivo)
      await cargarPedidos()
      setAviso({
        tipo: 'success',
        texto: `Pedido #${pedido.id} cancelado y stock repuesto.`,
      })
    } catch (error) {
      setAviso({
        tipo: 'danger',
        texto: error.message || 'No se pudo cancelar el pedido.',
      })
    } finally {
      setProcesandoId(null)
    }
  }

  return (
    <section className="pagina-interna">
      <div className="container">
        <h2 className="pagina-titulo h3 mb-4">
          Gestión de pedidos
        </h2>

        {aviso && (
          <div className={`alert alert-${aviso.tipo}`} role="status">
            {aviso.texto}
          </div>
        )}

        {estado.cargando ? (
          <p className="jugoseo-card-texto">Cargando pedidos…</p>
        ) : estado.error ? (
          <div className="alert alert-danger" role="alert">
            {estado.error}
          </div>
        ) : estado.pedidos.length === 0 ? (
          <p className="jugoseo-card-texto">
            No hay pedidos registrados.
          </p>
        ) : (
          <div className="table-responsive">
            <table className="table jugoseo-tabla-programas align-middle">
              <thead>
                <tr>
                  <th scope="col">#</th>
                  <th scope="col">Cliente</th>
                  <th scope="col">Fecha</th>
                  <th scope="col">Total</th>
                  <th scope="col">Estado</th>
                  <th scope="col">Acciones</th>
                </tr>
              </thead>

              <tbody>
                {estado.pedidos.map((pedido) => {
                  const siguiente = obtenerSiguienteEstado(pedido.estado)
                  const cancelable = ESTADOS_CANCELABLES.includes(
                    pedido.estado,
                  )
                  const ocupado = procesandoId === pedido.id

                  return (
                    <tr key={pedido.id}>
                      <td>{pedido.id}</td>
                      <td>{pedido.correoCliente}</td>
                      <td>
                        {new Date(pedido.fechaCreacion).toLocaleString(
                          'es-CL',
                        )}
                      </td>
                      <td>{formatearCLP(pedido.total)}</td>
                      <td>
                        <span
                          className={`badge bg-${
                            ETIQUETAS_ESTADO[pedido.estado] || 'secondary'
                          }`}
                        >
                          {pedido.estado}
                        </span>
                      </td>
                      <td>
                        <div className="d-flex flex-wrap gap-2">
                          {siguiente && (
                            <button
                              type="button"
                              className="btn btn-sm btn-outline-light"
                              disabled={ocupado}
                              onClick={() => avanzarEstado(pedido)}
                            >
                              Pasar a {siguiente}
                            </button>
                          )}

                          {cancelable && (
                            <button
                              type="button"
                              className="btn btn-sm btn-outline-danger"
                              disabled={ocupado}
                              onClick={() => cancelar(pedido)}
                            >
                              Cancelar
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </section>
  )
}