package cl.radiojugoseo.tienda.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.radiojugoseo.tienda.dto.ActualizarCantidadRequest;
import cl.radiojugoseo.tienda.dto.AgregarItemCarritoRequest;
import cl.radiojugoseo.tienda.dto.CarritoResponse;
import cl.radiojugoseo.tienda.entity.Carrito;
import cl.radiojugoseo.tienda.entity.CarritoItem;
import cl.radiojugoseo.tienda.entity.Producto;
import cl.radiojugoseo.tienda.exception.RecursoNoEncontradoException;
import cl.radiojugoseo.tienda.exception.ReglaNegocioException;
import cl.radiojugoseo.tienda.repository.CarritoRepository;
import cl.radiojugoseo.tienda.repository.ProductoRepository;

@ExtendWith(MockitoExtension.class)
class CarritoServiceTest {

    @Mock
    private CarritoRepository carritoRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private CarritoService carritoService;

    @Test
    void obtenerPorUsuario_cuandoNoTieneCarrito_devuelveCarritoVacio() {
        when(carritoRepository.findByUsuarioId(7L)).thenReturn(Optional.empty());

        CarritoResponse response = carritoService.obtenerPorUsuario(7L);

        assertNull(response.getId());
        assertEquals(7L, response.getUsuarioId());
        assertTrue(response.getItems().isEmpty());
        assertEquals(0, response.getTotal());
    }

    @Test
    void agregarItem_cuandoNoExisteCarrito_creaYAgregaProducto() {
        Producto polera = crearProducto(1L, "Polera", 10000, 5, true);
        when(productoRepository.findByIdAndActivoTrue(1L)).thenReturn(Optional.of(polera));
        when(carritoRepository.findByUsuarioId(7L)).thenReturn(Optional.empty());
        when(carritoRepository.save(any(Carrito.class))).thenAnswer(inv -> {
            Carrito c = inv.getArgument(0);
            if (c.getId() == null) {
                c.setId(100L);
            }
            return c;
        });

        AgregarItemCarritoRequest request = new AgregarItemCarritoRequest();
        request.setProductoId(1L);
        request.setCantidad(2);

        CarritoResponse response = carritoService.agregarItem(7L, request);

        assertEquals(1, response.getItems().size());
        assertEquals(2, response.getItems().get(0).getCantidad());
        assertEquals(20000, response.getTotal());
    }

    @Test
    void agregarItem_cuandoProductoYaExiste_sumaCantidades() {
        Producto polera = crearProducto(1L, "Polera", 10000, 10, true);
        Carrito carrito = crearCarritoConItem(100L, 7L, polera, 2);

        when(productoRepository.findByIdAndActivoTrue(1L)).thenReturn(Optional.of(polera));
        when(carritoRepository.findByUsuarioId(7L)).thenReturn(Optional.of(carrito));
        when(carritoRepository.save(any(Carrito.class))).thenAnswer(inv -> inv.getArgument(0));

        AgregarItemCarritoRequest request = new AgregarItemCarritoRequest();
        request.setProductoId(1L);
        request.setCantidad(3);

        CarritoResponse response = carritoService.agregarItem(7L, request);

        assertEquals(1, response.getItems().size());
        assertEquals(5, response.getItems().get(0).getCantidad());
        assertEquals(50000, response.getTotal());
    }

    @Test
    void agregarItem_cuandoSuperaStock_lanzaReglaNegocioException() {
        Producto taza = crearProducto(2L, "Taza", 6990, 3, true);
        Carrito carrito = crearCarritoConItem(100L, 7L, taza, 2);

        when(productoRepository.findByIdAndActivoTrue(2L)).thenReturn(Optional.of(taza));
        when(carritoRepository.findByUsuarioId(7L)).thenReturn(Optional.of(carrito));

        AgregarItemCarritoRequest request = new AgregarItemCarritoRequest();
        request.setProductoId(2L);
        request.setCantidad(2);

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> carritoService.agregarItem(7L, request));

        assertEquals("STOCK_INSUFICIENTE", ex.getCodigo());
    }

    @Test
    void actualizarCantidad_cuandoEsValida_actualizaSubtotal() {
        Producto polera = crearProducto(1L, "Polera", 10000, 8, true);
        Carrito carrito = crearCarritoConItem(100L, 7L, polera, 1);

        when(carritoRepository.findByUsuarioId(7L)).thenReturn(Optional.of(carrito));
        when(carritoRepository.save(any(Carrito.class))).thenAnswer(inv -> inv.getArgument(0));

        ActualizarCantidadRequest request = new ActualizarCantidadRequest();
        request.setCantidad(4);

        CarritoResponse response = carritoService.actualizarCantidad(7L, 1L, request);

        assertEquals(4, response.getItems().get(0).getCantidad());
        assertEquals(40000, response.getTotal());
    }

    @Test
    void eliminarItem_cuandoNoEstaEnCarrito_lanzaRecursoNoEncontrado() {
        Producto polera = crearProducto(1L, "Polera", 10000, 8, true);
        Carrito carrito = crearCarritoConItem(100L, 7L, polera, 1);
        when(carritoRepository.findByUsuarioId(7L)).thenReturn(Optional.of(carrito));

        assertThrows(RecursoNoEncontradoException.class,
                () -> carritoService.eliminarItem(7L, 99L));
    }

    @Test
    void vaciar_limpiaItemsYGuardaCarrito() {
        Producto polera = crearProducto(1L, "Polera", 10000, 8, true);
        Carrito carrito = crearCarritoConItem(100L, 7L, polera, 2);
        when(carritoRepository.findByUsuarioId(7L)).thenReturn(Optional.of(carrito));

        carritoService.vaciar(7L);

        assertTrue(carrito.getItems().isEmpty());
        verify(carritoRepository).save(carrito);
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

    private Carrito crearCarritoConItem(
            Long carritoId, Long usuarioId, Producto producto, int cantidad) {
        Carrito carrito = new Carrito();
        carrito.setId(carritoId);
        carrito.setUsuarioId(usuarioId);

        CarritoItem item = new CarritoItem();
        item.setId(1L);
        item.setCarrito(carrito);
        item.setProducto(producto);
        item.setCantidad(cantidad);
        carrito.getItems().add(item);

        return carrito;
    }
}