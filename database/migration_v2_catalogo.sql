-- Ejecutar una sola vez, con Tienda detenida y productos vacía.
USE radiojugoseo_tienda;
ALTER TABLE productos
    ADD COLUMN codigo VARCHAR(30) NOT NULL,
    ADD COLUMN categoria VARCHAR(30) NOT NULL,
    ADD CONSTRAINT uk_productos_codigo UNIQUE (codigo),
    ADD CONSTRAINT chk_productos_categoria CHECK (categoria IN ('Poleras','Tazas','Eventos'));
