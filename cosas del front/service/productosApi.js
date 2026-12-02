import { solicitarApi } from './api.js'
import { PRODUCTOS_INICIALES } from '../data/productos.js'

const TIENDA_URL =
  import.meta.env.VITE_TIENDA_API_URL || 'http://localhost:8083'

const RUTA_PRODUCTOS = '/api/v1/productos'

function normalizarImagenUrl(imagen) {
  const limpia = (imagen || '').trim().replace(/^\/+/, '')
  if (!limpia) {
    return ''
  }
  if (limpia.startsWith('img/') || limpia.startsWith('http')) {
    return limpia
  }
  return `img/${limpia}`
}

function inferirCategoria(nombre = '') {
  const texto = nombre.toLowerCase()
  if (texto.includes('taza') || texto.includes('vaso')) {
    return 'Tazas'
  }
  if (texto.includes('entrada') || texto.includes('fest')) {
    return 'Eventos'
  }
  return 'Poleras'
}

function mapearProducto(p) {
  const referencia = PRODUCTOS_INICIALES.find(
    (item) => item.id === p.id,
  )

  return {
    ...p,
    codigo:
      p.codigo ||
      referencia?.codigo ||
      `PROD${String(p.id).padStart(3, '0')}`,
    categoria:
      p.categoria ||
      referencia?.categoria ||
      inferirCategoria(p.nombre),
    imagen: p.imagenUrl,
  }
}

export async function listarProductosApi() {
  const lista = await solicitarApi(RUTA_PRODUCTOS, {
    baseUrl: TIENDA_URL,
  })
  return (lista || []).map(mapearProducto)
}

export async function crearProductoApi(datos) {
  const creado = await solicitarApi(RUTA_PRODUCTOS, {
    metodo: 'POST',
    baseUrl: TIENDA_URL,
    datos: {
      nombre: datos.nombre.trim(),
      descripcion: datos.descripcion?.trim() || '',
      precio: Number(datos.precio),
      stock: Number(datos.stock),
      imagenUrl: normalizarImagenUrl(datos.imagenUrl || datos.imagen),
    },
  })
  return mapearProducto(creado)
}

export async function actualizarProductoApi(id, datos) {
  const actualizado = await solicitarApi(`${RUTA_PRODUCTOS}/${id}`, {
    metodo: 'PUT',
    baseUrl: TIENDA_URL,
    datos: {
      nombre: datos.nombre.trim(),
      descripcion: datos.descripcion?.trim() || '',
      precio: Number(datos.precio),
      stock: Number(datos.stock),
      imagenUrl: normalizarImagenUrl(datos.imagenUrl || datos.imagen),
    },
  })
  return mapearProducto(actualizado)
}

export async function eliminarProductoApi(id) {
  await solicitarApi(`${RUTA_PRODUCTOS}/${id}`, {
    metodo: 'DELETE',
    baseUrl: TIENDA_URL,
  })
}