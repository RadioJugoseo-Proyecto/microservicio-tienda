package cl.radiojugoseo.tienda.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import cl.radiojugoseo.tienda.dto.AgregarItemCarritoRequest;
import cl.radiojugoseo.tienda.dto.ConfirmarPedidoRequest;
import cl.radiojugoseo.tienda.entity.EstadoPedido;
import cl.radiojugoseo.tienda.entity.Producto;
import cl.radiojugoseo.tienda.repository.CarritoRepository;
import cl.radiojugoseo.tienda.repository.PedidoRepository;
import cl.radiojugoseo.tienda.repository.ProductoRepository;

@SpringBootTest
@TestPropertySource(properties = {
    "JWT_SECRET=MTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTI="
})
class ConsistenciaTiendaTest {
    @Autowired ProductoRepository productos;
    @Autowired CarritoRepository carritos;
    @Autowired PedidoRepository pedidos;
    @Autowired CarritoService carritoService;
    @Autowired PedidoService pedidoService;
    @Autowired PlatformTransactionManager txManager;

    private TransactionTemplate nuevaTx() {
        TransactionTemplate tx = new TransactionTemplate(txManager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return tx;
    }

    private Long crearProducto(int stock) {
        Producto p = new Producto();
        p.setCodigo("CON" + UUID.randomUUID().toString().replace("-", "").substring(0, 20));
        p.setCategoria("Poleras");
        p.setNombre("Producto de consistencia");
        p.setPrecio(1000);
        p.setStock(stock);
        p.setImagenUrl("img/test.png");
        p.setActivo(true);
        return productos.saveAndFlush(p).getId();
    }

    private void agregar(Long usuario, Long producto) {
        AgregarItemCarritoRequest req = new AgregarItemCarritoRequest();
        req.setProductoId(producto);
        req.setCantidad(1);
        carritoService.agregarItem(usuario, req);
    }

    private ConfirmarPedidoRequest resumen(Long producto) {
        return new ConfirmarPedidoRequest(List.of(new ConfirmarPedidoRequest.Linea(producto, 1, 1000)));
    }

    @Test
    void dosComprasConLecturaObsoleta_soloUnaPersiste() {
        Long producto = crearProducto(1);
        long a = 91001L, b = 91002L;
        agregar(a, producto);
        agregar(b, producto);
        assertThrows(OptimisticLockingFailureException.class, () -> nuevaTx().executeWithoutResult(outer -> {
            // A lee la última unidad antes de que B confirme su compra.
            assertEquals(1, productos.findById(producto).orElseThrow().getStock());
            nuevaTx().executeWithoutResult(inner -> pedidoService.confirmarDesdeCarrito(b, resumen(producto)));
            pedidoService.confirmarDesdeCarrito(a, resumen(producto));
        }));
        assertEquals(0, productos.findById(producto).orElseThrow().getStock());
        assertTrue(pedidos.findByUsuarioIdOrderByFechaCreacionDesc(a).isEmpty());
        assertEquals(1, pedidos.findByUsuarioIdOrderByFechaCreacionDesc(b).size());
        assertEquals(1, carritoService.obtenerPorUsuario(a).getItems().size());
        assertTrue(carritoService.obtenerPorUsuario(b).getItems().isEmpty());
    }

    @Test
    void cancelacionConLecturaObsoleta_noReponeDosVeces() {
        Long producto = crearProducto(1);
        long usuario = 91003L;
        agregar(usuario, producto);
        Long pedido = pedidoService.confirmarDesdeCarrito(usuario, resumen(producto)).getId();
        assertThrows(OptimisticLockingFailureException.class, () -> nuevaTx().executeWithoutResult(outer -> {
            assertEquals(EstadoPedido.PENDIENTE, pedidos.findById(pedido).orElseThrow().getEstado());
            productos.findById(producto).orElseThrow();
            nuevaTx().executeWithoutResult(inner -> pedidoService.cancelar(pedido, usuario, false, "Prueba"));
            pedidoService.cancelar(pedido, usuario, false, "Repetición");
        }));
        assertEquals(1, productos.findById(producto).orElseThrow().getStock());
        assertEquals(EstadoPedido.CANCELADO, pedidos.findById(pedido).orElseThrow().getEstado());
    }

    @Test
    void cambiosSimultaneosDeCarrito_noSobrescribenLaCantidad() {
        Long producto = crearProducto(5);
        long usuario = 91004L;
        agregar(usuario, producto);
        assertThrows(OptimisticLockingFailureException.class, () -> nuevaTx().executeWithoutResult(outer -> {
            var carrito = carritos.findByUsuarioId(usuario).orElseThrow();
            assertEquals(1, carrito.getItems().get(0).getCantidad());
            nuevaTx().executeWithoutResult(inner -> agregar(usuario, producto));
            agregar(usuario, producto);
        }));
        assertEquals(2, carritoService.obtenerPorUsuario(usuario).getItems().get(0).getCantidad());
    }
}
