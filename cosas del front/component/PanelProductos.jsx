import { useCallback, useEffect, useState } from 'react'

import ProductoModal from './ProductoModal.jsx'

import {
  actualizarProductoApi,
  crearProductoApi,
  eliminarProductoApi,
  listarProductosApi,
} from '../services/productosApi.js'

import { formatearCLP } from '../utils/formatoMoneda.js'

function productoVacio() {
  return {
    id: null,
    codigo: '',
    nombre: '',
    descripcion: '',
    categoria: '',
    precio: '',
    stock: '',
    imagen: '',
  }
}

export default function PanelProductos() {
  const [estado, setEstado] = useState({
    productos: [],
    error: '',
    cargando: true,
  })
  const [productoEditando, setProductoEditando] = useState(null)
  const [aviso, setAviso] = useState(null)

  const cargarPanel = useCallback(async () => {
    try {
      const productos = await listarProductosApi()
      setEstado({
        productos,
        error: '',
        cargando: false,
      })
    } catch (error) {
      setEstado({
        productos: [],
        error:
          error.message ||
          'No se pudo cargar esta sección. Inténtalo nuevamente.',
        cargando: false,
      })
    }
  }, [])

  useEffect(() => {
    cargarPanel()
  }, [cargarPanel])

  async function guardar(datos) {
    if (!productoEditando) {
      return false
    }

    const creando = productoEditando.id === null

    try {
      if (creando) {
        await crearProductoApi(datos)
      } else {
        await actualizarProductoApi(productoEditando.id, datos)
      }

      await cargarPanel()
      setProductoEditando(null)

      setAviso({
        tipo: 'success',
        texto: creando
          ? 'Producto creado.'
          : 'Producto actualizado.',
      })

      return true
    } catch {
      await cargarPanel()
      return false
    }
  }

  async function solicitarEliminacion(producto) {
    const confirmado = window.confirm(
      `¿Eliminar "${producto.nombre}" del catálogo? ` +
        'Esta acción no se puede deshacer desde la aplicación.',
    )

    if (!confirmado) {
      return
    }

    try {
      await eliminarProductoApi(producto.id)
      await cargarPanel()

      setAviso({
        tipo: 'success',
        texto: 'Producto eliminado.',
      })
    } catch (error) {
      await cargarPanel()

      setAviso({
        tipo: 'danger',
        texto:
          error.message ||
          'No se pudo eliminar el producto. Inténtalo nuevamente.',
      })
    }
  }

  return (
    <section className="pagina-interna">
      <div className="container">
        <div className="d-flex justify-content-between align-items-center flex-wrap gap-3 mb-4">
          <h2 className="pagina-titulo h3 mb-0">
            Gestión de productos
          </h2>

          <button
            type="button"
            className="btn jugoseo-btn-login"
            disabled={Boolean(estado.error) || estado.cargando}
            onClick={() => {
              setAviso(null)
              setProductoEditando(productoVacio())
            }}
          >
            Crear producto
          </button>
        </div>

        {aviso && (
          <div
            className={`alert alert-${aviso.tipo}`}
            role="status"
          >
            {aviso.texto}
          </div>
        )}

        {estado.cargando ? (
          <p className="jugoseo-card-texto">
            Cargando productos…
          </p>
        ) : estado.error ? (
          <div className="alert alert-danger" role="alert">
            {estado.error}
          </div>
        ) : estado.productos.length === 0 ? (
          <p className="jugoseo-card-texto">
            No hay productos disponibles.
          </p>
        ) : (
          <div className="table-responsive">
            <table className="table jugoseo-tabla-programas align-middle">
              <thead>
                <tr>
                  <th scope="col">Código</th>
                  <th scope="col">Nombre</th>
                  <th scope="col">Categoría</th>
                  <th scope="col">Precio</th>
                  <th scope="col">Stock</th>
                  <th scope="col">Acciones</th>
                </tr>
              </thead>

              <tbody>
                {estado.productos.map((producto) => (
                  <tr key={producto.id}>
                    <td>{producto.codigo}</td>
                    <td>{producto.nombre}</td>
                    <td>{producto.categoria}</td>
                    <td>{formatearCLP(producto.precio)}</td>

                    <td>
                      {producto.stock <= 5 ? (
                        <span className="badge bg-danger">
                          {producto.stock}
                          {producto.stock === 0
                            ? ' · Agotado'
                            : ' · Stock bajo'}
                        </span>
                      ) : (
                        producto.stock
                      )}
                    </td>

                    <td>
                      <div className="d-flex flex-wrap gap-2">
                        <button
                          type="button"
                          className="btn btn-sm btn-outline-light"
                          onClick={() => {
                            setAviso(null)
                            setProductoEditando(producto)
                          }}
                        >
                          Editar
                        </button>

                        <button
                          type="button"
                          className="btn btn-sm btn-outline-danger"
                          onClick={() =>
                            solicitarEliminacion(producto)
                          }
                        >
                          Eliminar
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {productoEditando && (
          <ProductoModal
            key={productoEditando.id || 'nuevo-producto'}
            producto={productoEditando}
            productos={estado.productos}
            cerrar={() => setProductoEditando(null)}
            guardar={guardar}
          />
        )}
      </div>
    </section>
  )
}