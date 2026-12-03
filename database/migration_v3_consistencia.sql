-- Ejecutar una sola vez, después de verificar las pruebas y con Tienda detenida.
USE radiojugoseo_tienda;
ALTER TABLE productos ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE pedidos ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE carritos ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN marca_cambio BIGINT NOT NULL DEFAULT 0;
