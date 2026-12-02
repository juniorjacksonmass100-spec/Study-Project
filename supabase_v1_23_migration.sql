-- ============================================================================
-- Timetable Reminder — v1.17 (versionCode 18) Supabase Cloud Migration
-- Run this in Supabase SQL Editor. Safe & idempotent on any live database.
--
-- Includes:
--   1. Schema additions on public.user_routines (days_csv, last_completed_date)
--   2. Ardhi University (LMV 2) timetable update:
--        - Exact 15 weekly sessions from 01/12/2026 official board
--        - Title Case module names, plain course titles (no [LMV] tags)
--        - Removed Tue 09:10–11:10 LM 232 & skipped LM 161 (Industrial Training)
--   3. Global timetable_versions bump across ALL streams (auto-restores deleted
--      official classes for active users on next sync) + latest_app_version = 18
--   4. Public app_releases entry for v1.17 (versionCode = 18)
--   5. Targeted announcement ONLY for Ardhi University / LMV 2 students
--
-- Remember to replace PASTE_YOUR_V1_17_APK_URL_HERE with your APK download URL.
-- ============================================================================

BEGIN;

-- 1. Add weekday-schedule & daily completion tracking columns to public.user_routines
ALTER TABLE public.user_routines
    ADD COLUMN IF NOT EXISTS days_csv TEXT NOT NULL DEFAULT '1,2,3,4,5,6,7';

ALTER TABLE public.user_routines
    ADD COLUMN IF NOT EXISTS last_completed_date TEXT NOT NULL DEFAULT '';

-- 2. Replace Ardhi University (LMV 2) timetable with the exact 15 Title Case sessions
DELETE FROM public.timetables
WHERE stream = 'LMV 2';

INSERT INTO public.timetables (
    stream,
    group_name,
    day_of_week,
    start_time,
    end_time,
    type,
    course_code,
    course_name,
    room,
    lecturer,
    color_hex
)
VALUES
    ('LMV 2', 'ALL', 1, '07:00', '09:00', 'Lecture', 'LM 262', 'Research Methodology', '8B (#187)', 'Prof. Lucian C.', '#6C5CE7'),
    ('LMV 2', 'ALL', 1, '09:10', '11:10', 'Lecture', 'LM 253', 'Land Law I', 'R76 (#369)', 'Mr. Muzahula D., Mr. Faraja J.', '#00CEC9'),
    ('LMV 2', 'ALL', 1, '11:20', '13:20', 'Lecture', 'RE 233', 'Business Accounts', '4B (#187)', 'Mr. Simple T., Mr. Jasco', '#0984E3'),
    ('LMV 2', 'ALL', 1, '15:40', '17:40', 'Lecture', 'RE 233', 'Business Accounts', '4B (#187)', 'Mr. Simple T., Mr. Jasco', '#0984E3'),
    ('LMV 2', 'ALL', 1, '17:50', '19:50', 'Lecture', 'LM 213', 'Housing', 'R76 (#369)', 'Dr. Millanzi E.', '#FD79A8'),
    ('LMV 2', 'ALL', 2, '11:20', '13:20', 'Lecture', 'LM 253', 'Land Law I', '4B (#187)', 'Mr. Muzahula D., Mr. Faraja J.', '#00CEC9'),
    ('LMV 2', 'ALL', 2, '15:40', '17:40', 'Lecture', 'LM 242', 'Principles and Methods of Valuation', 'R68 (#130)', 'Mr. Mwassa L.', '#00B894'),
    ('LMV 2', 'ALL', 2, '17:50', '19:50', 'Lecture', 'PM 213', 'Building Construction', 'R56 (#130)', 'Dr. Mselle J.', '#E17055'),
    ('LMV 2', 'ALL', 3, '13:30', '15:30', 'Lecture', 'LM 242', 'Principles and Methods of Valuation', 'R67 (#130)', 'Mr. Mwassa L.', '#00B894'),
    ('LMV 2', 'ALL', 3, '17:50', '19:50', 'Lecture', 'LM 232', 'Basics of Urban and Rural Planning', '2B (#187)', 'Dr. Kachenje Y.', '#FDCB6E'),
    ('LMV 2', 'ALL', 4, '07:00', '09:00', 'Lecture', 'LM 212', 'Land Economics', 'R38+39 (#212)', 'Dr. Kayera H.', '#A29BFE'),
    ('LMV 2', 'ALL', 4, '09:10', '11:10', 'Lecture', 'LM 262', 'Research Methodology', 'R38+39 (#212)', 'Prof. Lucian C.', '#6C5CE7'),
    ('LMV 2', 'ALL', 4, '11:20', '13:20', 'Lecture', 'LM 213', 'Housing', 'R68 (#130)', 'Dr. Millanzi E.', '#FD79A8'),
    ('LMV 2', 'ALL', 4, '15:40', '17:40', 'Lecture', 'LM 212', 'Land Economics', 'R38+39 (#212)', 'Dr. Kayera H.', '#A29BFE'),
    ('LMV 2', 'ALL', 5, '13:30', '15:30', 'Lecture', 'PM 213', 'Building Construction', 'R67 (#130)', 'Dr. Mselle J.', '#E17055');

