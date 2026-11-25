-- ============================================================================
-- Timetable Reminder v1.13 Live Catalog Sync Migration
-- Adds:
--   CBE (College of Business Education — Dar es Salaam Campus)
--   Course: BAT (Bachelor in Accounting and Taxation) — Year 2
--   Streams:
--     1. BAT 2A (TFC-A) — 12 Lecture sessions (8 shared + 4 TFC-A)
--     2. BAT 2B (TFC-B) — 12 Lecture sessions (8 shared + 4 TFC-B)
--   Updates v1.10 (versionCode 11) release notes in public.app_releases.
-- Safe & idempotent on any live database (does not force update prompts).
-- ============================================================================

BEGIN;

-- 1. Upsert CBE BAT Year 2 programmes
INSERT INTO public.programs (stream, university, campus, course, course_name, year_level, stream_label, available_groups, is_active)
VALUES
    ('BAT 2A (TFC-A)', 'CBE', 'Dar es Salaam Campus', 'BAT', 'Bachelor in Accounting and Taxation', 2, 'BAT 2A (TFC - A)', ARRAY['ALL']::TEXT[], TRUE),
    ('BAT 2B (TFC-B)', 'CBE', 'Dar es Salaam Campus', 'BAT', 'Bachelor in Accounting and Taxation', 2, 'BAT 2B (TFC - B)', ARRAY['ALL']::TEXT[], TRUE)
ON CONFLICT (stream) DO UPDATE SET
    university = EXCLUDED.university,
    campus = EXCLUDED.campus,
    course = EXCLUDED.course,
    course_name = EXCLUDED.course_name,
    year_level = EXCLUDED.year_level,
    stream_label = EXCLUDED.stream_label,
    available_groups = EXCLUDED.available_groups,
    is_active = TRUE,
    updated_at = NOW();

-- 2. Replace timetable rows for BAT 2A (TFC-A) and BAT 2B (TFC-B)
DELETE FROM public.timetables WHERE stream IN ('BAT 2A (TFC-A)', 'BAT 2B (TFC-B)');

