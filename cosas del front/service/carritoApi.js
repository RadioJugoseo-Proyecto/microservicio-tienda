import { solicitarApi } from './api.js'

const TIENDA_URL =
  import.meta.env.VITE_TIENDA_API_URL || 'http://localhost:8083'

const RUTA_CARRITO = '/api/v1/carrito'

function mapearCarrito(carrito) {
  return {
    ...carrito,
    items: (carrito?.items || []).map((item) => {
      const precio = Number(
        item.precioUnitario ?? item.precio ?? 0,
      )
      const cantidad = Number(item.cantidad ?? 1)
      const subtotal = Number(
        item.subtotal ?? precio * cantidad,
      )

      return {
        ...item,
        id: item.productoId ?? item.id,
        nombre:
          item.nombreProducto ||
          item.nombre ||
          `Producto #${item.productoId ?? item.id ?? ''}`,
        precio,
        cantidad,
        subtotal,
        imagen: item.imagenUrl || item.imagen || '',
      }
    }),
  }
}

export async function obtenerCarritoApi() {
  const carrito = await solicitarApi(RUTA_CARRITO, {
    baseUrl: TIENDA_URL,
  })
  return mapearCarrito(carrito)
}

export async function agregarItemCarritoApi(productoId, cantidad = 1) {
  const carrito = await solicitarApi(`${RUTA_CARRITO}/items`, {
    metodo: 'POST',
    baseUrl: TIENDA_URL,
    datos: { productoId, cantidad },
  })
  return mapearCarrito(carrito)
}

export async function actualizarCantidadCarritoApi(productoId, cantidad) {
  const carrito = await solicitarApi(
    `${RUTA_CARRITO}/items/${productoId}`,
    {
      metodo: 'PUT',
      baseUrl: TIENDA_URL,
      datos: { cantidad },
    },
  )
  return mapearCarrito(carrito)
}

export async function eliminarItemCarritoApi(productoId) {
  const carrito = await solicitarApi(
    `${RUTA_CARRITO}/items/${productoId}`,
    {
      metodo: 'DELETE',
      baseUrl: TIENDA_URL,
    },
  )
  return mapearCarrito(carrito)
}

export async function vaciarCarritoApi() {
  await solicitarApi(RUTA_CARRITO, {
    metodo: 'DELETE',
    baseUrl: TIENDA_URL,
  })
}