-- Ejecutar una sola vez después de la migración, con productos vacía.
USE radiojugoseo_tienda;
START TRANSACTION;
INSERT INTO productos (id, codigo, nombre, descripcion, categoria, precio, stock, imagen_url, activo) VALUES
(1,'POL001','Polera Jugoseo Classic','Polera clásica de algodón con logo de Radio Jugoseo','Poleras',19990,12,'img/polera1.jpg',TRUE),
(2,'TAZ001','Vasos Jugoseo Neon','Set de vasos con diseño neón de la radio','Tazas',6990,20,'img/vasos.png',TRUE),
(3,'POL002','Poleras Jugoseo Colores','Polera de colores vibrantes disponibles en varios tonos','Poleras',10000,8,'img/polera2.png',TRUE),
(4,'TAZ002','Taza Jugoseo Classic','Taza de cerámica con logo clásico de la estación','Tazas',6990,50,'img/Taza 1.png',TRUE),
(5,'TAZ003','Taza Jugoseo Summer','Taza especial edición verano con diseño tropical','Tazas',8000,5,'img/Taza 2.png',TRUE),
(6,'EVT001','Entrada Jugoseo Fest','Entrada para el festival anual de Radio Jugoseo','Eventos',12000,100,'img/entradas.png',TRUE);
COMMIT;
SELECT id,codigo,nombre,categoria,precio,stock FROM productos ORDER BY id;