INSERT INTO public.timetables (stream, group_name, day_of_week, start_time, end_time, type, course_code, course_name, room, lecturer, color_hex)
VALUES
    -- BAT 2A (TFC-A) — 12 Lectures (module names only, no codes)
    ('BAT 2A (TFC-A)', 'ALL', 1, '07:00', '09:00', 'Lecture', '', 'Business Law and Ethics', 'NB3/2', 'MBATA USANTE', '#6C5CE7'),
    ('BAT 2A (TFC-A)', 'ALL', 1, '09:00', '11:00', 'Lecture', '', 'Indirect Tax Management', 'NB3/1', 'AMIR SHIMBO', '#00B894'),
    ('BAT 2A (TFC-A)', 'ALL', 1, '11:00', '13:00', 'Lecture', '', 'Advanced Information and Communication Technology', 'NB2/3', 'NURDIN MLELI', '#0984E3'),
    ('BAT 2A (TFC-A)', 'ALL', 2, '07:00', '09:00', 'Lecture', '', 'Business Law and Ethics', 'NB3/2', 'MBATA USANTE', '#6C5CE7'),
    ('BAT 2A (TFC-A)', 'ALL', 2, '11:00', '13:00', 'Lecture', '', 'Business Financial Reporting', 'TENT 2', 'AMOSI FRANCIS', '#E17055'),
    ('BAT 2A (TFC-A)', 'ALL', 3, '13:00', '15:00', 'Lecture', '', 'Business Finance', 'NB2/3', 'HAFIDHI SAID', '#00CEC9'),
    ('BAT 2A (TFC-A)', 'ALL', 3, '17:00', '19:00', 'Lecture', '', 'Business And Corporate Accounting', 'NB2/1', 'MARY MAKENE', '#FD79A8'),
    ('BAT 2A (TFC-A)', 'ALL', 4, '09:00', '11:00', 'Lecture', '', 'Business Finance', 'LME', 'HAFIDHI SAID', '#00CEC9'),
    ('BAT 2A (TFC-A)', 'ALL', 4, '11:00', '13:00', 'Lecture', '', 'Advanced Information and Communication Technology', 'NB2/3', 'NURDIN MLELI', '#0984E3'),
    ('BAT 2A (TFC-A)', 'ALL', 5, '09:00', '11:00', 'Lecture', '', 'Business And Corporate Accounting', 'BLOCK A', 'MARY MAKENE', '#FD79A8'),
    ('BAT 2A (TFC-A)', 'ALL', 6, '07:00', '09:00', 'Lecture', '', 'Business Financial Reporting', 'NB2/2', 'AMOSI FRANCIS', '#E17055'),
    ('BAT 2A (TFC-A)', 'ALL', 6, '09:00', '11:00', 'Lecture', '', 'Indirect Tax Management', 'BLOCK A', 'AMIR SHIMBO', '#00B894'),

    -- BAT 2B (TFC-B) — 12 Lectures (module names only, no codes)
    ('BAT 2B (TFC-B)', 'ALL', 1, '09:00', '11:00', 'Lecture', '', 'Indirect Tax Management', 'NB3/1', 'AMIR SHIMBO', '#00B894'),
    ('BAT 2B (TFC-B)', 'ALL', 1, '11:00', '13:00', 'Lecture', '', 'Advanced Information and Communication Technology', 'NB2/3', 'NURDIN MLELI', '#0984E3'),
    ('BAT 2B (TFC-B)', 'ALL', 1, '15:00', '17:00', 'Lecture', '', 'Business Finance', 'LMA', 'HAFIDHI SAID', '#00CEC9'),
    ('BAT 2B (TFC-B)', 'ALL', 2, '11:00', '13:00', 'Lecture', '', 'Business Financial Reporting', 'TENT 2', 'AMOSI FRANCIS', '#E17055'),
    ('BAT 2B (TFC-B)', 'ALL', 2, '13:00', '15:00', 'Lecture', '', 'Business Law and Ethics', 'B3-6', 'MBATA USANTE', '#6C5CE7'),
    ('BAT 2B (TFC-B)', 'ALL', 3, '17:00', '19:00', 'Lecture', '', 'Business And Corporate Accounting', 'NB2/1', 'MARY MAKENE', '#FD79A8'),
    ('BAT 2B (TFC-B)', 'ALL', 4, '11:00', '13:00', 'Lecture', '', 'Advanced Information and Communication Technology', 'NB2/3', 'NURDIN MLELI', '#0984E3'),
    ('BAT 2B (TFC-B)', 'ALL', 5, '09:00', '11:00', 'Lecture', '', 'Business And Corporate Accounting', 'BLOCK A', 'MARY MAKENE', '#FD79A8'),
    ('BAT 2B (TFC-B)', 'ALL', 5, '15:00', '17:00', 'Lecture', '', 'Business Finance', 'LMF', 'HAFIDHI SAID', '#00CEC9'),
    ('BAT 2B (TFC-B)', 'ALL', 6, '07:00', '09:00', 'Lecture', '', 'Business Financial Reporting', 'NB2/2', 'AMOSI FRANCIS', '#E17055'),
    ('BAT 2B (TFC-B)', 'ALL', 6, '09:00', '11:00', 'Lecture', '', 'Indirect Tax Management', 'BLOCK A', 'AMIR SHIMBO', '#00B894'),
    ('BAT 2B (TFC-B)', 'ALL', 6, '13:00', '15:00', 'Lecture', '', 'Business Law and Ethics', 'NB2/3', 'MBATA USANTE', '#6C5CE7');

-- 3. Upsert timetable versions for CBE streams
INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version, update_url)
VALUES
    ('BAT 2A (TFC-A)', 1, 'Added CBE Dar es Salaam Campus BAT Year 2 (TFC - A)', 1, 11, ''),
    ('BAT 2B (TFC-B)', 1, 'Added CBE Dar es Salaam Campus BAT Year 2 (TFC - B)', 1, 11, '')
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = EXCLUDED.change_summary,
    latest_app_version = GREATEST(public.timetable_versions.latest_app_version, 11),
    updated_at = NOW();

UPDATE public.timetable_versions
SET latest_app_version = GREATEST(latest_app_version, 11),
    updated_at = NOW();

-- 4. Update v1.10 (versionCode 11) changelog in public.app_releases
INSERT INTO public.app_releases (version_code, version_name, title, changes_summary, released_at, download_url)
VALUES (
    11,
    '1.10',
    'CBE Dar Campus, Water Institute, MUST & NIT HDBA II',
    'Added CBE Dar es Salaam Campus (Bachelor in Accounting and Taxation Year 2 — BAT 2A (TFC-A) & BAT 2B (TFC-B)), Water Institute (WQLT Year 2), MUST (Bachelor of Civil Engineering Year 2 with SML practical groups G1–G4), standalone NIT HDBA II STREAM A (227), and refreshed university selector cards with abbreviations & full names.',
    '25 Nov 2026',
    ''
)
ON CONFLICT (version_code) DO UPDATE SET
    version_name = EXCLUDED.version_name,
    title = EXCLUDED.title,
    changes_summary = EXCLUDED.changes_summary,
    released_at = EXCLUDED.released_at,
    download_url = COALESCE(NULLIF(EXCLUDED.download_url, ''), public.app_releases.download_url);

COMMIT;
