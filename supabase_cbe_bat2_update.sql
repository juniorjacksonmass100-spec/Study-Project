-- ============================================================================
-- CBE (Dar es Salaam Campus) — BAT Year 2 Timetable Update (TFC-A & TFC-B)
-- Source: SARIS ACADEMIC TIMETABLE SEMESTER I - 2026/2027 (PRINTED: 2026-12-02)
-- Safely replaces ONLY BAT 2A (TFC-A) and BAT 2B (TFC-B) (24 total sessions),
-- bumps timetable_versions for live auto-sync without an app update, and
-- preserves min_app_version, latest_app_version, update_url, and all other streams.
-- ============================================================================

BEGIN;

-- 1. Ensure both CBE BAT Year 2 streams exist and are active
INSERT INTO public.programs (stream, university, campus, course, course_name, year_level, stream_label, available_groups, is_active)
VALUES
    ('BAT 2A (TFC-A)', 'CBE', 'Dar es Salaam Campus', 'BAT', 'Bachelor in Accounting and Taxation', 2, 'TFC-A', ARRAY['ALL']::TEXT[], TRUE),
    ('BAT 2B (TFC-B)', 'CBE', 'Dar es Salaam Campus', 'BAT', 'Bachelor in Accounting and Taxation', 2, 'TFC-B', ARRAY['ALL']::TEXT[], TRUE)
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

-- 2. Remove old BAT 2A (TFC-A) and BAT 2B (TFC-B) sessions
DELETE FROM public.timetables
WHERE stream IN ('BAT 2A (TFC-A)', 'BAT 2B (TFC-B)');

