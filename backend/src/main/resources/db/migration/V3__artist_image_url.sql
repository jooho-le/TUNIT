-- Additive only: existing artist IDs and preference/genre relationships are preserved.
ALTER TABLE artists ADD COLUMN image_url TEXT;
