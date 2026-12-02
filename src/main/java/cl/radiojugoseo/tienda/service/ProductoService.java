package cl.radiojugoseo.tienda.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.radiojugoseo.tienda.dto.ProductoRequest;
import cl.radiojugoseo.tienda.dto.ProductoResponse;
import cl.radiojugoseo.tienda.entity.Producto;
import cl.radiojugoseo.tienda.exception.RecursoNoEncontradoException;
import cl.radiojugoseo.tienda.repository.ProductoRepository;

@Service
public class ProductoService {

    private final ProductoRepository productoRepository;

    public ProductoService(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> listarActivos() {
        return productoRepository.findByActivoTrue()
                .stream()
                .map(ProductoResponse::desdeEntidad)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtenerPorId(Long id) {
        Producto producto = productoRepository.findByIdAndActivoTrue(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Producto no encontrado con id: " + id));
        return ProductoResponse.desdeEntidad(producto);
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest request) {
        Producto producto = new Producto();
        aplicarDatos(producto, request);
        producto.setActivo(true);

        return ProductoResponse.desdeEntidad(
                productoRepository.save(producto));
    }

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoRequest request) {
        Producto producto = productoRepository.findByIdAndActivoTrue(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Producto no encontrado con id: " + id));

        aplicarDatos(producto, request);

        return ProductoResponse.desdeEntidad(
                productoRepository.save(producto));
    }

    @Transactional
    public void eliminar(Long id) {
        Producto producto = productoRepository.findByIdAndActivoTrue(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Producto no encontrado con id: " + id));

        producto.setActivo(false);
        productoRepository.save(producto);
    }

    private void aplicarDatos(Producto producto, ProductoRequest request) {
        producto.setNombre(request.getNombre().trim());
        producto.setDescripcion(request.getDescripcion() != null
                ? request.getDescripcion().trim()
                : null);
        producto.setPrecio(request.getPrecio());
        producto.setStock(request.getStock());
        producto.setImagenUrl(request.getImagenUrl().trim());
    }
}