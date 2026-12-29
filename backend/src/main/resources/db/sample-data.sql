-- Sample events and bookings for LOCAL testing only (PostgreSQL).
--
-- Before running: replace both 'YourPassword123' values with your own local test password
-- (8 to 72 characters). Do not commit a real password here.
-- Safe to run more than once: rows that already exist are skipped.
--
-- Creates: org1@eventzone.com (organiser), user1@ and user2@eventzone.com (attendees),
-- 4 categories, 5 events with ticket types, 6 bookings (5 confirmed, 1 cancelled).

BEGIN;

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Needed by the Booking entity; skipped if it already exists
ALTER TABLE booking
    ADD COLUMN IF NOT EXISTS created_at timestamptz NOT NULL DEFAULT now();

-- 1. Organiser who owns the events
INSERT INTO users (id, email, password_hash, name, role, created_at)
SELECT gen_random_uuid(), 'org1@eventzone.com',
       crypt('YourPassword123', gen_salt('bf', 10)),
       'Arjun Events', 'ORGANISER', now()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'org1@eventzone.com');

-- 2. Attendees who make the bookings
INSERT INTO users (id, email, password_hash, name, role, created_at)
SELECT gen_random_uuid(), v.email,
       crypt('YourPassword123', gen_salt('bf', 10)),
       v.name, 'ATTENDEE', now()
FROM (VALUES
    ('user1@eventzone.com', 'Divya'),
    ('user2@eventzone.com', 'Ravi')
) AS v(email, name)
WHERE NOT EXISTS (SELECT 1 FROM users u WHERE u.email = v.email);

-- 3. Categories
INSERT INTO event_category (id, name)
SELECT gen_random_uuid(), v.name
FROM (VALUES ('Concert'), ('Sports'), ('Workshop'), ('Conference')) AS v(name)
WHERE NOT EXISTS (
    SELECT 1 FROM event_category c WHERE lower(c.name) = lower(v.name)
);

-- 4. Events
INSERT INTO event (id, title, description, event_date, venue, cover_image_url,
                   organiser_id, category_id, active, created_at)
SELECT gen_random_uuid(), v.title, v.description, v.event_date::timestamptz, v.venue,
       v.image, u.id, c.id, TRUE, now()
FROM (VALUES
    ('Rock Night 2027', 'Live rock concert by top bands', '2027-02-15 19:00:00+05:30', 'HICC Hyderabad', 'https://picsum.photos/seed/rock/800/400', 'Concert'),
    ('Acoustic Evening', 'A relaxed evening of acoustic music', '2027-03-06 18:30:00+05:30', 'Shilpakala Vedika, Hyderabad', 'https://picsum.photos/seed/acoustic/800/400', 'Concert'),
    ('City Marathon', '10K and half marathon through the city', '2027-03-21 06:00:00+05:30', 'Necklace Road, Hyderabad', 'https://picsum.photos/seed/marathon/800/400', 'Sports'),
    ('React Workshop', 'Hands-on React workshop for beginners', '2027-04-10 10:00:00+05:30', 'T-Hub, Hyderabad', 'https://picsum.photos/seed/react/800/400', 'Workshop'),
    ('Tech Summit 2027', 'Talks on AI, cloud and Java', '2027-05-08 09:30:00+05:30', 'BIEC Bengaluru', 'https://picsum.photos/seed/tech/800/400', 'Conference')
) AS v(title, description, event_date, venue, image, category)
JOIN users u ON u.email = 'org1@eventzone.com'
JOIN event_category c ON lower(c.name) = lower(v.category)
WHERE NOT EXISTS (SELECT 1 FROM event e WHERE e.title = v.title);

-- 5. Ticket types
INSERT INTO ticket_category (id, event_id, name, price, total_seats, available_seats, created_at)
SELECT gen_random_uuid(), e.id, v.name, v.price, v.seats, v.seats, now()
FROM (VALUES
    ('Rock Night 2027', 'General', 999.00, 200),
    ('Rock Night 2027', 'VIP', 2499.00, 50),
    ('Acoustic Evening', 'General', 499.00, 150),
    ('City Marathon', '10K Run', 599.00, 500),
    ('City Marathon', 'Half Marathon', 899.00, 300),
    ('React Workshop', 'Standard', 1499.00, 40),
    ('Tech Summit 2027', 'Standard', 1999.00, 300),
    ('Tech Summit 2027', 'VIP', 4999.00, 30)
) AS v(title, name, price, seats)
JOIN event e ON e.title = v.title
WHERE NOT EXISTS (
    SELECT 1 FROM ticket_category t WHERE t.event_id = e.id AND t.name = v.name
);

-- 6. Bookings; confirmed ones also reduce the available seats
WITH new_bookings AS (
    INSERT INTO booking (id, user_id, ticket_category_id, booking_ref, quantity, status, created_at)
    SELECT gen_random_uuid(), u.id, t.id, v.ref, v.quantity, v.status, now()
    FROM (VALUES
        ('EVZ-SAMPLE-0001', 'user1@eventzone.com', 'Rock Night 2027',  'General',  2, 'CONFIRMED'),
        ('EVZ-SAMPLE-0002', 'user1@eventzone.com', 'React Workshop',   'Standard', 1, 'CONFIRMED'),
        ('EVZ-SAMPLE-0003', 'user1@eventzone.com', 'City Marathon',    '10K Run',  1, 'CANCELLED'),
        ('EVZ-SAMPLE-0004', 'user2@eventzone.com', 'Rock Night 2027',  'VIP',      2, 'CONFIRMED'),
        ('EVZ-SAMPLE-0005', 'user2@eventzone.com', 'Acoustic Evening', 'General',  4, 'CONFIRMED'),
        ('EVZ-SAMPLE-0006', 'user2@eventzone.com', 'Tech Summit 2027', 'Standard', 3, 'CONFIRMED')
    ) AS v(ref, email, title, ticket, quantity, status)
    JOIN users u ON u.email = v.email
    JOIN event e ON e.title = v.title
    JOIN ticket_category t ON t.event_id = e.id AND t.name = v.ticket
    WHERE NOT EXISTS (SELECT 1 FROM booking b WHERE b.booking_ref = v.ref)
    RETURNING ticket_category_id, quantity, status
)
UPDATE ticket_category t
SET available_seats = t.available_seats - n.seats
FROM (
    SELECT ticket_category_id, SUM(quantity) AS seats
    FROM new_bookings
    WHERE status = 'CONFIRMED'
    GROUP BY ticket_category_id
) n
WHERE t.id = n.ticket_category_id;

COMMIT;