-- 3. Insert the verified 24 sessions (12 for BAT 2A, 12 for BAT 2B)
INSERT INTO public.timetables (
    stream, group_name, day_of_week, start_time, end_time,
    type, course_code, course_name, room, lecturer, color_hex
)
VALUES
    -- BAT 2A (TFC-A) — 12 sessions
    ('BAT 2A (TFC-A)', 'ALL', 1, '07:00', '09:00', 'Lecture', '', 'Business Law and Ethics', 'NB3/2', 'MBATA USANTE', '#6C5CE7'),
    ('BAT 2A (TFC-A)', 'ALL', 1, '09:00', '11:00', 'Lecture', '', 'Indirect Tax Management', 'NB3/1', 'DEOGRATIAS DAFI', '#00B894'),
    ('BAT 2A (TFC-A)', 'ALL', 1, '11:00', '13:00', 'Lecture', '', 'Advanced Information and Communication Technology', 'NB2/3', 'NURDIN MLELI', '#0984E3'),
    ('BAT 2A (TFC-A)', 'ALL', 2, '07:00', '09:00', 'Lecture', '', 'Business Law and Ethics', 'NB3/2', 'MBATA USANTE', '#6C5CE7'),
    ('BAT 2A (TFC-A)', 'ALL', 2, '11:00', '13:00', 'Lecture', '', 'Business Financial Reporting', 'TENT 2', 'AMOSI FRANCIS', '#FD79A8'),
    ('BAT 2A (TFC-A)', 'ALL', 3, '13:00', '15:00', 'Lecture', '', 'Business Finance', 'NB2/3', 'HAFIDHI SAID', '#00CEC9'),
    ('BAT 2A (TFC-A)', 'ALL', 3, '17:00', '19:00', 'Lecture', '', 'Business And Corporate Accounting', 'NB2/1', 'MARY MAKENE', '#E17055'),
    ('BAT 2A (TFC-A)', 'ALL', 4, '09:00', '11:00', 'Lecture', '', 'Business Finance', 'LME', 'HAFIDHI SAID', '#00CEC9'),
    ('BAT 2A (TFC-A)', 'ALL', 4, '11:00', '13:00', 'Lecture', '', 'Advanced Information and Communication Technology', 'NB2/3', 'NURDIN MLELI', '#0984E3'),
    ('BAT 2A (TFC-A)', 'ALL', 5, '09:00', '11:00', 'Lecture', '', 'Business And Corporate Accounting', 'BLOCK A', 'MARY MAKENE', '#E17055'),
    ('BAT 2A (TFC-A)', 'ALL', 6, '07:00', '09:00', 'Lecture', '', 'Business Financial Reporting', 'NB2/2', 'AMOSI FRANCIS', '#FD79A8'),
    ('BAT 2A (TFC-A)', 'ALL', 6, '15:00', '17:00', 'Lecture', '', 'Indirect Tax Management', 'TENT 3', 'DEOGRATIAS DAFI', '#00B894'),

    -- BAT 2B (TFC-B) — 12 sessions
    ('BAT 2B (TFC-B)', 'ALL', 1, '11:00', '13:00', 'Lecture', '', 'Advanced Information and Communication Technology', 'NB2/3', 'NURDIN MLELI', '#0984E3'),
    ('BAT 2B (TFC-B)', 'ALL', 1, '15:00', '17:00', 'Lecture', '', 'Business Finance', 'LMA', 'HAFIDHI SAID', '#00CEC9'),
    ('BAT 2B (TFC-B)', 'ALL', 2, '07:00', '09:00', 'Lecture', '', 'Indirect Tax Management', 'B3-5', 'DEOGRATIAS DAFI', '#00B894'),
    ('BAT 2B (TFC-B)', 'ALL', 2, '11:00', '13:00', 'Lecture', '', 'Business Financial Reporting', 'TENT 2', 'AMOSI FRANCIS', '#E17055'),
    ('BAT 2B (TFC-B)', 'ALL', 2, '13:00', '15:00', 'Lecture', '', 'Business Law and Ethics', 'B3-6', 'MBATA USANTE', '#6C5CE7'),
    ('BAT 2B (TFC-B)', 'ALL', 3, '17:00', '19:00', 'Lecture', '', 'Business And Corporate Accounting', 'NB2/1', 'MARY MAKENE', '#FD79A8'),
    ('BAT 2B (TFC-B)', 'ALL', 4, '09:00', '11:00', 'Lecture', '', 'Indirect Tax Management', 'TENT 1', 'DEOGRATIAS DAFI', '#00B894'),
    ('BAT 2B (TFC-B)', 'ALL', 4, '11:00', '13:00', 'Lecture', '', 'Advanced Information and Communication Technology', 'NB2/3', 'NURDIN MLELI', '#0984E3'),
    ('BAT 2B (TFC-B)', 'ALL', 5, '09:00', '11:00', 'Lecture', '', 'Business And Corporate Accounting', 'BLOCK A', 'MARY MAKENE', '#FD79A8'),
    ('BAT 2B (TFC-B)', 'ALL', 5, '15:00', '17:00', 'Lecture', '', 'Business Finance', 'LMF', 'HAFIDHI SAID', '#00CEC9'),
    ('BAT 2B (TFC-B)', 'ALL', 6, '07:00', '09:00', 'Lecture', '', 'Business Financial Reporting', 'NB2/2', 'AMOSI FRANCIS', '#E17055'),
    ('BAT 2B (TFC-B)', 'ALL', 6, '13:00', '15:00', 'Lecture', '', 'Business Law and Ethics', 'NB2/3', 'MBATA USANTE', '#6C5CE7');

-- 4. Bump timetable_versions ONLY for BAT 2A (TFC-A) and BAT 2B (TFC-B)
--    Preserves min_app_version, latest_app_version, and update_url.
INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version, update_url)
SELECT
    v.stream,
    2,
    'CBE BAT Year 2 Semester I 2026/2027 Timetable Update',
    COALESCE((SELECT MAX(min_app_version) FROM public.timetable_versions), 20),
    COALESCE((SELECT MAX(latest_app_version) FROM public.timetable_versions), 23),
    COALESCE((SELECT NULLIF(MAX(update_url), '') FROM public.timetable_versions), '')
FROM (VALUES ('BAT 2A (TFC-A)'), ('BAT 2B (TFC-B)')) AS v(stream)
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = 'CBE BAT Year 2 Semester I 2026/2027 Timetable Update',
    updated_at = NOW();

COMMIT;
