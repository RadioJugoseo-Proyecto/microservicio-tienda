package cl.radiojugoseo.tienda.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import cl.radiojugoseo.tienda.exception.ReglaNegocioException;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import cl.radiojugoseo.tienda.dto.ProductoRequest;
import cl.radiojugoseo.tienda.dto.ProductoResponse;
import cl.radiojugoseo.tienda.entity.Producto;
import cl.radiojugoseo.tienda.exception.RecursoNoEncontradoException;
import cl.radiojugoseo.tienda.repository.ProductoRepository;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private ProductoService productoService;

    @Test
    void listarActivos_devuelveSoloProductosActivos() {
        Producto polera = crearProducto(1L, "Polera Jugoseo", 19990, 10, true);
        Producto taza = crearProducto(2L, "Taza Jugoseo", 6990, 25, true);
        when(productoRepository.findByActivoTrue()).thenReturn(List.of(polera, taza));

        List<ProductoResponse> resultado = productoService.listarActivos();

        assertEquals(2, resultado.size());
        assertEquals("Polera Jugoseo", resultado.get(0).getNombre());
        assertEquals(6990, resultado.get(1).getPrecio());
    }

    @Test
    void obtenerPorId_cuandoExiste_devuelveProducto() {
        Producto polera = crearProducto(1L, "Polera Jugoseo", 19990, 10, true);
        when(productoRepository.findByIdAndActivoTrue(1L)).thenReturn(Optional.of(polera));

        ProductoResponse resultado = productoService.obtenerPorId(1L);

        assertNotNull(resultado);
        assertEquals(1L, resultado.getId());
        assertEquals("Polera Jugoseo", resultado.getNombre());
    }

    @Test
    void obtenerPorId_cuandoNoExiste_lanzaRecursoNoEncontrado() {
        when(productoRepository.findByIdAndActivoTrue(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> productoService.obtenerPorId(99L));
    }

    @Test
    void crear_guardaProductoActivoConDatosRecortados() {
        ProductoRequest request = new ProductoRequest();
        request.setCodigo("  pol010  ");
        request.setCategoria("Poleras");
        request.setNombre("  Gorro Jugoseo  ");
        request.setDescripcion("  Edición invierno  ");
        request.setPrecio(12990);
        request.setStock(15);
        request.setImagenUrl("  img/gorro.png  ");

        when(productoRepository.saveAndFlush(any(Producto.class))).thenAnswer(inv -> {
            Producto p = inv.getArgument(0);
            p.setId(10L);
            return p;
        });

        ProductoResponse creado = productoService.crear(request);

        ArgumentCaptor<Producto> captor = ArgumentCaptor.forClass(Producto.class);
        verify(productoRepository).saveAndFlush(captor.capture());

        Producto guardado = captor.getValue();
        assertTrue(guardado.getActivo());
        assertEquals("POL010", guardado.getCodigo());
        assertEquals("Poleras", creado.getCategoria());
        assertEquals("POL010", creado.getCodigo());
        assertEquals("Gorro Jugoseo", guardado.getNombre());
        assertEquals("Edición invierno", guardado.getDescripcion());
        assertEquals("img/gorro.png", guardado.getImagenUrl());
        assertEquals(10L, creado.getId());
    }

    @Test
    void actualizar_cuandoExiste_modificaYGuardaProducto() {
        Producto existente = crearProducto(1L, "Polera Antigua", 15000, 5, true);
        when(productoRepository.findByIdAndActivoTrue(1L)).thenReturn(Optional.of(existente));
        when(productoRepository.saveAndFlush(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoRequest request = new ProductoRequest();
        request.setCodigo("POL001");
        request.setCategoria("Poleras");
        request.setNombre("Polera Renovada");
        request.setDescripcion("Nueva tela");
        request.setPrecio(18990);
        request.setStock(20);
        request.setImagenUrl("img/polera-nueva.png");

        ProductoResponse actualizado = productoService.actualizar(1L, request);

        assertEquals("Polera Renovada", actualizado.getNombre());
        assertEquals(18990, actualizado.getPrecio());
        assertEquals(20, actualizado.getStock());
    }

    @Test
    void eliminar_cuandoExiste_aplicaBorradoLogico() {
        Producto existente = crearProducto(1L, "Polera Jugoseo", 19990, 10, true);
        when(productoRepository.findByIdAndActivoTrue(1L)).thenReturn(Optional.of(existente));

        productoService.eliminar(1L);

        assertFalse(existente.getActivo());
        verify(productoRepository).save(existente);
    }

    @Test
    void eliminar_cuandoNoExiste_noGuardaCambios() {
        when(productoRepository.findByIdAndActivoTrue(50L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> productoService.eliminar(50L));
        verify(productoRepository, never()).save(any());
    }

    @Test
    void crear_rechazaCodigoDuplicado() {
        ProductoRequest request = new ProductoRequest();
        request.setCodigo("pol001");
        when(productoRepository.existsByCodigo("POL001")).thenReturn(true);
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> productoService.crear(request));
        assertEquals("CODIGO_DUPLICADO", ex.getCodigo());
        verify(productoRepository, never()).saveAndFlush(any());
    }

    @Test
    void actualizar_rechazaCodigoDeOtroProducto() {
        Producto existente = crearProducto(1L, "Polera", 10000, 5, true);
        ProductoRequest request = new ProductoRequest();
        request.setCodigo("TAZ001");
        when(productoRepository.findByIdAndActivoTrue(1L)).thenReturn(Optional.of(existente));
        when(productoRepository.existsByCodigoAndIdNot("TAZ001", 1L)).thenReturn(true);
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> productoService.actualizar(1L, request));
        assertEquals("CODIGO_DUPLICADO", ex.getCodigo());
        verify(productoRepository, never()).saveAndFlush(any());
    }

    @Test
    void crear_traduceConflictoDeIntegridadAlGuardar() {
        ProductoRequest request = new ProductoRequest();
        request.setCodigo("POL001");
        request.setCategoria("Poleras");
        request.setNombre("Polera");
        request.setPrecio(10000);
        request.setStock(5);
        request.setImagenUrl("img/polera.png");
        when(productoRepository.saveAndFlush(any(Producto.class)))
                .thenThrow(new DataIntegrityViolationException("conflicto"));
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> productoService.crear(request));
        assertEquals("PRODUCTO_CONFLICTO", ex.getCodigo());
    }

    private Producto crearProducto(
            Long id, String nombre, Integer precio, Integer stock, boolean activo) {
        Producto p = new Producto();
        p.setId(id);
        p.setCodigo("POL" + id);
        p.setCategoria("Poleras");
        p.setNombre(nombre);
        p.setDescripcion("Descripción de prueba");
        p.setPrecio(precio);
        p.setStock(stock);
        p.setImagenUrl("img/test.png");
        p.setActivo(activo);
        return p;
    }
}