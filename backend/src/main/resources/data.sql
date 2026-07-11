-- =========================================================
-- Seed data for Smart-Services
-- Runs on BOTH H2 (dev) and PostgreSQL (prod profile) via
-- Spring's spring.sql.init. Identifiers are lowercase so
-- they work unquoted on Postgres (which folds to lower case).
-- Safe to re-run: uses INSERT ... ON CONFLICT where possible,
-- but for plain H2 we keep simple INSERTs (db is ephemeral).
-- =========================================================

-- Service catalog
INSERT INTO service_type (type) VALUES ('plumber');
INSERT INTO service_type (type) VALUES ('electrician');
INSERT INTO service_type (type) VALUES ('carpenter');
INSERT INTO service_type (type) VALUES ('painter');
INSERT INTO service_type (type) VALUES ('ac technician');
INSERT INTO service_type (type) VALUES ('gardener');
INSERT INTO service_type (type) VALUES ('pest control');
INSERT INTO service_type (type) VALUES ('appliance repair');

-- Professionals (Bengaluru-focused demo dataset)
INSERT INTO professional (name, service_type, location, lat, lng, available, phone, rating_average, rating_count) VALUES
('Ramesh','plumber','Indiranagar',12.9719,77.6412,true,'+91-98450-11223',4.6,12),
('Anita','plumber','Koramangala',12.9352,77.6245,true,'+91-98450-11224',4.9,8),
('Suresh','electrician','Jayanagar',12.9250,77.5938,false,'+91-98450-11225',4.2,5),
('Kumar','plumber','Hebbal',13.0285,77.5970,true,'+91-98450-11226',4.0,3),
('Leela','carpenter','Indiranagar',12.9719,77.6412,true,'+91-98450-11227',4.8,15),
('Manoj','electrician','Koramangala',12.9352,77.6245,true,'+91-98450-11228',4.5,9),
('Priya','painter','Jayanagar',12.9250,77.5938,true,'+91-98450-11229',4.7,6),
('Ravi','ac technician','Indiranagar',12.9719,77.6412,true,'+91-98450-11230',4.3,4),
('Deepa','gardener','Hebbal',13.0285,77.5970,true,'+91-98450-11231',4.4,2),
('Arun','pest control','Koramangala',12.9352,77.6245,false,'+91-98450-11232',4.1,7),
('Sara','appliance repair','Jayanagar',12.9250,77.5938,true,'+91-98450-11233',4.6,10),
('Vikram','carpenter','Hebbal',13.0285,77.5970,true,'+91-98450-11234',4.2,3);

-- Demo accounts (password = "password123" for all; BCrypt hashes below)
-- Hash generated with BCrypt strength 10 for the literal string "password123".
-- admin@smart.test / pro@smart.test / customer@smart.test
INSERT INTO app_user (email, password_hash, role, created_at) VALUES
('admin@smart.test','$2a$10$1S98GTMBAwV0kxYc124XH.Y9oFgmcX8yBGpV74ZckksO5n5n2pKde','ADMIN','2026-07-11T00:00:00Z'),
('pro@smart.test','$2a$10$1S98GTMBAwV0kxYc124XH.Y9oFgmcX8yBGpV74ZckksO5n5n2pKde','PROFESSIONAL','2026-07-11T00:00:00Z'),
('customer@smart.test','$2a$10$1S98GTMBAwV0kxYc124XH.Y9oFgmcX8yBGpV74ZckksO5n5n2pKde','CUSTOMER','2026-07-11T00:00:00Z');

-- Link the professional account to "Leela" (a carpenter in Indiranagar)
UPDATE professional SET app_user_id = (SELECT id FROM app_user WHERE email='pro@smart.test') WHERE name='Leela';

-- Sample bookings: customer@smart.test -> various professionals
INSERT INTO booking (customer_id, professional_id, service_type, lat, lng, location_name, status, note, created_at) VALUES
((SELECT id FROM app_user WHERE email='customer@smart.test'),
 (SELECT id FROM professional WHERE name='Ramesh'),
 'plumber', 12.9719, 77.6412, 'Indiranagar, Bangalore', 'COMPLETED', 'Leaky kitchen tap', '2026-07-09T10:15:00Z'),
((SELECT id FROM app_user WHERE email='customer@smart.test'),
 (SELECT id FROM professional WHERE name='Leela'),
 'carpenter', 12.9719, 77.6412, 'Indiranagar, Bangalore', 'REQUESTED', 'Wardrobe repair', '2026-07-10T14:30:00Z'),
((SELECT id FROM app_user WHERE email='customer@smart.test'),
 (SELECT id FROM professional WHERE name='Priya'),
 'painter', 12.9250, 77.5938, 'Jayanagar, Bangalore', 'ACCEPTED', 'Hall painting', '2026-07-11T09:00:00Z');

-- Sample ratings for completed bookings
INSERT INTO rating (booking_id, professional_id, customer_id, stars, comment, created_at) VALUES
((SELECT id FROM booking WHERE note='Leaky kitchen tap'),
 (SELECT id FROM professional WHERE name='Ramesh'),
 (SELECT id FROM app_user WHERE email='customer@smart.test'),
 5, 'Prompt and clean work, fixed it in 20 minutes.', '2026-07-09T12:00:00Z'),
((SELECT id FROM booking WHERE note='Leaky kitchen tap'),
 (SELECT id FROM professional WHERE name='Ramesh'),
 (SELECT id FROM app_user WHERE email='customer@smart.test'),
 4, 'Good, but a bit pricey.', '2026-07-09T12:30:00Z');
