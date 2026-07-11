-- =========================================================
-- Postgres seed data (runs once on fresh volume, after schema.sql).
-- Idempotent: ON CONFLICT DO NOTHING so re-running is safe.
-- Demo logins (password = "password123" for all):
--   admin@smart.test  (ADMIN)
--   pro@smart.test    (PROFESSIONAL, linked to "Leela")
--   customer@smart.test (CUSTOMER)
-- BCrypt hash below is for the literal string "password123".
-- =========================================================

INSERT INTO service_type (type) VALUES
('plumber'),('electrician'),('carpenter'),('painter'),
('ac technician'),('gardener'),('pest control'),('appliance repair')
ON CONFLICT (type) DO NOTHING;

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
('Vikram','carpenter','Hebbal',13.0285,77.5970,true,'+91-98450-11234',4.2,3)
ON CONFLICT DO NOTHING;

INSERT INTO app_user (email, password_hash, role, created_at) VALUES
('admin@smart.test','$2a$10$1S98GTMBAwV0kxYc124XH.Y9oFgmcX8yBGpV74ZckksO5n5n2pKde','ADMIN','2026-07-11T00:00:00Z'),
('pro@smart.test','$2a$10$1S98GTMBAwV0kxYc124XH.Y9oFgmcX8yBGpV74ZckksO5n5n2pKde','PROFESSIONAL','2026-07-11T00:00:00Z'),
('customer@smart.test','$2a$10$1S98GTMBAwV0kxYc124XH.Y9oFgmcX8yBGpV74ZckksO5n5n2pKde','CUSTOMER','2026-07-11T00:00:00Z')
ON CONFLICT (email) DO NOTHING;

-- Link professional account to "Leela"
UPDATE professional SET app_user_id = (SELECT id FROM app_user WHERE email='pro@smart.test') WHERE name='Leela';

-- Sample bookings (idempotent via NOT EXISTS guards)
INSERT INTO booking (customer_id, professional_id, service_type, lat, lng, location_name, status, note, created_at)
SELECT u.id, p.id, 'plumber', 12.9719, 77.6412, 'Indiranagar, Bangalore', 'COMPLETED', 'Leaky kitchen tap', '2026-07-09T10:15:00Z'
FROM app_user u, professional p
WHERE u.email='customer@smart.test' AND p.name='Ramesh'
  AND NOT EXISTS (SELECT 1 FROM booking WHERE note='Leaky kitchen tap');

INSERT INTO booking (customer_id, professional_id, service_type, lat, lng, location_name, status, note, created_at)
SELECT u.id, p.id, 'carpenter', 12.9719, 77.6412, 'Indiranagar, Bangalore', 'REQUESTED', 'Wardrobe repair', '2026-07-10T14:30:00Z'
FROM app_user u, professional p
WHERE u.email='customer@smart.test' AND p.name='Leela'
  AND NOT EXISTS (SELECT 1 FROM booking WHERE note='Wardrobe repair');

INSERT INTO booking (customer_id, professional_id, service_type, lat, lng, location_name, status, note, created_at)
SELECT u.id, p.id, 'painter', 12.9250, 77.5938, 'Jayanagar, Bangalore', 'ACCEPTED', 'Hall painting', '2026-07-11T09:00:00Z'
FROM app_user u, professional p
WHERE u.email='customer@smart.test' AND p.name='Priya'
  AND NOT EXISTS (SELECT 1 FROM booking WHERE note='Hall painting');

-- Sample ratings for the completed booking
INSERT INTO rating (booking_id, professional_id, customer_id, stars, comment, created_at)
SELECT b.id, p.id, u.id, 5, 'Prompt and clean work, fixed it in 20 minutes.', '2026-07-09T12:00:00Z'
FROM booking b, professional p, app_user u
WHERE b.note='Leaky kitchen tap' AND p.name='Ramesh' AND u.email='customer@smart.test'
  AND NOT EXISTS (SELECT 1 FROM rating WHERE comment='Prompt and clean work, fixed it in 20 minutes.');

INSERT INTO rating (booking_id, professional_id, customer_id, stars, comment, created_at)
SELECT b.id, p.id, u.id, 4, 'Good, but a bit pricey.', '2026-07-09T12:30:00Z'
FROM booking b, professional p, app_user u
WHERE b.note='Leaky kitchen tap' AND p.name='Ramesh' AND u.email='customer@smart.test'
  AND NOT EXISTS (SELECT 1 FROM rating WHERE comment='Good, but a bit pricey.');

-- Convenience view for quick admin inspection (tables now exist)
CREATE OR REPLACE VIEW v_professional_ratings AS
SELECT p.id, p.name, p.service_type, p.location, p.available, p.phone,
       COALESCE((SELECT AVG(r.stars) FROM rating r WHERE r.professional_id = p.id), 0) AS avg_stars,
       (SELECT COUNT(*) FROM rating r WHERE r.professional_id = p.id) AS rating_count
FROM professional p;
