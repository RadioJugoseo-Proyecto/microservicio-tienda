import { solicitarApi } from './api.js'

const TIENDA_URL =
  import.meta.env.VITE_TIENDA_API_URL || 'http://localhost:8083'

const RUTA_PEDIDOS = '/api/v1/pedidos'

export const ESTADOS_PEDIDO = [
  'Pendiente',
  'En preparación',
  'Enviado',
  'Entregado',
  'Cancelado',
]

const SIGUIENTE_ESTADO = {
  Pendiente: 'En preparación',
  'En preparación': 'Enviado',
  Enviado: 'Entregado',
}

const ESTADOS_A_UI = {
  PENDIENTE: 'Pendiente',
  PREPARANDO: 'En preparación',
  ENVIADO: 'Enviado',
  ENTREGADO: 'Entregado',
  CANCELADO: 'Cancelado',
}

const ESTADOS_A_API = {
  Pendiente: 'PENDIENTE',
  'En preparación': 'PREPARANDO',
  Enviado: 'ENVIADO',
  Entregado: 'ENTREGADO',
  Cancelado: 'CANCELADO',
}

export function obtenerSiguienteEstado(estado) {
  return SIGUIENTE_ESTADO[estado] || null
}

function mapearPedido(pedido) {
  const detalles = pedido?.detalles || []
  return {
    ...pedido,
    correoCliente:
      pedido.correoCliente || `Usuario #${pedido.usuarioId}`,
    estadoCodigo: pedido.estado,
    estado: ESTADOS_A_UI[pedido.estado] || pedido.estado,
    fechaActualizacion:
      pedido.fechaActualizacion || pedido.fechaCreacion,
    articulos: detalles.map((d) => ({
      id: d.productoId,
      nombre: d.nombreProducto || `Producto #${d.productoId}`,
      cantidad: d.cantidad,
      precio: d.precioUnitario,
      subtotal: d.subtotal ?? d.cantidad * d.precioUnitario,
    })),
  }
}

export async function confirmarPedidoApi() {
  const creado = await solicitarApi(RUTA_PEDIDOS, {
    metodo: 'POST',
    baseUrl: TIENDA_URL,
  })
  return mapearPedido(creado)
}

export async function listarMisPedidosApi() {
  const lista = await solicitarApi(`${RUTA_PEDIDOS}/mios`, {
    baseUrl: TIENDA_URL,
  })
  return (lista || []).map(mapearPedido)
}

export async function listarTodosPedidosApi() {
  const lista = await solicitarApi(RUTA_PEDIDOS, {
    baseUrl: TIENDA_URL,
  })
  return (lista || []).map(mapearPedido)
}

export async function cambiarEstadoPedidoApi(
  pedidoId,
  nuevoEstado,
  motivoCancelacion = null,
) {
  const estadoEnum = ESTADOS_A_API[nuevoEstado] || nuevoEstado
  const actualizado = await solicitarApi(
    `${RUTA_PEDIDOS}/${pedidoId}/estado`,
    {
      metodo: 'PATCH',
      baseUrl: TIENDA_URL,
      datos: {
        estado: estadoEnum,
        motivoCancelacion,
      },
    },
  )
  return mapearPedido(actualizado)
}

export async function cancelarPedidoApi(pedidoId, motivo = '') {
  const cancelado = await solicitarApi(
    `${RUTA_PEDIDOS}/${pedidoId}/cancelar`,
    {
      metodo: 'PATCH',
      baseUrl: TIENDA_URL,
      datos: { motivo },
    },
  )
  return mapearPedido(cancelado)
}