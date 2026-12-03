package cl.radiojugoseo.tienda.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.radiojugoseo.tienda.dto.PedidoResponse;
import cl.radiojugoseo.tienda.dto.ConfirmarPedidoRequest;
import cl.radiojugoseo.tienda.entity.Carrito;
import cl.radiojugoseo.tienda.entity.CarritoItem;
import cl.radiojugoseo.tienda.entity.EstadoPedido;
import cl.radiojugoseo.tienda.entity.Pedido;
import cl.radiojugoseo.tienda.entity.PedidoDetalle;
import cl.radiojugoseo.tienda.entity.Producto;
import cl.radiojugoseo.tienda.exception.ReglaNegocioException;
import cl.radiojugoseo.tienda.repository.CarritoRepository;
import cl.radiojugoseo.tienda.repository.PedidoRepository;
import cl.radiojugoseo.tienda.repository.ProductoRepository;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private CarritoRepository carritoRepository;

    @Mock
    private ProductoRepository productoRepository;

    private PedidoService pedidoService;

    @BeforeEach
    void setUp() {
        pedidoService = new PedidoService(
                pedidoRepository,
                carritoRepository,
                productoRepository,
                "America/Santiago");
    }

    @Test
    void confirmarDesdeCarrito_conStockValido_creaPedidoDescuentaStockYVaciaCarrito() {
        Producto polera = crearProducto(1L, "Polera", 15000, 10, true);
        Carrito carrito = new Carrito();
        carrito.setId(5L);
        carrito.setUsuarioId(3L);

        CarritoItem item = new CarritoItem();
        item.setCarrito(carrito);
        item.setProducto(polera);
        item.setCantidad(2);
        carrito.getItems().add(item);

        when(carritoRepository.findByUsuarioId(3L)).thenReturn(Optional.of(carrito));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> {
            Pedido p = inv.getArgument(0);
            p.setId(50L);
            return p;
        });

        PedidoResponse response = pedidoService.confirmarDesdeCarrito(3L, resumen(1L, 2, 15000));

        assertEquals(50L, response.getId());
        assertEquals(EstadoPedido.PENDIENTE, response.getEstado());
        assertEquals(30000, response.getTotal());
        assertNotNull(response.getFechaCreacion());
        assertEquals(8, polera.getStock());
        assertTrue(carrito.getItems().isEmpty());
        verify(carritoRepository).save(carrito);
    }

    @Test
    void confirmarDesdeCarrito_cuandoEstaVacio_lanzaCarritoVacio() {
        Carrito carritoVacio = new Carrito();
        carritoVacio.setId(5L);
        carritoVacio.setUsuarioId(3L);
        when(carritoRepository.findByUsuarioId(3L)).thenReturn(Optional.of(carritoVacio));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> pedidoService.confirmarDesdeCarrito(3L, resumen(2L, 3, 7000)));

        assertEquals("CARRITO_VACIO", ex.getCodigo());
    }

    @Test
    void confirmarDesdeCarrito_cuandoStockNoAlcanza_lanzaStockInsuficiente() {
        Producto taza = crearProducto(2L, "Taza", 7000, 1, true);
        Carrito carrito = new Carrito();
        carrito.setUsuarioId(3L);

        CarritoItem item = new CarritoItem();
        item.setProducto(taza);
        item.setCantidad(3);
        carrito.getItems().add(item);

        when(carritoRepository.findByUsuarioId(3L)).thenReturn(Optional.of(carrito));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> pedidoService.confirmarDesdeCarrito(3L, resumen(2L, 3, 7000)));

        assertEquals("STOCK_INSUFICIENTE", ex.getCodigo());
    }

    @Test
    void cambiarEstado_siguiendoSecuencia_avanzaDePendienteAPreparando() {
        Pedido pedido = crearPedidoConDetalle(10L, 3L, EstadoPedido.PENDIENTE,
                crearProducto(1L, "Polera", 15000, 8, true), 2);

        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

        PedidoResponse response = pedidoService.cambiarEstado(
                10L, EstadoPedido.PREPARANDO, null);

        assertEquals(EstadoPedido.PREPARANDO, response.getEstado());
    }

    @Test
    void cambiarEstado_saltandoEtapa_lanzaTransicionInvalida() {
        Pedido pedido = crearPedidoConDetalle(10L, 3L, EstadoPedido.PENDIENTE,
                crearProducto(1L, "Polera", 15000, 8, true), 2);

        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> pedidoService.cambiarEstado(10L, EstadoPedido.ENTREGADO, null));

        assertEquals("TRANSICION_INVALIDA", ex.getCodigo());
    }

    @Test
    void cancelar_porDuenioEnPendiente_cancelaYReponeStock() {
        Producto polera = crearProducto(1L, "Polera", 15000, 8, true);
        Pedido pedido = crearPedidoConDetalle(10L, 3L, EstadoPedido.PENDIENTE, polera, 2);

        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(inv -> inv.getArgument(0));

        PedidoResponse response = pedidoService.cancelar(
                10L, 3L, false, "  Me equivoqué de talla  ");

        assertEquals(EstadoPedido.CANCELADO, response.getEstado());
        assertEquals("Me equivoqué de talla", response.getMotivoCancelacion());
        assertEquals(10, polera.getStock());
    }

    @Test
    void cancelar_porOtroUsuarioNoAdmin_lanzaOperacionNoPermitida() {
        Producto polera = crearProducto(1L, "Polera", 15000, 8, true);
        Pedido pedido = crearPedidoConDetalle(10L, 3L, EstadoPedido.PENDIENTE, polera, 2);

        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> pedidoService.cancelar(10L, 99L, false, "Intento ajeno"));

        assertEquals("OPERACION_NO_PERMITIDA", ex.getCodigo());
    }

    @Test
    void cancelar_cuandoPedidoYaEstaEntregado_lanzaPedidoNoCancelable() {
        Producto polera = crearProducto(1L, "Polera", 15000, 8, true);
        Pedido pedido = crearPedidoConDetalle(10L, 3L, EstadoPedido.ENTREGADO, polera, 2);

        when(pedidoRepository.findById(10L)).thenReturn(Optional.of(pedido));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> pedidoService.cancelar(10L, 3L, true, "Tarde"));

        assertEquals("PEDIDO_NO_CANCELABLE", ex.getCodigo());
    }

    @Test
    void confirmar_conPrecioDistinto_rechazaSinDescontarStock() {
        Producto polera = crearProducto(1L, "Polera", 15000, 10, true);
        Carrito carrito = new Carrito();
        carrito.setUsuarioId(3L);
        CarritoItem item = new CarritoItem();
        item.setProducto(polera);
        item.setCantidad(2);
        carrito.getItems().add(item);
        when(carritoRepository.findByUsuarioId(3L)).thenReturn(Optional.of(carrito));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> pedidoService.confirmarDesdeCarrito(3L, resumen(1L, 2, 14000)));
        assertEquals("RESUMEN_CAMBIADO", ex.getCodigo());
        assertEquals(10, polera.getStock());
        assertEquals(1, carrito.getItems().size());
        org.mockito.Mockito.verifyNoInteractions(pedidoRepository, productoRepository);
    }

    private ConfirmarPedidoRequest resumen(Long id, int cantidad, int precio) {
        return new ConfirmarPedidoRequest(List.of(new ConfirmarPedidoRequest.Linea(id, cantidad, precio)));
    }

    private Producto crearProducto(
            Long id, String nombre, Integer precio, Integer stock, boolean activo) {
        Producto p = new Producto();
        p.setId(id);
        p.setNombre(nombre);
        p.setPrecio(precio);
        p.setStock(stock);
        p.setImagenUrl("img/test.png");
        p.setActivo(activo);
        return p;
    }

    private Pedido crearPedidoConDetalle(
            Long pedidoId, Long usuarioId, EstadoPedido estado,
            Producto producto, int cantidad) {
        Pedido pedido = new Pedido();
        pedido.setId(pedidoId);
        pedido.setUsuarioId(usuarioId);
        pedido.setEstado(estado);
        pedido.setTotal(producto.getPrecio() * cantidad);

        PedidoDetalle detalle = new PedidoDetalle();
        detalle.setPedido(pedido);
        detalle.setProducto(producto);
        detalle.setCantidad(cantidad);
        detalle.setPrecioUnitario(producto.getPrecio());
        pedido.getDetalles().add(detalle);

        return pedido;
    }
}