import { useCallback, useEffect, useState } from 'react'

import ProductoCard from './ProductoCard.jsx'
import CarritoPanel from './CarritoPanel.jsx'
import ConfirmarPedidoModal from './ConfirmarPedidoModal.jsx'

import { leerSesion } from '../data/sesion.js'
import { listarProductosApi } from '../services/productosApi.js'
import {
  actualizarCantidadCarritoApi,
  agregarItemCarritoApi,
  eliminarItemCarritoApi,
  obtenerCarritoApi,
  vaciarCarritoApi,
} from '../services/carritoApi.js'
import { confirmarPedidoApi } from '../services/pedidosApi.js'

export default function Tienda() {
  const [estado, setEstado] = useState({
    productos: [],
    items: [],
    conflictos: {},
    cambios: [],
    errorCatalogo: '',
    errorCarrito: '',
    cargando: true,
  })
  const [mostrarCarrito, setMostrarCarrito] = useState(false)
  const [aviso, setAviso] = useState(null)
  const [resumenPedido, setResumenPedido] = useState(null)

  const sincronizar = useCallback(async () => {
    const sesion = leerSesion()

    try {
      const productos = await listarProductosApi()
      let items = []
      let errorCarrito = ''

      if (sesion?.origen === 'api') {
        try {
          const carrito = await obtenerCarritoApi()
          items = carrito.items
        } catch (error) {
          errorCarrito =
            error.message || 'No se pudo cargar el carrito.'
        }
      }

      setEstado({
        productos,
        items,
        conflictos: {},
        cambios: [],
        errorCatalogo: '',
        errorCarrito,
        cargando: false,
      })
    } catch (error) {
      setEstado((anterior) => ({
        ...anterior,
        errorCatalogo:
          error.message ||
          'No se pudo cargar el catálogo. Inténtalo nuevamente.',
        cargando: false,
      }))
    }
  }, [])

  useEffect(() => {
    sincronizar()
    window.addEventListener('focus', sincronizar)
    return () => window.removeEventListener('focus', sincronizar)
  }, [sincronizar])

  const carrito = estado.items

  const totalUnidades = carrito.reduce(
    (total, item) => total + item.cantidad,
    0,
  )

  const errorCarga = estado.errorCatalogo || estado.errorCarrito

  function notificar(texto, tipo = 'info') {
    setAviso({ texto, tipo })
  }

  function exigirSesionApi() {
    const sesion = leerSesion()
    if (!sesion || sesion.origen !== 'api') {
      notificar(
        'Debes iniciar sesión con una cuenta activa para usar el carrito.',
        'warning',
      )
      return false
    }
    return true
  }

  async function agregarProducto(id, cantidad) {
    if (!exigirSesionApi()) {
      return false
    }

    if (!Number.isSafeInteger(cantidad) || cantidad < 1) {
      notificar(
        'Ingresa una cantidad entera mayor o igual a 1.',
        'danger',
      )
      return false
    }

    try {
      const carritoActualizado = await agregarItemCarritoApi(
        id,
        cantidad,
      )
      setEstado((anterior) => ({
        ...anterior,
        items: carritoActualizado.items,
        errorCarrito: '',
      }))
      notificar('Producto agregado al carrito.', 'success')
      return true
    } catch (error) {
      notificar(
        error.message || 'No se pudo agregar el producto.',
        'danger',
      )
      return false
    }
  }

  async function cambiarCantidad(id, delta) {
    if (!exigirSesionApi()) {
      return false
    }

    const item = carrito.find((producto) => producto.id === id)
    if (!item) {
      return false
    }

    const nuevaCantidad = item.cantidad + delta

    try {
      const carritoActualizado =
        nuevaCantidad < 1
          ? await eliminarItemCarritoApi(id)
          : await actualizarCantidadCarritoApi(id, nuevaCantidad)

      setEstado((anterior) => ({
        ...anterior,
        items: carritoActualizado.items,
        errorCarrito: '',
      }))
      notificar('Cantidad actualizada.', 'success')
      return true
    } catch (error) {
      notificar(
        error.message || 'No se pudo actualizar la cantidad.',
        'danger',
      )
      return false
    }
  }

  async function eliminarProducto(id) {
    if (!exigirSesionApi()) {
      return false
    }

    try {
      const carritoActualizado = await eliminarItemCarritoApi(id)
      setEstado((anterior) => ({
        ...anterior,
        items: carritoActualizado.items,
        errorCarrito: '',
      }))
      notificar('Producto eliminado del carrito.', 'success')
      return true
    } catch (error) {
      notificar(
        error.message || 'No se pudo eliminar el producto.',
        'danger',
      )
      return false
    }
  }

  async function vaciarCarrito() {
    if (!exigirSesionApi()) {
      return
    }

    try {
      await vaciarCarritoApi()
      setResumenPedido(null)
      setEstado((anterior) => ({
        ...anterior,
        items: [],
        conflictos: {},
        cambios: [],
        errorCarrito: '',
      }))
      notificar('Carrito vaciado.', 'success')
    } catch (error) {
      notificar(
        error.message || 'No se pudo vaciar el carrito.',
        'danger',
      )
    }
  }

  function abrirCarrito() {
    sincronizar()
    setMostrarCarrito(true)
  }

  function irAPagar() {
    if (!exigirSesionApi()) {
      return
    }

    if (carrito.length === 0) {
      notificar(
        'Agrega productos al carrito antes de continuar.',
        'danger',
      )
      return
    }

    setAviso(null)
    setMostrarCarrito(false)
    setResumenPedido({ articulos: carrito })
  }

  async function confirmarCompra() {
    try {
      const pedido = await confirmarPedidoApi()

      setResumenPedido(null)
      setMostrarCarrito(false)
      await sincronizar()

      notificar(
        `Pedido #${pedido.id} creado. Quedó en estado ${pedido.estado}.`,
        'success',
      )

      return { ok: true }
    } catch (error) {
      const mensaje =
        error.message ||
        'No se pudo completar el pedido. Inténtalo nuevamente.'

      setResumenPedido(null)
      setMostrarCarrito(true)
      await sincronizar()

      notificar(mensaje, 'danger')

      return {
        ok: false,
        mensaje,
      }
    }
  }

  return (
    <section className="pagina-interna">
      <div className="container">
        <div className="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-4">
          <div>
            <h1 className="pagina-titulo h3 mb-1">
              Tienda
            </h1>

            <p
              className="mb-0"
              style={{ color: 'var(--jugoseo-texto-tenue)' }}
            >
              Merch oficial y entradas a eventos de Jugoseo.
            </p>
          </div>

          <button
            type="button"
            className="btn jugoseo-btn-login position-relative"
            onClick={abrirCarrito}
          >
            🛒 Ver carrito

            {totalUnidades > 0 && (
              <span className="jugoseo-cart-badge">
                {totalUnidades}
              </span>
            )}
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

        {errorCarga && (
          <div className="alert alert-danger" role="alert">
            {errorCarga}
          </div>
        )}

        {estado.cargando ? (
          <p className="jugoseo-card-texto text-center py-4">
            Cargando catálogo…
          </p>
        ) : estado.errorCatalogo ? (
          <button
            type="button"
            className="btn btn-outline-light"
            onClick={sincronizar}
          >
            Reintentar
          </button>
        ) : (
          <div className="row g-4">
            {estado.productos.length === 0 ? (
              <p className="jugoseo-card-texto text-center py-4">
                No hay productos disponibles por el momento.
              </p>
            ) : (
              estado.productos.map((producto) => (
                <div
                  className="col-sm-6 col-lg-4 col-xl-3"
                  key={producto.id}
                >
                  <ProductoCard
                    key={`${producto.id}-${producto.imagen}`}
                    producto={producto}
                    agregarProducto={agregarProducto}
                    bloqueado={Boolean(estado.errorCatalogo)}
                  />
                </div>
              ))
            )}
          </div>
        )}

        <CarritoPanel
          mostrar={mostrarCarrito}
          cerrar={() => setMostrarCarrito(false)}
          items={carrito}
          conflictos={estado.conflictos}
          cambios={estado.cambios}
          aviso={aviso}
          errorCarga={errorCarga}
          cambiarCantidad={cambiarCantidad}
          eliminarProducto={eliminarProducto}
          vaciarCarrito={vaciarCarrito}
          irAPagar={irAPagar}
          errorCarrito={estado.errorCarrito}
        />

        {resumenPedido && (
          <ConfirmarPedidoModal
            items={resumenPedido.articulos}
            cerrar={() => setResumenPedido(null)}
            confirmar={confirmarCompra}
          />
        )}
      </div>
    </section>
  )
}