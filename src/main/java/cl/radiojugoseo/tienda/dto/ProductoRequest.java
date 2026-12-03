package cl.radiojugoseo.tienda.dto;

import java.util.Locale;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ProductoRequest {

    @NotBlank(message = "El código es obligatorio.")
    @Size(min = 3, max = 30, message = "El código debe tener entre 3 y 30 caracteres.")
    private String codigo;

    @NotBlank(message = "La categoría es obligatoria.")
    @Pattern(regexp = "Poleras|Tazas|Eventos", message = "Selecciona una categoría válida.")
    private String categoria;

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
    private String nombre;

    @Size(max = 500, message = "La descripción no puede superar los 500 caracteres.")
    private String descripcion;

    @NotNull(message = "El precio es obligatorio.")
    @Min(value = 0, message = "El precio no puede ser negativo.")
    private Integer precio;

    @NotNull(message = "El stock es obligatorio.")
    @Min(value = 0, message = "El stock no puede ser negativo.")
    private Integer stock;

    @NotBlank(message = "La imagen es obligatoria.")
    @Size(max = 255, message = "La ruta de la imagen no puede superar los 255 caracteres.")
    private String imagenUrl;

    public String getCodigo() { return codigo; }

    public void setCodigo(String codigo) { this.codigo = codigo == null ? null : codigo.trim().toUpperCase(Locale.ROOT); }

    public String getCategoria() { return categoria; }

    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Integer getPrecio() {
        return precio;
    }

    public void setPrecio(Integer precio) {
        this.precio = precio;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public String getImagenUrl() {
        return imagenUrl;
    }

    public void setImagenUrl(String imagenUrl) {
        this.imagenUrl = imagenUrl;
    }
}