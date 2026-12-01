-- Inicialización idempotente: conserva registros existentes y evita duplicados.

INSERT INTO categoria (nombre) SELECT 'Star Wars' WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre = 'Star Wars');

INSERT INTO categoria (nombre) SELECT 'Technic' WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre = 'Technic');

INSERT INTO categoria (nombre) SELECT 'Harry Potter' WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre = 'Harry Potter');

INSERT INTO categoria (nombre) SELECT 'City' WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre = 'City');

INSERT INTO categoria (nombre) SELECT 'Icons' WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre = 'Icons');

INSERT INTO categoria (nombre) SELECT 'Marvel' WHERE NOT EXISTS (SELECT 1 FROM categoria WHERE nombre = 'Marvel');

INSERT INTO producto (nombre, descripcion, precio, stock, imagen_url, categoria_id) SELECT 'Lego Star Wars - Millennium Falcon', 'Set coleccionable de la icónica nave con mini figuras de Chewbacca, Han Solo y más.', 169990, 12, 'https://i5.walmartimages.com/asr/625df3e7-f408-4b69-a52a-4392886a5291.ca5a8df751327ab30c7bb0996141f533.jpeg', (SELECT id FROM categoria WHERE nombre = 'Star Wars') WHERE NOT EXISTS (SELECT 1 FROM producto WHERE nombre = 'Lego Star Wars - Millennium Falcon');

INSERT INTO producto (nombre, descripcion, precio, stock, imagen_url, categoria_id) SELECT 'Lego Technic - Ferrari Daytona SP3', 'Modelo a escala 1:8 con caja de cambios secuencial de 8 velocidades y motor V12.', 349990, 5, 'https://www.tiendalego.cl/cdn/shop/products/42143_box_1000x1000.jpg?v=1773694256', (SELECT id FROM categoria WHERE nombre = 'Technic') WHERE NOT EXISTS (SELECT 1 FROM producto WHERE nombre = 'Lego Technic - Ferrari Daytona SP3');

INSERT INTO producto (nombre, descripcion, precio, stock, imagen_url, categoria_id) SELECT 'Lego Harry Potter - Castillo de Hogwarts', 'Microescala del legendario castillo con aulas, torres y el Gran Comedor.', 399990, 8, 'https://www.tiendalego.cl/cdn/shop/products/71043_box_1000x1000.jpg?v=1745256791', (SELECT id FROM categoria WHERE nombre = 'Harry Potter') WHERE NOT EXISTS (SELECT 1 FROM producto WHERE nombre = 'Lego Harry Potter - Castillo de Hogwarts');

INSERT INTO producto (nombre, descripcion, precio, stock, imagen_url, categoria_id) SELECT 'Lego City - Estación de Bomberos', 'Cuartel de bomberos de 3 niveles con camión, helicóptero y 5 minifiguras.', 49990, 20, 'https://m.media-amazon.com/images/I/81HYayz4mrL.jpg', (SELECT id FROM categoria WHERE nombre = 'City') WHERE NOT EXISTS (SELECT 1 FROM producto WHERE nombre = 'Lego City - Estación de Bomberos');

INSERT INTO producto (nombre, descripcion, precio, stock, imagen_url, categoria_id) SELECT 'Lego Icons - Ramo de Flores Silvestres', 'Arreglo floral realista construido completamente con piezas LEGO.', 59990, 15, 'https://http2.mlstatic.com/D_NQ_NP_2X_702394-MLA99937500525_112025-F.webp', (SELECT id FROM categoria WHERE nombre = 'Icons') WHERE NOT EXISTS (SELECT 1 FROM producto WHERE nombre = 'Lego Icons - Ramo de Flores Silvestres');

INSERT INTO producto (nombre, descripcion, precio, stock, imagen_url, categoria_id) SELECT 'Lego Marvel - Guantelete del Infinito', 'Recreación dorada del Guantelete de Thanos con las 6 Gemas del Infinito.', 79990, 10, 'https://http2.mlstatic.com/D_NQ_NP_963272-CBT110839248748_052026-O-lego-marvel-super-heroes-76191-guantelete-del-infinito.webp', (SELECT id FROM categoria WHERE nombre = 'Marvel') WHERE NOT EXISTS (SELECT 1 FROM producto WHERE nombre = 'Lego Marvel - Guantelete del Infinito');
