-- ============================================================================
-- Timetable Reminder v1.31 — Remote Timetable Suspension & Wipe Control
--
-- Features:
--   1. Adds remote `is_suspended`, `suspension_message`, and
--      `official_tests_enabled` columns to `public.timetable_versions`.
--   2. Enables instant remote timetable/exam suspension & offline lock across
--      Android and iOS PWA (while preserving 100% offline access when active).
--   3. Temporarily suspends IFM timetables (no announcement notification pushed).
--
-- Safe & idempotent: Can be re-run without losing user accounts, routines,
-- streaks, custom assignments, or other universities' timetables.
-- ============================================================================

BEGIN;

-- 1. Add remote suspension & exam visibility flags to timetable_versions
ALTER TABLE public.timetable_versions
    ADD COLUMN IF NOT EXISTS is_suspended BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS suspension_message TEXT NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS official_tests_enabled BOOLEAN NOT NULL DEFAULT TRUE;

-- Ensure Realtime broadcasts UPDATE/INSERT events cleanly for timetable_versions
ALTER TABLE public.timetable_versions REPLICA IDENTITY FULL;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
        IF NOT EXISTS (
            SELECT 1 FROM pg_publication_tables
            WHERE pubname = 'supabase_realtime'
              AND schemaname = 'public'
              AND tablename = 'timetable_versions'
        ) THEN
            ALTER PUBLICATION supabase_realtime ADD TABLE public.timetable_versions;
        END IF;
    END IF;
END $$;

-- 2. Temporarily wipe IFM rows in public.timetables & insert 1 hidden notice row
--    per IFM stream (ensures BOTH older APKs and v1.31+ APKs clear cached classes)
DELETE FROM public.timetables
WHERE stream IN (SELECT stream FROM public.programs WHERE university = 'IFM');

INSERT INTO public.timetables (
    stream, group_name, day_of_week, start_time, end_time, type,
    course_code, course_name, room, lecturer, color_hex
)
SELECT
    p.stream,
    'ALL',
    0,
    '23:59',
    '23:59',
    'Notice',
    'SUSPENDED',
    'Timetable Temporarily Suspended',
    '',
    'IFM Administration',
    '#6C5CE7'
FROM public.programs p
WHERE p.university = 'IFM';

-- 3. Mark all IFM streams as remotely suspended & disable bundled official tests
INSERT INTO public.timetable_versions (
    stream, version, change_summary, min_app_version, latest_app_version, update_url,
    is_suspended, suspension_message, official_tests_enabled
)
SELECT
    p.stream,
    17,
    'Timetable Temporarily Suspended',
    COALESCE((SELECT MAX(min_app_version) FROM public.timetable_versions), 20),
    COALESCE((SELECT MAX(latest_app_version) FROM public.timetable_versions), 23),
    COALESCE((SELECT NULLIF(MAX(update_url), '') FROM public.timetable_versions), ''),
    TRUE,
    'IFM timetables are temporarily suspended. They will be restored shortly.',
    FALSE
FROM public.programs p
WHERE p.university = 'IFM'
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = 'Timetable Temporarily Suspended',
    is_suspended = TRUE,
    suspension_message = 'IFM timetables are temporarily suspended. They will be restored shortly.',
    official_tests_enabled = FALSE,
    updated_at = NOW();

COMMIT;

-- ============================================================================
-- FUTURE ADMIN QUICK-REFERENCE SNIPPETS (DO NOT UNCOMMENT UNTIL NEEDED)
-- ============================================================================
-- A) TO RESTORE IFM LATER (after inserting active IFM rows into public.timetables):
--    UPDATE public.timetable_versions
--    SET is_suspended = FALSE,
--        suspension_message = '',
--        official_tests_enabled = TRUE,
--        version = version + 1,
--        change_summary = 'IFM Timetables Restored',
--        updated_at = NOW()
--    WHERE stream IN (SELECT stream FROM public.programs WHERE university = 'IFM');
--
-- B) TO SUSPEND & WIPE ANY UNIVERSITY / COURSE / STREAM IN THE FUTURE:
--    -- 1. Wipe rows & insert hidden day_of_week = 0 row for older APK compatibility:
--    DELETE FROM public.timetables WHERE stream IN (SELECT stream FROM public.programs WHERE university = 'UDSM');
--    INSERT INTO public.timetables (
--        stream, group_name, day_of_week, start_time, end_time, type,
--        course_code, course_name, room, lecturer, color_hex
--    )
--    SELECT stream, 'ALL', 0, '23:59', '23:59', 'Notice', 'SUSPENDED', 'Timetable Temporarily Suspended', '', 'Administration', '#6C5CE7'
--    FROM public.programs WHERE university = 'UDSM';
--
--    -- 2. Suspend via timetable_versions (locks offline & disables official tests):
--    UPDATE public.timetable_versions
--    SET is_suspended = TRUE,
--        suspension_message = 'Timetables are temporarily unavailable.',
--        official_tests_enabled = FALSE,
--        version = version + 1,
--        updated_at = NOW()
--    WHERE stream IN (SELECT stream FROM public.programs WHERE university = 'UDSM');
-- ============================================================================
