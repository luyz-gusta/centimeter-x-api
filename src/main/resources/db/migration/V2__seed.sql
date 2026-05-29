-- =============================================================================
-- Centimeter-X, catálogo mínimo (V2__seed.sql)
-- Estações-base GNSS reais da rede IGS no Brasil, com coordenadas reais.
-- IDs fixos (determinísticos) para que o DataSeeder e os testes possam referenciá-las.
-- Contas, rovers, sessões e ocorrências de demonstração são criados pelo DataSeeder
-- (precisam de hash BCrypt em runtime), mantendo este script puramente declarativo.
-- =============================================================================

INSERT INTO base_stations (id, code, name, latitude, longitude, online, constellations, last_product_update) VALUES
    ('a0000000-0000-0000-0000-0000000000b1', 'BRAZ', 'Brasília IGS Station',          -15.9475, -47.8779, TRUE,  'GPS,GALILEO',          NULL),
    ('a0000000-0000-0000-0000-0000000000c2', 'CHPI', 'Cachoeira Paulista IGS Station', -22.6869, -45.0046, TRUE,  'GPS,GLONASS,GALILEO',  NULL),
    ('a0000000-0000-0000-0000-0000000000d3', 'POVE', 'Porto Velho IGS Station',         -8.7091, -63.8964, FALSE, 'GPS,GLONASS',          NULL),
    ('a0000000-0000-0000-0000-0000000000e4', 'BRFT', 'Fortaleza IGS Station',           -3.8774, -38.4255, TRUE,  'GPS,GALILEO,BEIDOU',   NULL),
    ('a0000000-0000-0000-0000-0000000000f5', 'UFPR', 'Curitiba IGS Station',           -25.4485, -49.2308, TRUE,  'GPS,GLONASS,GALILEO',  NULL),
    ('a0000000-0000-0000-0000-000000000a06', 'NAUS', 'Manaus IGS Station',              -3.0228, -60.0550, TRUE,  'GPS,GALILEO',          NULL);
