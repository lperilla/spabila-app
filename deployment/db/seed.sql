-- Centros y espacios iniciales. Se ejecuta tras schema.sql, solo al crear la base de datos vacía.
-- OJO: el aforo (capacity) es provisional (10) hasta conocer el real de cada sala.

INSERT INTO location (name, timezone) VALUES
    ('Templo nuevo', 'Europe/Madrid'),
    ('Antigua parroquia', 'Europe/Madrid');

-- Horario provisional: todos los días de 08:00 a 22:00 (editable desde el panel de administración).
INSERT INTO location_opening_hours (location_id, day_of_week, open_time, close_time)
SELECT l.id, d, TIME '08:00', TIME '22:00'
FROM location l, generate_series(1, 7) AS d;

INSERT INTO space (location_id, name, capacity)
SELECT l.id, s.name, 10
FROM location l
JOIN (VALUES
    ('Templo nuevo', 'SAC P-1 Salón parroquial'),
    ('Templo nuevo', 'SAC P-1 Sala ascensor'),
    ('Templo nuevo', 'SAC PB Antiguo confesionario'),
    ('Templo nuevo', 'SAC PB Sala acristalada'),
    ('Templo nuevo', 'SAC PB Templo'),
    ('Templo nuevo', 'SAC P1 Sala grande'),
    ('Templo nuevo', 'SAC P1 Sala pequeña'),
    ('Antigua parroquia', 'ANTIGUA PB Sala Norte'),
    ('Antigua parroquia', 'ANTIGUA PB Sala Sur'),
    ('Antigua parroquia', 'ANTIGUA PB Sala Grande'),
    ('Antigua parroquia', 'ANTIGUA PB Cocina')
) AS s(location_name, name) ON s.location_name = l.name;
