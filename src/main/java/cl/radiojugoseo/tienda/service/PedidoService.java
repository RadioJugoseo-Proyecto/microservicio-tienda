package cl.radiojugoseo.tienda.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.radiojugoseo.tienda.dto.PedidoResponse;
import cl.radiojugoseo.tienda.dto.ConfirmarPedidoRequest;
import cl.radiojugoseo.tienda.entity.Carrito;
import cl.radiojugoseo.tienda.entity.CarritoItem;
import cl.radiojugoseo.tienda.entity.EstadoPedido;
import cl.radiojugoseo.tienda.entity.Pedido;
import cl.radiojugoseo.tienda.entity.PedidoDetalle;
import cl.radiojugoseo.tienda.entity.Producto;
import cl.radiojugoseo.tienda.exception.RecursoNoEncontradoException;
import cl.radiojugoseo.tienda.exception.ReglaNegocioException;
import cl.radiojugoseo.tienda.repository.CarritoRepository;
import cl.radiojugoseo.tienda.repository.PedidoRepository;
import cl.radiojugoseo.tienda.repository.ProductoRepository;

@Service
public class PedidoService {

    private static final Set<EstadoPedido> ESTADOS_CANCELABLES = EnumSet.of(
            EstadoPedido.PENDIENTE,
            EstadoPedido.PREPARANDO,
            EstadoPedido.ENVIADO);

    private final PedidoRepository pedidoRepository;
    private final CarritoRepository carritoRepository;
    private final ProductoRepository productoRepository;
    private final ZoneId zonaHoraria;

    public PedidoService(
            PedidoRepository pedidoRepository,
            CarritoRepository carritoRepository,
            ProductoRepository productoRepository,
            @Value("${jugoseo.zona-horaria:America/Santiago}") String zonaHoraria) {
        this.pedidoRepository = pedidoRepository;
        this.carritoRepository = carritoRepository;
        this.productoRepository = productoRepository;
        this.zonaHoraria = ZoneId.of(zonaHoraria);
    }

    @Transactional
    public PedidoResponse confirmarDesdeCarrito(Long usuarioId, ConfirmarPedidoRequest resumen) {
        Carrito carrito = carritoRepository.findByUsuarioId(usuarioId)
                .orElseThrow(() -> new ReglaNegocioException(
                        "CARRITO_VACIO",
                        "El carrito está vacío."));

        if (carrito.getItems().isEmpty()) {
            throw new ReglaNegocioException(
                    "CARRITO_VACIO",
                    "El carrito está vacío.");
        }

        comprobarResumen(carrito, resumen);

        Pedido pedido = new Pedido();
        pedido.setUsuarioId(usuarioId);
        pedido.setFechaCreacion(LocalDateTime.now(zonaHoraria));
        pedido.setEstado(EstadoPedido.PENDIENTE);

        int totalCalculado = 0;

        for (CarritoItem item : carrito.getItems()) {
            Producto producto = item.getProducto();

            if (!Boolean.TRUE.equals(producto.getActivo())) {
                throw new ReglaNegocioException(
                        "PRODUCTO_NO_DISPONIBLE",
                        "El producto \"" + producto.getNombre() + "\" ya no está disponible.");
            }

            if (item.getCantidad() > producto.getStock()) {
                throw new ReglaNegocioException(
                        "STOCK_INSUFICIENTE",
                        "Hay " + producto.getStock()
                                + " unidades disponibles de \"" + producto.getNombre() + "\".");
            }

            long subtotal = (long) producto.getPrecio() * item.getCantidad();
            if (subtotal > Integer.MAX_VALUE - (long) totalCalculado) {
                throw new ReglaNegocioException("TOTAL_INVALIDO", "El total supera el límite permitido.");
            }

            producto.setStock(producto.getStock() - item.getCantidad());
            productoRepository.save(producto);

            PedidoDetalle detalle = new PedidoDetalle();
            detalle.setPedido(pedido);
            detalle.setProducto(producto);
            detalle.setCantidad(item.getCantidad());
            detalle.setPrecioUnitario(producto.getPrecio());
            pedido.getDetalles().add(detalle);

            totalCalculado += (int) subtotal;
        }

        pedido.setTotal(totalCalculado);

        Pedido guardado = pedidoRepository.save(pedido);

        carrito.getItems().clear();
        carrito.marcarCambio();
        carritoRepository.save(carrito);

        return PedidoResponse.desdeEntidad(guardado);
    }

