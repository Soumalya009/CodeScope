-- Google's permanent ID for a user who has signed in with Google.
ALTER TABLE users ADD COLUMN google_subject VARCHAR(255) UNIQUE;
