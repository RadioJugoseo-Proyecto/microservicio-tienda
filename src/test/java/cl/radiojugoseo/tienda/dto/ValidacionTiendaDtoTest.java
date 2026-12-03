package cl.radiojugoseo.tienda.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ValidacionTiendaDtoTest {

    private static Validator validator;

    @BeforeAll
    static void inicializarValidador() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void productoRequest_validoNoGeneraViolaciones() {
        ProductoRequest dto = new ProductoRequest();
        dto.setCodigo(" pol001 ");
        dto.setCategoria("Poleras");
        dto.setNombre("Polera Jugoseo Classic");
        dto.setDescripcion("Polera oficial 100% algodón");
        dto.setPrecio(19990);
        dto.setStock(15);
        dto.setImagenUrl("img/polera-classic.png");

        Set<ConstraintViolation<ProductoRequest>> errores = validator.validate(dto);
        assertTrue(errores.isEmpty());
    }

    @Test
    void productoRequest_rechazaNombreVacioOPrecioYStockNegativos() {
        ProductoRequest dto = new ProductoRequest();
        dto.setNombre("   ");
        dto.setPrecio(-100);
        dto.setStock(-5);
        dto.setImagenUrl("");

        Set<ConstraintViolation<ProductoRequest>> errores = validator.validate(dto);
        assertFalse(errores.isEmpty());
    }

    @Test
    void productoRequest_rechazaCodigoCortoYCategoriaInvalida() {
        ProductoRequest dto = new ProductoRequest();
        dto.setCodigo("x");
        dto.setCategoria("Otra");
        dto.setNombre("Producto");
        dto.setPrecio(1000);
        dto.setStock(2);
        dto.setImagenUrl("img/test.png");
        var campos = validator.validate(dto).stream()
                .map(e -> e.getPropertyPath().toString()).toList();
        assertTrue(campos.contains("codigo"));
        assertTrue(campos.contains("categoria"));
    }

    @Test
    void productoRequest_rechazaCodigoYCategoriaAusentes() {
        ProductoRequest dto = new ProductoRequest();
        dto.setNombre("Producto");
        dto.setPrecio(1000);
        dto.setStock(2);
        dto.setImagenUrl("img/test.png");
        var campos = validator.validate(dto).stream()
                .map(e -> e.getPropertyPath().toString()).toList();
        assertTrue(campos.contains("codigo"));
        assertTrue(campos.contains("categoria"));
    }

    @Test
    void agregarItemCarritoRequest_rechazaCantidadMenorAUnoOProductoNulo() {
        AgregarItemCarritoRequest dto = new AgregarItemCarritoRequest();
        dto.setProductoId(null);
        dto.setCantidad(0);

        Set<ConstraintViolation<AgregarItemCarritoRequest>> errores = validator.validate(dto);
        assertFalse(errores.isEmpty());
    }

    @Test
    void agregarItemCarritoRequest_validoNoGeneraViolaciones() {
        AgregarItemCarritoRequest dto = new AgregarItemCarritoRequest();
        dto.setProductoId(1L);
        dto.setCantidad(2);

        Set<ConstraintViolation<AgregarItemCarritoRequest>> errores = validator.validate(dto);
        assertTrue(errores.isEmpty());
    }
}