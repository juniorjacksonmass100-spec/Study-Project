-- ============================================================================
-- CBE (Dar es Salaam Campus) — BAT Year 1 Timetable Update (TFC-A & TFC-B)
-- Source: SARIS ACADEMIC TIMETABLE SEMESTER I - 2026/2027 - FIRST YEAR (PRINTED: 2026-12-02)
-- Safely replaces ONLY BAT 1A (TFC-A) (12 sessions) and BAT 1B (TFC-B) (10 sessions)
-- (22 total sessions), bumps timetable_versions for live auto-sync without an app update,
-- and preserves min_app_version, latest_app_version, update_url, and all other streams.
-- ============================================================================

BEGIN;

-- 1. Ensure both CBE BAT Year 1 streams exist and are active
INSERT INTO public.programs (stream, university, campus, course, course_name, year_level, stream_label, available_groups, is_active)
VALUES
    ('BAT 1A (TFC-A)', 'CBE', 'Dar es Salaam Campus', 'BAT', 'Bachelor in Accounting and Taxation', 1, 'TFC-A', ARRAY['ALL']::TEXT[], TRUE),
    ('BAT 1B (TFC-B)', 'CBE', 'Dar es Salaam Campus', 'BAT', 'Bachelor in Accounting and Taxation', 1, 'TFC-B', ARRAY['ALL']::TEXT[], TRUE)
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

-- 2. Remove old BAT 1A (TFC-A) and BAT 1B (TFC-B) sessions
DELETE FROM public.timetables
WHERE stream IN ('BAT 1A (TFC-A)', 'BAT 1B (TFC-B)');

-- 3. Insert the verified 22 sessions (12 for BAT 1A, 10 for BAT 1B)
INSERT INTO public.timetables (
    stream, group_name, day_of_week, start_time, end_time,
    type, course_code, course_name, room, lecturer, color_hex
)
VALUES
    -- BAT 1A (TFC-A) — 12 sessions
    ('BAT 1A (TFC-A)', 'ALL', 1, '11:00', '13:00', 'Lecture', '', 'Corporate Business Communication', 'TENT 2', 'PRISCA MAKULILO', '#6C5CE7'),
    ('BAT 1A (TFC-A)', 'ALL', 1, '15:00', '17:00', 'Lecture', '', 'Computer Applications and Information Literacy', 'NB2/3', 'NURDIN MLELI', '#0984E3'),
    ('BAT 1A (TFC-A)', 'ALL', 2, '11:00', '13:00', 'Lecture', '', 'Cost Accounting', 'B3-6', 'UPENDO ACKIM', '#00B894'),
    ('BAT 1A (TFC-A)', 'ALL', 3, '11:00', '13:00', 'Lecture', '', 'Business Economics', 'B3-6', 'BUSHIRI LILIAN', '#FD79A8'),
    ('BAT 1A (TFC-A)', 'ALL', 3, '13:00', '15:00', 'Lecture', '', 'Applied Business Mathematics', 'NB3/3', 'MFANO PETRO', '#00CEC9'),
    ('BAT 1A (TFC-A)', 'ALL', 3, '19:00', '21:00', 'Lecture', '', 'Financial Accounting', 'NB3/1', 'UPENDO ACKIM', '#E17055'),
    ('BAT 1A (TFC-A)', 'ALL', 4, '09:00', '11:00', 'Lecture', '', 'Business Economics', 'B3-5', 'BUSHIRI LILIAN', '#FD79A8'),
    ('BAT 1A (TFC-A)', 'ALL', 4, '13:00', '15:00', 'Lecture', '', 'Cost Accounting', 'BLOCK A', 'UPENDO ACKIM', '#00B894'),
    ('BAT 1A (TFC-A)', 'ALL', 4, '17:00', '19:00', 'Lecture', '', 'Computer Applications and Information Literacy', 'NB3/2', 'NURDIN MLELI', '#0984E3'),
    ('BAT 1A (TFC-A)', 'ALL', 5, '13:00', '15:00', 'Lecture', '', 'Applied Business Mathematics', 'NB3/3', 'MFANO PETRO', '#00CEC9'),
    ('BAT 1A (TFC-A)', 'ALL', 5, '17:00', '19:00', 'Lecture', '', 'Financial Accounting', 'NB3/3', 'UPENDO ACKIM', '#E17055'),
    ('BAT 1A (TFC-A)', 'ALL', 6, '17:00', '19:00', 'Lecture', '', 'Corporate Business Communication', 'TENT 2', 'PRISCA MAKULILO', '#6C5CE7'),

    -- BAT 1B (TFC-B) — 10 sessions (as printed)
    ('BAT 1B (TFC-B)', 'ALL', 1, '15:00', '17:00', 'Lecture', '', 'Computer Applications and Information Literacy', 'NB2/3', 'NURDIN MLELI', '#0984E3'),
    ('BAT 1B (TFC-B)', 'ALL', 2, '17:00', '19:00', 'Lecture', '', 'Financial Accounting', 'TENT 1', 'UPENDO ACKIM', '#E17055'),
    ('BAT 1B (TFC-B)', 'ALL', 3, '13:00', '15:00', 'Lecture', '', 'Applied Business Mathematics', 'NB3/3', 'MFANO PETRO', '#00CEC9'),
    ('BAT 1B (TFC-B)', 'ALL', 3, '17:00', '19:00', 'Lecture', '', 'Financial Accounting', 'NB3/3', 'UPENDO ACKIM', '#E17055'),
    ('BAT 1B (TFC-B)', 'ALL', 3, '19:00', '21:00', 'Lecture', '', 'Corporate Business Communication', 'TENT 3', 'ENOCK OJWANG', '#6C5CE7'),
    ('BAT 1B (TFC-B)', 'ALL', 4, '11:00', '13:00', 'Lecture', '', 'Business Economics', 'TENT 2', 'BUSHIRI LILIAN', '#FD79A8'),
    ('BAT 1B (TFC-B)', 'ALL', 4, '17:00', '19:00', 'Lecture', '', 'Computer Applications and Information Literacy', 'NB3/2', 'NURDIN MLELI', '#0984E3'),
    ('BAT 1B (TFC-B)', 'ALL', 5, '11:00', '13:00', 'Lecture', '', 'Business Economics', 'TENT 3', 'BUSHIRI LILIAN', '#FD79A8'),
    ('BAT 1B (TFC-B)', 'ALL', 5, '13:00', '15:00', 'Lecture', '', 'Applied Business Mathematics', 'NB3/3', 'MFANO PETRO', '#00CEC9'),
    ('BAT 1B (TFC-B)', 'ALL', 6, '13:00', '15:00', 'Lecture', '', 'Corporate Business Communication', 'TENT 1', 'ENOCK OJWANG', '#6C5CE7');

-- 4. Bump timetable_versions ONLY for BAT 1A (TFC-A) and BAT 1B (TFC-B)
--    Preserves min_app_version, latest_app_version, and update_url.
INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version, update_url)
SELECT
    v.stream,
    2,
    'CBE BAT Year 1 Semester I 2026/2027 Timetable Update',
    COALESCE((SELECT MAX(min_app_version) FROM public.timetable_versions), 20),
    COALESCE((SELECT MAX(latest_app_version) FROM public.timetable_versions), 23),
    COALESCE((SELECT NULLIF(MAX(update_url), '') FROM public.timetable_versions), '')
FROM (VALUES ('BAT 1A (TFC-A)'), ('BAT 1B (TFC-B)')) AS v(stream)
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = 'CBE BAT Year 1 Semester I 2026/2027 Timetable Update',
    updated_at = NOW();

COMMIT;
