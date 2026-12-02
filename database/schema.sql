CREATE DATABASE IF NOT EXISTS radiojugoseo_tienda
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE radiojugoseo_tienda;

-- =========================================================
-- 1. Catálogo de productos
-- =========================================================
CREATE TABLE IF NOT EXISTS productos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    descripcion TEXT NULL,
    precio INT NOT NULL CHECK (precio >= 0),
    stock INT NOT NULL DEFAULT 0 CHECK (stock >= 0),
    imagen_url VARCHAR(255) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

-- =========================================================
-- 2. Carrito de compras (uno por usuario)
-- =========================================================
CREATE TABLE IF NOT EXISTS carritos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NOT NULL UNIQUE,
    fecha_actualizacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS carrito_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    carrito_id BIGINT NOT NULL,
    producto_id BIGINT NOT NULL,
    cantidad INT NOT NULL CHECK (cantidad > 0),
    UNIQUE KEY uk_carrito_producto (carrito_id, producto_id),
    CONSTRAINT fk_carrito_items_carrito
        FOREIGN KEY (carrito_id) REFERENCES carritos(id) ON DELETE CASCADE,
    CONSTRAINT fk_carrito_items_producto
        FOREIGN KEY (producto_id) REFERENCES productos(id)
) ENGINE=InnoDB;

-- =========================================================
-- 3. Pedidos y detalle histórico de compra
-- =========================================================
CREATE TABLE IF NOT EXISTS pedidos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id BIGINT NOT NULL,
    fecha_creacion DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado ENUM('PENDIENTE', 'PREPARANDO', 'ENVIADO', 'ENTREGADO', 'CANCELADO')
        NOT NULL DEFAULT 'PENDIENTE',
    total INT NOT NULL CHECK (total >= 0),
    motivo_cancelacion VARCHAR(200) NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS pedido_detalles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    pedido_id BIGINT NOT NULL,
    producto_id BIGINT NOT NULL,
    cantidad INT NOT NULL CHECK (cantidad > 0),
    precio_unitario INT NOT NULL CHECK (precio_unitario >= 0),
    UNIQUE KEY uk_pedido_producto (pedido_id, producto_id),
    CONSTRAINT fk_pedido_detalles_pedido
        FOREIGN KEY (pedido_id) REFERENCES pedidos(id) ON DELETE CASCADE,
    CONSTRAINT fk_pedido_detalles_producto
        FOREIGN KEY (producto_id) REFERENCES productos(id)
) ENGINE=InnoDB;

-- =========================================================
-- 4. Datos semilla iniciales (catálogo base)
-- =========================================================
INSERT INTO productos (nombre, descripcion, precio, stock, imagen_url, activo) VALUES
('Polera Jugoseo Classic', 'Polera clásica de algodón con logo de Radio Jugoseo', 19990, 12, 'img/polera1.jpg', TRUE),
('Vasos Jugoseo Neon', 'Set de vasos con diseño neón de la radio', 6990, 20, 'img/vasos.png', TRUE),
('Poleras Jugoseo Colores', 'Polera de colores vibrantes disponibles en varios tonos', 10000, 8, 'img/polera2.png', TRUE),
('Taza Jugoseo Classic', 'Taza de cerámica con logo clásico de la estación', 6990, 50, 'img/Taza 1.png', TRUE),
('Taza Jugoseo Summer', 'Taza especial edición verano con diseño tropical', 8000, 5, 'img/Taza 2.png', TRUE),
('Entrada Jugoseo Fest', 'Entrada para el festival anual de Radio Jugoseo', 12000, 100, 'img/entradas.png', TRUE);