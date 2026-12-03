package cl.radiojugoseo.tienda.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

@Service
public class CarritoService {

    private final CarritoRepository carritoRepository;
    private final ProductoRepository productoRepository;

    public CarritoService(
            CarritoRepository carritoRepository,
            ProductoRepository productoRepository) {
        this.carritoRepository = carritoRepository;
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public CarritoResponse obtenerPorUsuario(Long usuarioId) {
        return carritoRepository.findByUsuarioId(usuarioId)
                .map(CarritoResponse::desdeEntidad)
                .orElseGet(() -> CarritoResponse.vacio(usuarioId));
    }

    @Transactional
    public CarritoResponse agregarItem(
            Long usuarioId,
            AgregarItemCarritoRequest request) {

        Producto producto = productoRepository
                .findByIdAndActivoTrue(request.getProductoId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El producto no está disponible."));

        Carrito carrito = carritoRepository.findByUsuarioId(usuarioId)
                .orElseGet(() -> crearCarrito(usuarioId));

        Optional<CarritoItem> existente = carrito.getItems()
                .stream()
                .filter(item -> item.getProducto().getId().equals(producto.getId()))
                .findFirst();

        long cantidadFinal = (long) request.getCantidad()
                + existente.map(CarritoItem::getCantidad).orElse(0);

        if (cantidadFinal > producto.getStock()) {
            throw new ReglaNegocioException(
                    "STOCK_INSUFICIENTE",
                    "Hay " + producto.getStock()
                            + " unidades disponibles de \"" + producto.getNombre() + "\".");
        }

        if (existente.isPresent()) {
            existente.get().setCantidad((int) cantidadFinal);
        } else {
            CarritoItem nuevoItem = new CarritoItem();
            nuevoItem.setCarrito(carrito);
            nuevoItem.setProducto(producto);
            nuevoItem.setCantidad(request.getCantidad());
            carrito.getItems().add(nuevoItem);
        }

        carrito.marcarCambio();
        return CarritoResponse.desdeEntidad(
                carritoRepository.save(carrito));
    }

    @Transactional
    public CarritoResponse actualizarCantidad(
            Long usuarioId,
            Long productoId,
            ActualizarCantidadRequest request) {

        Carrito carrito = carritoRepository.findByUsuarioId(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El carrito no existe."));

        CarritoItem item = carrito.getItems()
                .stream()
                .filter(i -> i.getProducto().getId().equals(productoId))
                .findFirst()
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El producto no está en el carrito."));

        Producto producto = item.getProducto();

        if (!Boolean.TRUE.equals(producto.getActivo())) {
            throw new ReglaNegocioException(
                    "PRODUCTO_NO_DISPONIBLE",
                    "El producto ya no está disponible en el catálogo.");
        }

        if (request.getCantidad() > producto.getStock()) {
            throw new ReglaNegocioException(
                    "STOCK_INSUFICIENTE",
                    "Hay " + producto.getStock()
                            + " unidades disponibles de \"" + producto.getNombre() + "\".");
        }

        item.setCantidad(request.getCantidad());

        carrito.marcarCambio();
        return CarritoResponse.desdeEntidad(
                carritoRepository.save(carrito));
    }

    @Transactional
    public CarritoResponse eliminarItem(Long usuarioId, Long productoId) {
        Carrito carrito = carritoRepository.findByUsuarioId(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El carrito no existe."));

        boolean eliminado = carrito.getItems()
                .removeIf(item -> item.getProducto().getId().equals(productoId));

        if (!eliminado) {
            throw new RecursoNoEncontradoException(
                    "El producto no está en el carrito.");
        }

        carrito.marcarCambio();
        return CarritoResponse.desdeEntidad(
                carritoRepository.save(carrito));
    }

    @Transactional
    public void vaciar(Long usuarioId) {
        carritoRepository.findByUsuarioId(usuarioId).ifPresent(carrito -> {
            carrito.getItems().clear();
            carrito.marcarCambio();
            carritoRepository.save(carrito);
        });
    }

    private Carrito crearCarrito(Long usuarioId) {
        Carrito nuevo = new Carrito();
        nuevo.setUsuarioId(usuarioId);
        return carritoRepository.save(nuevo);
    }
}