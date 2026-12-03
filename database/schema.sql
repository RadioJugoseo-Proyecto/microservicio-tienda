-- RadioJugoseo - Tienda: instalacion nueva (MySQL 8.4).
-- Incluye estructura original y migraciones v2/v3.
-- No usar como migracion de una base antigua. No elimina tablas ni datos.
CREATE DATABASE IF NOT EXISTS radiojugoseo_tienda
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE radiojugoseo_tienda;

CREATE TABLE IF NOT EXISTS productos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo VARCHAR(30) NOT NULL,
    nombre VARCHAR(150) NOT NULL,
    descripcion TEXT NULL,
    categoria VARCHAR(30) NOT NULL,
    precio INT NOT NULL CHECK (precio >= 0),
    stock INT NOT NULL DEFAULT 0 CHECK (stock >= 0),
    imagen_url VARCHAR(255) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_productos_codigo UNIQUE (codigo),
    CONSTRAINT chk_productos_categoria CHECK (categoria IN ('Poleras','Tazas','Eventos'))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS carritos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NOT NULL UNIQUE,
    fecha_actualizacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    marca_cambio BIGINT NOT NULL DEFAULT 0
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS carrito_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    carrito_id BIGINT NOT NULL,
    producto_id BIGINT NOT NULL,
    cantidad INT NOT NULL CHECK (cantidad > 0),
    UNIQUE KEY uk_carrito_producto (carrito_id, producto_id),
    CONSTRAINT fk_carrito_items_carrito FOREIGN KEY (carrito_id) REFERENCES carritos(id) ON DELETE CASCADE,
    CONSTRAINT fk_carrito_items_producto FOREIGN KEY (producto_id) REFERENCES productos(id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS pedidos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado ENUM('PENDIENTE','PREPARANDO','ENVIADO','ENTREGADO','CANCELADO') NOT NULL DEFAULT 'PENDIENTE',
    total INT NOT NULL CHECK (total >= 0),
    motivo_cancelacion VARCHAR(200) NULL,
    version BIGINT NOT NULL DEFAULT 0
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS pedido_detalles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pedido_id BIGINT NOT NULL,
    producto_id BIGINT NOT NULL,
    cantidad INT NOT NULL CHECK (cantidad > 0),
    precio_unitario INT NOT NULL CHECK (precio_unitario >= 0),
    UNIQUE KEY uk_pedido_producto (pedido_id, producto_id),
    CONSTRAINT fk_pedido_detalles_pedido FOREIGN KEY (pedido_id) REFERENCES pedidos(id) ON DELETE CASCADE,
    CONSTRAINT fk_pedido_detalles_producto FOREIGN KEY (producto_id) REFERENCES productos(id)
) ENGINE=InnoDB;

-- Catalogo original. No sobrescribe precio, stock ni estado de productos existentes.
START TRANSACTION;
INSERT INTO productos (codigo, nombre, descripcion, categoria, precio, stock, imagen_url, activo) VALUES
('POL001','Polera Jugoseo Classic','Polera clásica de algodón con logo de Radio Jugoseo','Poleras',19990,12,'img/polera1.jpg',TRUE),
('TAZ001','Vasos Jugoseo Neon','Set de vasos con diseño neón de la radio','Tazas',6990,20,'img/vasos.png',TRUE),
('POL002','Poleras Jugoseo Colores','Polera de colores vibrantes disponibles en varios tonos','Poleras',10000,8,'img/polera2.png',TRUE),
('TAZ002','Taza Jugoseo Classic','Taza de cerámica con logo clásico de la estación','Tazas',6990,50,'img/Taza 1.png',TRUE),
('TAZ003','Taza Jugoseo Summer','Taza especial edición verano con diseño tropical','Tazas',8000,5,'img/Taza 2.png',TRUE),
('EVT001','Entrada Jugoseo Fest','Entrada para el festival anual de Radio Jugoseo','Eventos',12000,100,'img/entradas.png',TRUE)
ON DUPLICATE KEY UPDATE id = productos.id;
COMMIT;
