package cl.radiojugoseo.tienda.dto;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record ConfirmarPedidoRequest(
        @NotEmpty List<@NotNull @Valid Linea> articulos) {
    public record Linea(
            @NotNull @Min(1) Long productoId,
            @NotNull @Min(1) Integer cantidad,
            @NotNull @Min(0) Integer precioUnitario) {}
}
