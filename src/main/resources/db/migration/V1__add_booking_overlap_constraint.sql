CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE bookings
ADD CONSTRAINT no_overlap_bookings
EXCLUDE USING GIST (
    room_id WITH =,
    tsrange(start_time, end_time, '[)') WITH &&
);