    private void comprobarResumen(Carrito carrito, ConfirmarPedidoRequest resumen) {
        if (resumen == null || resumen.articulos() == null ||
                resumen.articulos().size() != carrito.getItems().size()) {
            throw resumenCambiado();
        }
        Map<Long, ConfirmarPedidoRequest.Linea> porId = new HashMap<>();
        for (ConfirmarPedidoRequest.Linea linea : resumen.articulos()) {
            if (linea == null || linea.productoId() == null ||
                    porId.putIfAbsent(linea.productoId(), linea) != null) {
                throw resumenCambiado();
            }
        }
        for (CarritoItem item : carrito.getItems()) {
            Producto producto = item.getProducto();
            ConfirmarPedidoRequest.Linea linea = porId.get(producto.getId());
            if (linea == null || !item.getCantidad().equals(linea.cantidad()) ||
                    !producto.getPrecio().equals(linea.precioUnitario())) {
                throw resumenCambiado();
            }
        }
    }

    private ReglaNegocioException resumenCambiado() {
        return new ReglaNegocioException("RESUMEN_CAMBIADO",
                "El carrito o sus precios cambiaron. Revisa el resumen antes de confirmar.");
    }

    @Transactional(readOnly = true)
    public java.util.List<PedidoResponse> listarPropios(Long usuarioId) {
        return pedidoRepository.findByUsuarioIdOrderByFechaCreacionDesc(usuarioId)
                .stream()
                .map(PedidoResponse::desdeEntidad)
                .toList();
    }

    @Transactional(readOnly = true)
    public java.util.List<PedidoResponse> listarTodos() {
        return pedidoRepository.findAllByOrderByFechaCreacionDesc()
                .stream()
                .map(PedidoResponse::desdeEntidad)
                .toList();
    }

    @Transactional
    public PedidoResponse cambiarEstado(
            Long pedidoId,
            EstadoPedido nuevoEstado,
            String motivoCancelacion) {

        if (nuevoEstado == EstadoPedido.CANCELADO) {
            return cancelarInterno(pedidoId, motivoCancelacion);
        }

        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Pedido no encontrado con id: " + pedidoId));

        if (pedido.getEstado() == EstadoPedido.ENTREGADO
                || pedido.getEstado() == EstadoPedido.CANCELADO) {
            throw new ReglaNegocioException(
                    "PEDIDO_CERRADO",
                    "Este pedido ya está cerrado.");
        }

        if (nuevoEstado != siguienteEstado(pedido.getEstado())) {
            throw new ReglaNegocioException(
                    "TRANSICION_INVALIDA",
                    "El pedido solo puede avanzar al siguiente estado.");
        }

        pedido.setEstado(nuevoEstado);

        return PedidoResponse.desdeEntidad(pedidoRepository.save(pedido));
    }

    @Transactional
    public PedidoResponse cancelar(
            Long pedidoId,
            Long usuarioId,
            boolean esAdministrador,
            String motivo) {

        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Pedido no encontrado con id: " + pedidoId));

        if (!esAdministrador && !pedido.getUsuarioId().equals(usuarioId)) {
            throw new ReglaNegocioException(
                    "OPERACION_NO_PERMITIDA",
                    "No tienes permiso para cancelar este pedido.");
        }

        return cancelarInterno(pedidoId, motivo);
    }

    private PedidoResponse cancelarInterno(Long pedidoId, String motivo) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Pedido no encontrado con id: " + pedidoId));

        if (!ESTADOS_CANCELABLES.contains(pedido.getEstado())) {
            throw new ReglaNegocioException(
                    "PEDIDO_NO_CANCELABLE",
                    "Este pedido no puede cancelarse.");
        }

        for (PedidoDetalle detalle : pedido.getDetalles()) {
            Producto producto = detalle.getProducto();
            long stockRestituido = (long) producto.getStock() + detalle.getCantidad();
            if (stockRestituido > Integer.MAX_VALUE) {
                throw new ReglaNegocioException("STOCK_INVALIDO", "La reposición supera el límite de stock.");
            }
            producto.setStock((int) stockRestituido);
            productoRepository.save(producto);
        }

        pedido.setEstado(EstadoPedido.CANCELADO);

        if (motivo != null && !motivo.isBlank()) {
            String limpio = motivo.trim();
            pedido.setMotivoCancelacion(
                    limpio.length() > 200 ? limpio.substring(0, 200) : limpio);
        }

        return PedidoResponse.desdeEntidad(pedidoRepository.save(pedido));
    }

    private EstadoPedido siguienteEstado(EstadoPedido actual) {
        return switch (actual) {
            case PENDIENTE -> EstadoPedido.PREPARANDO;
            case PREPARANDO -> EstadoPedido.ENVIADO;
            case ENVIADO -> EstadoPedido.ENTREGADO;
            default -> null;
        };
    }
}