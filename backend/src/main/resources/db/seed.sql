-- Sample data for PostgreSQL (from the project brief). Run after schema.sql.
-- password_hash values are placeholders until the auth story adds real BCrypt hashes.

BEGIN;

INSERT INTO users (email, password_hash, role, name) VALUES
    ('admin@eventzone.com', '$2a$10$hash', 'ADMIN', 'Admin'),
    ('org1@eventzone.com', '$2a$10$hash', 'ORGANISER', 'Arjun Events'),
    ('user1@eventzone.com', '$2a$10$hash', 'ATTENDEE', 'Divya');

INSERT INTO event_category (name) VALUES
    ('Concert'), ('Sports'), ('Workshop'), ('Conference');

INSERT INTO event (title, description, event_date, venue, cover_image_url, organiser_id, category_id) VALUES
    ('Rock Night 2027', 'Live rock concert by top bands',
     '2027-01-15 19:00:00+05:30', 'HICC Hyderabad', 'https://picsum.photos/seed/rock/400',
     (SELECT id FROM users WHERE email = 'org1@eventzone.com'),
     (SELECT id FROM event_category WHERE name = 'Concert'));

INSERT INTO ticket_category (event_id, name, price, total_seats, available_seats) VALUES
    ((SELECT id FROM event WHERE title = 'Rock Night 2027'), 'General', 999.00, 200, 200),
    ((SELECT id FROM event WHERE title = 'Rock Night 2027'), 'VIP', 2499.00, 50, 50);

COMMIT;
