-- Datos de ejemplo (solo se cargan si la tabla categoria está vacía)

INSERT INTO proveedor (nombre, ciudad) VALUES ('Distribuidora Andina', 'Quito');
INSERT INTO proveedor (nombre, ciudad) VALUES ('Accesorios del Pacífico', 'Guayaquil');
INSERT INTO proveedor (nombre, ciudad) VALUES ('Química Austral', 'Cuenca');

INSERT INTO categoria (nombre) VALUES ('Pinturas');
INSERT INTO categoria (nombre) VALUES ('Accesorios');
INSERT INTO categoria (nombre) VALUES ('Complementos');

INSERT INTO producto (nombre, precio, stock, categoria_id)
    SELECT 'Pintura interior (caneca)', 68.0, 15, id FROM categoria WHERE nombre = 'Pinturas';
INSERT INTO producto (nombre, precio, stock, categoria_id)
    SELECT 'Esmalte sintético (galón)', 18.5, 40, id FROM categoria WHERE nombre = 'Pinturas';
INSERT INTO producto (nombre, precio, stock, categoria_id)
    SELECT 'Látex vinilo acrílico (galón)', 14.0, 25, id FROM categoria WHERE nombre = 'Pinturas';
INSERT INTO producto (nombre, precio, stock, categoria_id)
    SELECT 'Pintura exterior (caneca)', 85.0, 10, id FROM categoria WHERE nombre = 'Pinturas';
INSERT INTO producto (nombre, precio, stock, categoria_id)
    SELECT 'Anticorrosivo (galón)', 21.0, 30, id FROM categoria WHERE nombre = 'Pinturas';
INSERT INTO producto (nombre, precio, stock, categoria_id)
    SELECT 'Barniz para madera (galón)', 24.0, 18, id FROM categoria WHERE nombre = 'Pinturas';
INSERT INTO producto (nombre, precio, stock, categoria_id)
    SELECT 'Rodillo', 4.5, 60, id FROM categoria WHERE nombre = 'Accesorios';
INSERT INTO producto (nombre, precio, stock, categoria_id)
    SELECT 'Brocha de 3 pulgadas', 2.75, 80, id FROM categoria WHERE nombre = 'Accesorios';
INSERT INTO producto (nombre, precio, stock, categoria_id)
    SELECT 'Bandeja para pintura', 3.0, 35, id FROM categoria WHERE nombre = 'Accesorios';
INSERT INTO producto (nombre, precio, stock, categoria_id)
    SELECT 'Thinner (galón)', 9.5, 50, id FROM categoria WHERE nombre = 'Complementos';
INSERT INTO producto (nombre, precio, stock, categoria_id)
    SELECT 'Empaste interior (saco)', 12.0, 45, id FROM categoria WHERE nombre = 'Complementos';
INSERT INTO producto (nombre, precio, stock, categoria_id)
    SELECT 'Sellador acrílico (galón)', 11.0, 22, id FROM categoria WHERE nombre = 'Complementos';

INSERT INTO producto_proveedor (producto_id, proveedor_id)
SELECT p.id, v.id FROM (VALUES
    ('Pintura interior (caneca)', 'Distribuidora Andina'),
    ('Pintura interior (caneca)', 'Química Austral'),
    ('Esmalte sintético (galón)', 'Distribuidora Andina'),
    ('Látex vinilo acrílico (galón)', 'Distribuidora Andina'),
    ('Látex vinilo acrílico (galón)', 'Química Austral'),
    ('Pintura exterior (caneca)', 'Distribuidora Andina'),
    ('Pintura exterior (caneca)', 'Química Austral'),
    ('Anticorrosivo (galón)', 'Distribuidora Andina'),
    ('Barniz para madera (galón)', 'Distribuidora Andina'),
    ('Rodillo', 'Accesorios del Pacífico'),
    ('Rodillo', 'Química Austral'),
    ('Brocha de 3 pulgadas', 'Accesorios del Pacífico'),
    ('Bandeja para pintura', 'Accesorios del Pacífico'),
    ('Thinner (galón)', 'Química Austral'),
    ('Empaste interior (saco)', 'Química Austral'),
    ('Sellador acrílico (galón)', 'Química Austral')
) AS r(producto, proveedor)
JOIN producto p ON p.nombre = r.producto
JOIN proveedor v ON v.nombre = r.proveedor;

WITH pf AS (INSERT INTO perfil_cliente (direccion, telefono, ciudad)
    VALUES ('Av. Amazonas 123', '0991234567', 'Quito') RETURNING id)
INSERT INTO cliente (nombre, correo, perfil_id) SELECT 'Ana Torres', 'ana.torres@correo.com', id FROM pf;
WITH pf AS (INSERT INTO perfil_cliente (direccion, telefono, ciudad)
    VALUES ('Av. 9 de Octubre 45', '0995550101', 'Guayaquil') RETURNING id)
INSERT INTO cliente (nombre, correo, perfil_id) SELECT 'Luis Andrade', 'luis.andrade@correo.com', id FROM pf;
WITH pf AS (INSERT INTO perfil_cliente (direccion, telefono, ciudad)
    VALUES ('Calle Bolívar 78', '0972223344', 'Quito') RETURNING id)