-- 3. Global version bump across ALL tracked streams so active users auto-sync
--    and restore any accidentally deleted official classes, while tracking v1.17 (18).
INSERT INTO public.timetable_versions (
    stream,
    version,
    change_summary,
    min_app_version,
    latest_app_version,
    update_url
)
VALUES (
    'LMV 2',
    1,
    'Updated Ardhi LMV 2 timetable with full Title Case module names and 15 verified sessions',
    1,
    18,
    'PASTE_YOUR_V1_17_APK_URL_HERE'
)
ON CONFLICT (stream) DO UPDATE SET
    change_summary = EXCLUDED.change_summary;

UPDATE public.timetable_versions
SET version = version + 1,
    min_app_version = 1,
    latest_app_version = GREATEST(latest_app_version, 18),
    update_url = 'PASTE_YOUR_V1_17_APK_URL_HERE',
    updated_at = NOW();

-- 4. Publish v1.17 (versionCode 18) release note to public.app_releases
INSERT INTO public.app_releases (
    version_code,
    version_name,
    title,
    changes_summary,
    released_at,
    download_url
)
VALUES (
    18,
    '1.17',
    'Timetable Reminder v1.17 — Study Focus, Full-Screen Alarms & Kiswahili',
    'Added dedicated Study Focus Mode (15m/25m/50m/Custom + ambient audio & vibrate), pure Kiswahili language switcher, full-screen ringing alarms for custom reminders with exact Date & Time picker, weekly auto-resetting Preparation checklists, weekday & streak-tracked Daily Routines, 3-dot Quick Actions menu, Status Updates hub, live Ardhi LMV 2 timetable update, and fixed stale version detection.',
    '02 Dec 2026',
    'PASTE_YOUR_V1_17_APK_URL_HERE'
)
ON CONFLICT (version_code) DO UPDATE SET
    version_name = EXCLUDED.version_name,
    title = EXCLUDED.title,
    changes_summary = EXCLUDED.changes_summary,
    released_at = EXCLUDED.released_at,
    download_url = COALESCE(NULLIF(EXCLUDED.download_url, ''), public.app_releases.download_url);

-- 5. Targeted announcement ONLY for Ardhi University / LMV 2 students (14-day expiry)
INSERT INTO public.announcements (
    id,
    title,
    message,
    priority,
    target_university,
    target_stream,
    created_at_millis,
    expires_at_millis,
    is_active
)
VALUES (
    'ardhi_lmv2_schedule_update_2026_v17',
    'LMV 2 Timetable Updated 📚',
    'Your Ardhi University LMV 2 timetable has been updated with full module names across all 15 weekly sessions (Land Economics, Housing, Basics of Urban and Rural Planning, Principles and Methods of Valuation, Land Law I, Research Methodology, Building Construction, and Business Accounts). Tap Restore Official on your Timetable screen if any class is missing!',
    'NORMAL',
    'Ardhi University',
    'LMV 2',
    (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT,
    ((EXTRACT(EPOCH FROM NOW()) + 14 * 86400) * 1000)::BIGINT,
    TRUE
)
ON CONFLICT (id) DO UPDATE SET
    title = EXCLUDED.title,
    message = EXCLUDED.message,
    priority = EXCLUDED.priority,
    target_university = EXCLUDED.target_university,
    target_stream = EXCLUDED.target_stream,
    created_at_millis = EXCLUDED.created_at_millis,
    expires_at_millis = EXCLUDED.expires_at_millis,
    is_active = TRUE;

COMMIT;
