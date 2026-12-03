# Instalación local — Microservicio Tienda

## Requisitos

Java 17, Maven Wrapper incluido, MySQL 8.4, Spring Boot 4.0.0. Puerto HTTP 8083; API Gateway 8080; frontend 5173. El servicio de Usuarios emite los JWT que valida Tienda.

## Base de datos

Para una instalación nueva, ejecutar `database/schema.sql` completo desde MySQL Workbench con una cuenta administradora. Crea las cinco tablas y los seis productos originales con sus códigos y categorías. Incluye las columnas de control de concurrencia. No ejecuta DROP ni elimina registros. Los scripts de estructura, semilla y migraciones v2/v3 corresponden al proceso histórico: **no ejecutarlos después del schema.sql consolidado**. Una base existente que ya recibió las migraciones no necesita reinstalación. Para una base antigua sin migrar, respaldar y planificar la migración según su estado; v2 fue diseñada para un catálogo vacío.

Crear o utilizar una cuenta local MySQL `jugoseo_app`@`127.0.0.1` con una contraseña propia. Si ya existe, no modificarla sin coordinar con los demás servicios. Otorgar permisos mínimos desde la cuenta administradora:

```sql
GRANT SELECT, INSERT, UPDATE, DELETE ON radiojugoseo_tienda.* TO 'jugoseo_app'@'127.0.0.1';
```

## Credenciales y arranque

Configurar `DB_PASSWORD` con la contraseña MySQL local y `JWT_SECRET` con la misma clave Base64 de Usuarios (al menos 32 bytes decodificados). Nunca subir secretos reales al repositorio ni incluirlos en archivos de entrega. Cada equipo de desarrollo puede administrar sus credenciales locales de forma independiente, siempre que sus propios servicios compartan la clave JWT.

En PowerShell, introducir las credenciales sin mostrarlas:

```powershell
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Contrasena MySQL' -AsSecureString)).Password
$env:JWT_SECRET = [System.Net.NetworkCredential]::new('', (Read-Host 'Clave JWT compartida' -AsSecureString)).Password
.\mvnw.cmd spring-boot:run
```

Si ya se configuró un almacén local cifrado de Windows, puede cargarse antes del arranque en vez de introducirlas manualmente. El archivo `application.properties` mantiene referencias a variables de entorno y `ddl-auto=validate`.

## API y pruebas

- Swagger UI: http://localhost:8083/swagger-ui/index.html
- OpenAPI JSON: http://localhost:8083/v3/api-docs
- Catálogo público: `GET /api/v1/productos` y `GET /api/v1/productos/{id}`.
- Gestión de catálogo y estados de pedidos: Administrador.
- Carrito e historial propio: usuario autenticado. El JWT se envía como Bearer token.
- Confirmación: `POST /api/v1/pedidos` con `articulos`, arreglo de objetos con `productoId`, `cantidad`, `precioUnitario`. El servidor comprueba el resumen antes de registrar el pedido.
- Las solicitudes del frontend pasan por el Gateway, que centraliza CORS.

```powershell
.\mvnw.cmd clean verify
```

La suite normal utiliza H2 en memoria. JaCoCo genera `target/site/jacoco/index.html` y `jacoco.xml`. No configurar `create-drop` sobre la base de uso de la aplicación. Las pruebas con MySQL deben utilizar una base aislada y descartable.

## Evidencia histórica de validación (antes del refuerzo final)

45 pruebas aprobadas en la suite de Tienda. Swagger expone 15 operaciones. Cobertura JaCoCo: instrucciones 83,99 %, ramas 61,70 %, líneas 86,07 %, métodos 80,87 %, clases 100 %. Estas cifras corresponden a la ejecución indicada, no a un umbral de aprobación ni a una garantía de cobertura total.

La clase `TiendaIntegracionTest` prueba la API HTTP con JWT firmados y H2 aislada. `JwtTiendaTest` y `ConflictosHttpTest` comprueban claves inválidas, identificación y respuestas de conflicto. Consultar el reporte JaCoCo de la ejecución final para los resultados vigentes. La validación de tokens exige `tipo=acceso`; no consulta el estado de la cuenta en el microservicio de Usuarios.
