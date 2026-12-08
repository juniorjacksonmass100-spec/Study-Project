-- ============================================================================
-- Timetable Reminder — v1.29 Daily App Visit Streak & 2-Day Freeze Cloud Sync
-- Adds streak columns to public.profiles so each signed-in student's daily
-- visit streak, best streak, total active days, and earned streak freezes
-- (max 2) persist across reinstalls and phone switches.
-- Existing RLS ("Users can read/update own profile") already allows each user
-- to read & sync their own streak columns safely.
-- ============================================================================

BEGIN;

ALTER TABLE public.profiles
    ADD COLUMN IF NOT EXISTS app_current_streak INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS app_best_streak INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS app_total_visit_days INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS app_streak_freezes INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS app_last_visit_date TEXT NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS app_visited_dates_csv TEXT NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS app_frozen_dates_csv TEXT NOT NULL DEFAULT '';

COMMIT;