INSERT INTO cliente (nombre, correo, perfil_id) SELECT 'Sofía Paredes', 'sofia.paredes@correo.com', id FROM pf;
WITH pf AS (INSERT INTO perfil_cliente (direccion, telefono, ciudad)
    VALUES ('Av. Loja 300', '0987654321', 'Cuenca') RETURNING id)
INSERT INTO cliente (nombre, correo, perfil_id) SELECT 'Carlos Mendoza', 'c.mendoza@correo.com', id FROM pf;

WITH pe AS (INSERT INTO pedido (fecha, estado, cliente_id)
    SELECT DATE '2026-10-02', 'PAGADO', id FROM cliente WHERE correo = 'ana.torres@correo.com' RETURNING id)
INSERT INTO detalle_pedido (cantidad, precio_unitario, pedido_id, producto_id)
SELECT l.cantidad, p.precio, pe.id, p.id FROM pe,
    (VALUES ('Pintura interior (caneca)', 1), ('Esmalte sintético (galón)', 2)) AS l(producto, cantidad)
    JOIN producto p ON p.nombre = l.producto;
WITH pe AS (INSERT INTO pedido (fecha, estado, cliente_id)
    SELECT DATE '2026-10-20', 'PAGADO', id FROM cliente WHERE correo = 'ana.torres@correo.com' RETURNING id)
INSERT INTO detalle_pedido (cantidad, precio_unitario, pedido_id, producto_id)
SELECT l.cantidad, p.precio, pe.id, p.id FROM pe,
    (VALUES ('Látex vinilo acrílico (galón)', 1), ('Anticorrosivo (galón)', 1)) AS l(producto, cantidad)
    JOIN producto p ON p.nombre = l.producto;
WITH pe AS (INSERT INTO pedido (fecha, estado, cliente_id)
    SELECT DATE '2026-10-05', 'PAGADO', id FROM cliente WHERE correo = 'luis.andrade@correo.com' RETURNING id)
INSERT INTO detalle_pedido (cantidad, precio_unitario, pedido_id, producto_id)
SELECT l.cantidad, p.precio, pe.id, p.id FROM pe,
    (VALUES ('Pintura exterior (caneca)', 2), ('Esmalte sintético (galón)', 3)) AS l(producto, cantidad)
    JOIN producto p ON p.nombre = l.producto;
WITH pe AS (INSERT INTO pedido (fecha, estado, cliente_id)
    SELECT DATE '2026-11-01', 'PENDIENTE', id FROM cliente WHERE correo = 'luis.andrade@correo.com' RETURNING id)
INSERT INTO detalle_pedido (cantidad, precio_unitario, pedido_id, producto_id)
SELECT l.cantidad, p.precio, pe.id, p.id FROM pe,
    (VALUES ('Rodillo', 1)) AS l(producto, cantidad)
    JOIN producto p ON p.nombre = l.producto;
WITH pe AS (INSERT INTO pedido (fecha, estado, cliente_id)
    SELECT DATE '2026-10-12', 'PAGADO', id FROM cliente WHERE correo = 'sofia.paredes@correo.com' RETURNING id)
INSERT INTO detalle_pedido (cantidad, precio_unitario, pedido_id, producto_id)
SELECT l.cantidad, p.precio, pe.id, p.id FROM pe,
    (VALUES ('Esmalte sintético (galón)', 5), ('Barniz para madera (galón)', 2), ('Thinner (galón)', 2)) AS l(producto, cantidad)
    JOIN producto p ON p.nombre = l.producto;
WITH pe AS (INSERT INTO pedido (fecha, estado, cliente_id)
    SELECT DATE '2026-11-05', 'ENVIADO', id FROM cliente WHERE correo = 'sofia.paredes@correo.com' RETURNING id)
INSERT INTO detalle_pedido (cantidad, precio_unitario, pedido_id, producto_id)
SELECT l.cantidad, p.precio, pe.id, p.id FROM pe,
    (VALUES ('Brocha de 3 pulgadas', 1), ('Bandeja para pintura', 2)) AS l(producto, cantidad)
    JOIN producto p ON p.nombre = l.producto;
WITH pe AS (INSERT INTO pedido (fecha, estado, cliente_id)
    SELECT DATE '2026-10-28', 'PAGADO', id FROM cliente WHERE correo = 'c.mendoza@correo.com' RETURNING id)
INSERT INTO detalle_pedido (cantidad, precio_unitario, pedido_id, producto_id)
SELECT l.cantidad, p.precio, pe.id, p.id FROM pe,
    (VALUES ('Sellador acrílico (galón)', 1), ('Empaste interior (saco)', 2), ('Thinner (galón)', 3)) AS l(producto, cantidad)
    JOIN producto p ON p.nombre = l.producto;
WITH pe AS (INSERT INTO pedido (fecha, estado, cliente_id)
    SELECT DATE '2026-11-10', 'CANCELADO', id FROM cliente WHERE correo = 'c.mendoza@correo.com' RETURNING id)
INSERT INTO detalle_pedido (cantidad, precio_unitario, pedido_id, producto_id)
SELECT l.cantidad, p.precio, pe.id, p.id FROM pe,
    (VALUES ('Pintura interior (caneca)', 1)) AS l(producto, cantidad)
    JOIN producto p ON p.nombre = l.producto;
