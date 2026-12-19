INSERT INTO `user` (email) VALUES ('ana@example.invalid'), ('leo@example.invalid');
INSERT INTO category (id, description) VALUES ('libros', 'Libros');
INSERT INTO product (name, description, price, quantity, category_id) VALUES
    ('Rutas de papel', 'Guía ilustrada', 20.00, 50, 'libros'),
    ('Cuaderno azul', 'Cuaderno de viaje', 12.50, 25, 'libros');
