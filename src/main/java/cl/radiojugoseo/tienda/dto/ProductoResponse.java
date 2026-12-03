package cl.radiojugoseo.tienda.dto;

import cl.radiojugoseo.tienda.entity.Producto;

public class ProductoResponse {

    private Long id;
    private String codigo;
    private String categoria;
    private String nombre;
    private String descripcion;
    private Integer precio;
    private Integer stock;
    private String imagenUrl;

    public static ProductoResponse desdeEntidad(Producto producto) {
        ProductoResponse dto = new ProductoResponse();
        dto.id = producto.getId();
        dto.codigo = producto.getCodigo();
        dto.categoria = producto.getCategoria();
        dto.nombre = producto.getNombre();
        dto.descripcion = producto.getDescripcion();
        dto.precio = producto.getPrecio();
        dto.stock = producto.getStock();
        dto.imagenUrl = producto.getImagenUrl();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() { return codigo; }

    public String getCategoria() { return categoria; }

    public String getNombre() {
        return nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public Integer getPrecio() {
        return precio;
    }

    public Integer getStock() {
        return stock;
    }

    public String getImagenUrl() {
        return imagenUrl;
    }
}