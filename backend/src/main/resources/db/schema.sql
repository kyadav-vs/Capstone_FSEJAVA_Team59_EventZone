-- EventZone PostgreSQL schema (PostgreSQL 13+ for gen_random_uuid()).
--
-- Run once:
--   psql -U postgres -c "CREATE DATABASE eventzone;"
--   psql -U postgres -d eventzone -f backend/src/main/resources/db/schema.sql
--   psql -U postgres -d eventzone -f backend/src/main/resources/db/seed.sql     (optional sample data)
--
-- The prod profile uses ddl-auto=validate, so the JPA entities must match this file.

BEGIN;

CREATE TABLE users (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    email varchar(254) NOT NULL UNIQUE,
    password_hash varchar(255) NOT NULL,
    name varchar(150) NOT NULL,
    role varchar(20) NOT NULL DEFAULT 'ATTENDEE',
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    active boolean NOT NULL DEFAULT TRUE,   -- false = deactivated by an admin, cannot log in

    CONSTRAINT users_role_check
        CHECK (role IN ('ATTENDEE', 'ORGANISER', 'ADMIN'))
);

CREATE TABLE event_category (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name varchar(100) NOT NULL UNIQUE
);

CREATE TABLE event (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    organiser_id uuid NOT NULL,
    category_id uuid NOT NULL,
    title varchar(200) NOT NULL,
    description text NOT NULL,
    event_date timestamptz NOT NULL,
    venue varchar(255) NOT NULL,
    cover_image_url text,
    active boolean NOT NULL DEFAULT TRUE,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT event_organiser_fk
        FOREIGN KEY (organiser_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT event_category_fk
        FOREIGN KEY (category_id) REFERENCES event_category (id) ON DELETE RESTRICT
);

CREATE TABLE ticket_category (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id uuid NOT NULL,
    name varchar(100) NOT NULL,
    price numeric(12, 2) NOT NULL,
    total_seats integer NOT NULL,
    available_seats integer NOT NULL,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT ticket_category_event_fk
        FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE RESTRICT,
    CONSTRAINT ticket_category_event_name_unique UNIQUE (event_id, name),
    CONSTRAINT ticket_category_price_check
        CHECK (price >= 0 AND price <> 'NaN'::numeric),
    CONSTRAINT ticket_category_capacity_check
        CHECK (total_seats >= 0 AND available_seats BETWEEN 0 AND total_seats)
);

CREATE TABLE booking (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id uuid NOT NULL,
    ticket_category_id uuid NOT NULL,
    booking_ref varchar(64) NOT NULL UNIQUE,
    quantity integer NOT NULL,
    status varchar(20) NOT NULL DEFAULT 'CONFIRMED',
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT booking_user_fk
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT booking_ticket_category_fk
        FOREIGN KEY (ticket_category_id) REFERENCES ticket_category (id) ON DELETE RESTRICT,
    CONSTRAINT booking_quantity_check CHECK (quantity BETWEEN 1 AND 5),
    CONSTRAINT booking_status_check CHECK (status IN ('CONFIRMED', 'CANCELLED'))
);

-- Login tokens that were logged out before they expired
CREATE TABLE revoked_tokens (
    token_id varchar(36) PRIMARY KEY,
    expires_at timestamptz NOT NULL
);

CREATE INDEX event_organiser_idx ON event (organiser_id);
CREATE INDEX event_category_idx ON event (category_id);
CREATE INDEX event_active_date_idx ON event (event_date) WHERE active;
CREATE INDEX booking_user_idx ON booking (user_id);
CREATE INDEX booking_ticket_category_idx ON booking (ticket_category_id);

COMMIT;
