package cl.radiojugoseo.tienda.controller;

import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import javax.sql.DataSource;
import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import cl.radiojugoseo.tienda.repository.CarritoRepository;
import cl.radiojugoseo.tienda.repository.PedidoRepository;
import cl.radiojugoseo.tienda.repository.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:tienda_http_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop", "spring.sql.init.mode=never",
    "JWT_SECRET=" + TiendaIntegracionTest.CLAVE
})
class TiendaIntegracionTest {
    static final String CLAVE = "cmFkaW9qdWdvc2VvLWp3dC1zb2xvLXRlc3RpbmctMDAwMQ==";
    private static final String P = "/api/v1/productos", C = "/api/v1/carrito", O = "/api/v1/pedidos";
    private static final String PRODUCTO = """
        {"codigo":"TEST101","categoria":"Poleras","nombre":"Polera prueba","descripcion":"Prueba HTTP",
         "precio":1000,"stock":5,"imagenUrl":"img/test.png"}
        """;
    @Autowired WebApplicationContext contexto;
    @Autowired DataSource dataSource;
    @Autowired ProductoRepository productos;
    @Autowired CarritoRepository carritos;
    @Autowired PedidoRepository pedidos;
    private MockMvc mvc;

    @BeforeEach void preparar() throws Exception {
        try (var c = dataSource.getConnection()) {
            assertTrue(c.getMetaData().getURL().startsWith("jdbc:h2:mem:tienda_http_test"));
        }
        pedidos.deleteAll();
        carritos.deleteAll();
        productos.deleteAll();
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }
    private byte[] clave() { return Base64.getDecoder().decode(CLAVE); }
    private String token(long id, String rol, String tipo, String emisor, Instant vence, byte[] clave) throws Exception {
        var claims = new JWTClaimsSet.Builder().issuer(emisor).subject(Long.toString(id))
            .issueTime(Date.from(vence.minusSeconds(3600))).expirationTime(Date.from(vence))
            .claim("rol", rol).claim("versionCuenta", 0L);
        if (tipo != null) claims.claim("tipo", tipo);
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims.build());
        jwt.sign(new MACSigner(clave));
        return "Bearer " + jwt.serialize();
    }
    private String auth(long id, String rol) throws Exception {
        return token(id,rol,"acceso","radiojugoseo-usuarios",Instant.now().plusSeconds(1800),clave());
    }
    private String admin() throws Exception { return auth(5,"Administrador"); }
    private String cliente() throws Exception { return auth(10,"Cliente"); }
    private String otro() throws Exception { return auth(11,"Cliente"); }
    private String id(MvcResult r) throws Exception { return JsonPath.read(r.getResponse().getContentAsString(),"$.id").toString(); }
    private String crear() throws Exception {
        return id(mvc.perform(post(P).header("Authorization",admin()).contentType(APPLICATION_JSON).content(PRODUCTO))
            .andExpect(status().isCreated()).andReturn());
    }
    private String item(String id,int cantidad) { return "{\"productoId\":"+id+",\"cantidad\":"+cantidad+"}"; }
    private String resumen(String id,int cantidad,int precio) { return "{\"articulos\":[{\"productoId\":"+id+",\"cantidad\":"+cantidad+",\"precioUnitario\":"+precio+"}]}"; }
    private void agregar(String id,int cantidad,String auth) throws Exception {
        mvc.perform(post(C+"/items").header("Authorization",auth).contentType(APPLICATION_JSON).content(item(id,cantidad)))
            .andExpect(status().isOk());
    }
    private String comprar(String id) throws Exception {
        agregar(id,2,cliente());
        return id(mvc.perform(post(O).header("Authorization",cliente()).contentType(APPLICATION_JSON).content(resumen(id,2,1000)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.total").value(2000))
            .andExpect(jsonPath("$.estado").value("PENDIENTE")).andReturn());
    }
    @Test void catalogoCrudYErrores() throws Exception {
        String id = crear();
        mvc.perform(get(P)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(post(P).header("Authorization",admin()).contentType(APPLICATION_JSON).content(PRODUCTO))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("CODIGO_DUPLICADO"));
        mvc.perform(put(P+"/"+id).header("Authorization",admin()).contentType(APPLICATION_JSON).content(PRODUCTO.replace("Polera prueba","Polera editada")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value("Polera editada"));
        mvc.perform(delete(P+"/"+id).header("Authorization",admin())).andExpect(status().isNoContent());
        mvc.perform(get(P)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(P+"/999999999")).andExpect(status().isNotFound()).andExpect(jsonPath("$.codigo").value("NO_ENCONTRADO"));
    }
    @Test void validaDatosYPermisos() throws Exception {
        mvc.perform(post(P).contentType(APPLICATION_JSON).content(PRODUCTO)).andExpect(status().isUnauthorized());
        mvc.perform(post(P).header("Authorization",cliente()).contentType(APPLICATION_JSON).content(PRODUCTO)).andExpect(status().isForbidden());
        mvc.perform(post(P).header("Authorization",auth(6,"Locutor")).contentType(APPLICATION_JSON).content(PRODUCTO)).andExpect(status().isForbidden());
        mvc.perform(post(P).header("Authorization",admin()).contentType(APPLICATION_JSON).content(PRODUCTO.replace("1000","-1")))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("DATOS_INVALIDOS")).andExpect(jsonPath("$.errores.precio").exists());
        mvc.perform(get(O).header("Authorization",cliente())).andExpect(status().isForbidden());
        mvc.perform(get(C)).andExpect(status().isUnauthorized());
    }
    @Test void jwtRechazaFirmaEmisorExpiracionYTipo() throws Exception {
        Instant vence=Instant.now().plusSeconds(1800);
        byte[] incorrecta=clave().clone(); incorrecta[0]^=1;
        for (String t : new String[]{
            token(10,"Cliente","acceso","radiojugoseo-usuarios",vence,incorrecta),
            token(10,"Cliente","acceso","otro-emisor",vence,clave()),
            token(10,"Cliente","acceso","radiojugoseo-usuarios",Instant.now().minusSeconds(600),clave()),
            token(10,"Cliente","renovacion","radiojugoseo-usuarios",vence,clave()),
            token(10,"Cliente",null,"radiojugoseo-usuarios",vence,clave()),
            token(10,"Cliente","otro","radiojugoseo-usuarios",vence,clave())}) {
            mvc.perform(get(C).header("Authorization",t)).andExpect(status().isUnauthorized());
        }
        mvc.perform(get(C).header("Authorization",cliente())).andExpect(status().isOk());
    }
    @Test void carritoAisladoYOperaciones() throws Exception {
        String id=crear(); agregar(id,1,cliente());
        mvc.perform(get(C).header("Authorization",otro())).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
        mvc.perform(put(C+"/items/"+id).header("Authorization",cliente()).contentType(APPLICATION_JSON).content("{\"cantidad\":3}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(3000));
        mvc.perform(delete(C+"/items/"+id).header("Authorization",cliente())).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
        agregar(id,1,cliente());
        mvc.perform(delete(C).header("Authorization",cliente())).andExpect(status().isNoContent());
        mvc.perform(get(C).header("Authorization",cliente())).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
    }
    @Test void compraHistorialYCancelacionConRestitucion() throws Exception {
        String id=crear(), pedido=comprar(id);
        mvc.perform(get(P+"/"+id)).andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(3));
        mvc.perform(get(C).header("Authorization",cliente())).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
        mvc.perform(get(O+"/mios").header("Authorization",cliente())).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(O+"/mios").header("Authorization",otro())).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(patch(O+"/"+pedido+"/cancelar").header("Authorization",otro())).andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("OPERACION_NO_PERMITIDA"));
        mvc.perform(patch(O+"/"+pedido+"/cancelar").header("Authorization",cliente()).contentType(APPLICATION_JSON).content("{\"motivo\":\"Prueba\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("CANCELADO"));
        mvc.perform(get(P+"/"+id)).andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(5));
        mvc.perform(patch(O+"/"+pedido+"/cancelar").header("Authorization",cliente())).andExpect(status().isConflict());
        mvc.perform(get(P+"/"+id)).andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(5));
    }
    @Test void resumenObsoletoNoDescuentaStock() throws Exception {
        String id=crear(); agregar(id,2,cliente());
        mvc.perform(post(O).header("Authorization",cliente()).contentType(APPLICATION_JSON).content(resumen(id,2,900)))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("RESUMEN_CAMBIADO"));
        mvc.perform(get(P+"/"+id)).andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(5));
        mvc.perform(get(C).header("Authorization",cliente())).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].cantidad").value(2));
        mvc.perform(get(O+"/mios").header("Authorization",cliente())).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }
    @Test void adminControlaEstadosYNoPuedeSaltarEtapas() throws Exception {
        String pedido=comprar(crear());
        mvc.perform(get(O).header("Authorization",admin())).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(patch(O+"/"+pedido+"/estado").header("Authorization",cliente()).contentType(APPLICATION_JSON).content("{\"estado\":\"PREPARANDO\"}"))
            .andExpect(status().isForbidden());
        mvc.perform(patch(O+"/"+pedido+"/estado").header("Authorization",admin()).contentType(APPLICATION_JSON).content("{\"estado\":\"ENTREGADO\"}"))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.codigo").value("TRANSICION_INVALIDA"));
        for(String estado:new String[]{"PREPARANDO","ENVIADO","ENTREGADO"}) {
            mvc.perform(patch(O+"/"+pedido+"/estado").header("Authorization",admin()).contentType(APPLICATION_JSON).content("{\"estado\":\""+estado+"\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value(estado));
        }
        mvc.perform(patch(O+"/"+pedido+"/cancelar").header("Authorization",admin())).andExpect(status().isConflict());
    }
    @Test void swaggerDocumentaCatalogoYConfirmacion() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
            .andExpect(jsonPath("$.paths['/api/v1/productos'].get").exists())
            .andExpect(jsonPath("$.paths['/api/v1/pedidos'].post").exists())
            .andExpect(jsonPath("$.components.securitySchemes.bearerAuth").exists());
    }
}
