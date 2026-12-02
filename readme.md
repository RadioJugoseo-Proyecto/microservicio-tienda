# Microservicio Tienda - RadioJugoseo

Microservicio backend desarrollado en **Java con Spring Boot** encargado de la gestión del catálogo de productos, carrito de compras y procesamiento de pedidos.

---

## Tecnologías Utilizadas

* **Java 17+** & **Spring Boot 3.x**
* **Spring Web** (API REST)
* **Spring Data JPA** (Persistencia de datos)
* **Spring Security + JWT** (Autenticación y control de acceso basado en roles)
* **Bean Validation** (Validación de DTOs de entrada)
* **MySQL** (Base de datos relacional)
* **Maven** (Gestión de dependencias y construcción)
* **JUnit 5 & Mockito** (Pruebas unitarias y de seguridad)

---

## Arquitectura del Proyecto

El proyecto sigue una arquitectura en capas dentro del paquete base `cl.radiojugoseo.tienda`:

```text
tienda/
├── database/
│   └── schema.sql                  # Script de creación de tablas
└── src/
    ├── main/
    │   ├── java/cl/radiojugoseo/tienda/
    │   │   ├── config/             # Configuración de Spring Security y JWT
    │   │   ├── controller/         # Controladores REST (Producto, Carrito, Pedido)
    │   │   ├── dto/                # Objetos de transferencia de datos (Request/Response)
    │   │   ├── entity/             # Entidades JPA y enumeraciones (EstadoPedido)
    │   │   ├── exception/          # Manejo global de excepciones y errores de negocio
    │   │   ├── repository/         # Repositorios Spring Data JPA
    │   │   └── service/            # Lógica de negocio
    │   └── resources/
    │       └── application.properties
    └── test/                       # Pruebas unitarias, validaciones y seguridad