# Radio Jugoseo — Tienda

Microservicio Spring Boot 4.0.0, Java 17, JPA, MySQL y Spring Security. Puerto 8083, base `radiojugoseo_tienda`. Gestiona el catálogo, carrito, confirmación de pedidos, historial, estados y cancelaciones. No procesa pagos bancarios.

## Instalación y ejecución

Consultar [docs/INSTALACION.md](docs/INSTALACION.md) para la instalación completa, permisos y configuración de `DB_PASSWORD` y `JWT_SECRET`. En una base nueva ejecutar únicamente `database/schema.sql`, que incluye cinco tablas, seis productos originales y las columnas de concurrencia. No ejecutar después los scripts históricos de estructura, semilla o migraciones. Una base ya migrada no requiere reinstalación.

Con las variables de entorno configuradas (misma clave JWT de Usuarios):

```powershell
.\mvnw.cmd spring-boot:run
```

Swagger UI: http://localhost:8083/swagger-ui/index.html. OpenAPI: http://localhost:8083/v3/api-docs.

## API REST y seguridad

- `/api/v1/productos`: catálogo público (GET), creación/edición y desactivación por Administrador.
- `/api/v1/carrito`: carrito propio, gestión de cantidades, eliminación y vaciado por usuario autenticado.
- `POST /api/v1/pedidos`: confirma el resumen `articulos` (`productoId`, `cantidad`, `precioUnitario`) frente al stock y precios actuales.
- `GET /api/v1/pedidos/mios`: historial propio; `GET /api/v1/pedidos`: administración.
- `PATCH /api/v1/pedidos/{id}/estado`: gestión de estado por Administrador.
- `PATCH /api/v1/pedidos/{id}/cancelar`: cancelación autorizada según estado y propietario.

Persistencia transaccional, control optimista de concurrencia y restitución de stock al cancelar. Validación JWT de firma, vigencia, emisor y tipo acceso. Los otros servicios no consultan inmediatamente la revocación de cuentas. CORS se centraliza en el Gateway.

## Testing

```powershell
.\mvnw.cmd clean verify
```

JUnit, Mockito, H2, Spring Security Test y JaCoCo. Reportes en `target/site/jacoco` y `target/surefire-reports`. Las pruebas con MySQL deben ejecutarse en una base aislada, nunca con `create-drop` sobre la base de uso normal.

Última ejecución validada: 58 pruebas aprobadas en 10 clases; instrucciones 93,39 %, ramas 74,47 %, líneas 95,08 %, métodos 91,30 %. Se comprobó el SQL de instalación en una base MySQL independiente (5 tablas, 6 productos, stock inicial 195 y 4 columnas de concurrencia). La regresión final verificó compras, cancelaciones y restitución de stock.
