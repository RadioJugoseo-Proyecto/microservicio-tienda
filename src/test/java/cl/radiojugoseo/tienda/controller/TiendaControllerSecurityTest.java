package cl.radiojugoseo.tienda.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import cl.radiojugoseo.tienda.config.SecurityConfig;
import cl.radiojugoseo.tienda.dto.CarritoResponse;
import cl.radiojugoseo.tienda.dto.PedidoResponse;
import cl.radiojugoseo.tienda.dto.ProductoResponse;
import cl.radiojugoseo.tienda.service.CarritoService;
import cl.radiojugoseo.tienda.service.PedidoService;
import cl.radiojugoseo.tienda.service.ProductoService;

@WebMvcTest({
    ProductoController.class,
    CarritoController.class,
    PedidoController.class
})
@EnableWebSecurity
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
    "JWT_SECRET=MTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTI="
})
class TiendaControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductoService productoService;

    @MockitoBean
    private CarritoService carritoService;

    @MockitoBean
    private PedidoService pedidoService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private JwtRequestPostProcessor jwtCliente() {
        return jwt()
                .jwt(j -> j
                        .subject("2")
                        .claim("id", 2L)
                        .claim("usuarioId", 2L)
                        .claim("rol", "Cliente"))
                .authorities(new SimpleGrantedAuthority("ROLE_Cliente"));
    }

    private JwtRequestPostProcessor jwtAdmin() {
        return jwt()
                .jwt(j -> j
                        .subject("1")
                        .claim("id", 1L)
                        .claim("usuarioId", 1L)
                        .claim("rol", "Administrador"))
                .authorities(new SimpleGrantedAuthority("ROLE_Administrador"));
    }

    // --- PRODUCTOS ---

    @Test
    void listarProductos_esPublicoYRetorna200() throws Exception {
        when(productoService.listarActivos()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/productos"))
                .andExpect(status().isOk());
    }

    @Test
    void crearProducto_sinTokenRetorna401() throws Exception {
        mockMvc.perform(post("/api/v1/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"codigo":"POL001","categoria":"Poleras","nombre":"Polera","descripcion":"Negra","precio":19990,"stock":10,"imagenUrl":"img/polera.png"}
                        """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void crearProducto_conRolClienteRetorna403() throws Exception {
        mockMvc.perform(post("/api/v1/productos")
                        .with(jwtCliente())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"codigo":"POL001","categoria":"Poleras","nombre":"Polera","descripcion":"Negra","precio":19990,"stock":10,"imagenUrl":"img/polera.png"}
                        """))
                .andExpect(status().isForbidden());
    }

    @Test
    void crearProducto_conRolAdministradorRetorna201() throws Exception {
        when(productoService.crear(any())).thenReturn(new ProductoResponse());

        mockMvc.perform(post("/api/v1/productos")
                        .with(jwtAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"codigo":"POL001","categoria":"Poleras","nombre":"Polera","descripcion":"Negra","precio":19990,"stock":10,"imagenUrl":"img/polera.png"}
                        """))
                .andExpect(status().isCreated());
    }

    @Test
    void actualizarYEliminarProducto_soloAdministradorPuedeEjecutarlo() throws Exception {
        String payload = """
            {"codigo":"POL001","categoria":"Poleras","nombre":"Polera Editada","descripcion":"Negra","precio":21990,"stock":8,"imagenUrl":"img/polera.png"}
        """;

        mockMvc.perform(put("/api/v1/productos/1")
                        .with(jwtCliente())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());

        when(productoService.actualizar(eq(1L), any())).thenReturn(new ProductoResponse());
        mockMvc.perform(put("/api/v1/productos/1")
                        .with(jwtAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/productos/1")
                        .with(jwtCliente()))
                .andExpect(status().isForbidden());

        doNothing().when(productoService).eliminar(1L);
        mockMvc.perform(delete("/api/v1/productos/1")
                        .with(jwtAdmin()))
                .andExpect(status().isNoContent());
    }

    // --- CARRITO ---

    @Test
    void gestionarCarrito_sinTokenRetorna401YConClienteRetornaExito() throws Exception {
        mockMvc.perform(get("/api/v1/carrito"))
                .andExpect(status().isUnauthorized());

        when(carritoService.obtenerPorUsuario(anyLong())).thenReturn(new CarritoResponse());
        mockMvc.perform(get("/api/v1/carrito")
                        .with(jwtCliente()))
                .andExpect(status().isOk());

        when(carritoService.agregarItem(anyLong(), any())).thenReturn(new CarritoResponse());
        mockMvc.perform(post("/api/v1/carrito/items")
                        .with(jwtCliente())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"productoId":1,"cantidad":2}
                        """))
                .andExpect(status().isOk());

        doNothing().when(carritoService).vaciar(anyLong());
        mockMvc.perform(delete("/api/v1/carrito")
                        .with(jwtCliente()))
                .andExpect(status().isNoContent());
    }

    // --- PEDIDOS ---

    @Test
    void confirmarPedido_sinResumenRetorna400() throws Exception {
        mockMvc.perform(post("/api/v1/pedidos").with(jwtCliente()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void confirmarListarYCancelarPedido_conRolClienteRetornaExito() throws Exception {
        when(pedidoService.confirmarDesdeCarrito(anyLong(), any())).thenReturn(new PedidoResponse());
        mockMvc.perform(post("/api/v1/pedidos")
                        .with(jwtCliente())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"articulos":[{"productoId":1,"cantidad":2,"precioUnitario":1000}]}
                        """))
                .andExpect(status().isCreated());

        when(pedidoService.listarPropios(anyLong())).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/pedidos/mios")
                        .with(jwtCliente()))
                .andExpect(status().isOk());

        when(pedidoService.cancelar(eq(1L), anyLong(), anyBoolean(), nullable(String.class)))
                .thenReturn(new PedidoResponse());
        mockMvc.perform(patch("/api/v1/pedidos/1/cancelar")
                        .with(jwtCliente())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"motivo":"Cambio de talla"}
                        """))
                .andExpect(status().isOk());
    }

    @Test
    void administrarPedidos_clienteRecibe403YAdministradorRecibe200() throws Exception {
        mockMvc.perform(get("/api/v1/pedidos")
                        .with(jwtCliente()))
                .andExpect(status().isForbidden());

        when(pedidoService.listarTodos()).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/pedidos")
                        .with(jwtAdmin()))
                .andExpect(status().isOk());

        String cambioEstado = """
            {"estado":"PREPARANDO"}
        """;

        mockMvc.perform(patch("/api/v1/pedidos/1/estado")
                        .with(jwtCliente())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cambioEstado))
                .andExpect(status().isForbidden());

        when(pedidoService.cambiarEstado(eq(1L), any(), nullable(String.class)))
                .thenReturn(new PedidoResponse());
        mockMvc.perform(patch("/api/v1/pedidos/1/estado")
                        .with(jwtAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cambioEstado))
                .andExpect(status().isOk());
    }
}