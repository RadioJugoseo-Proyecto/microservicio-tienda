package cl.radiojugoseo.tienda.dto;

import cl.radiojugoseo.tienda.entity.CarritoItem;
import cl.radiojugoseo.tienda.entity.Producto;

public class CarritoItemResponse {

    private Long productoId;
    private String nombre;
    private Integer precio;
    private Integer cantidad;
    private Integer subtotal;
    private Integer stockDisponible;
    private String imagenUrl;

    public static CarritoItemResponse desdeEntidad(CarritoItem item) {
        Producto producto = item.getProducto();
        CarritoItemResponse dto = new CarritoItemResponse();
        dto.productoId = producto.getId();
        dto.nombre = producto.getNombre();
        dto.precio = producto.getPrecio();
        dto.cantidad = item.getCantidad();
        dto.subtotal = producto.getPrecio() * item.getCantidad();
        dto.stockDisponible = producto.getStock();
        dto.imagenUrl = producto.getImagenUrl();
        return dto;
    }

    public Long getProductoId() {
        return productoId;
    }

    public String getNombre() {
        return nombre;
    }

    public Integer getPrecio() {
        return precio;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public Integer getSubtotal() {
        return subtotal;
    }

    public Integer getStockDisponible() {
        return stockDisponible;
    }

    public String getImagenUrl() {
        return imagenUrl;
    }
}