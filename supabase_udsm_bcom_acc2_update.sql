-- ============================================================================
-- UDSM BCom Accounting 2 Live Cloud Timetable Update (ALL Stream)
-- Replaces old Tutorial 1..4 & ALL entries with the verified 12 ALL sessions
-- and bumps timetable_versions for 'BCom Accounting 2' so existing users auto-sync.
-- ============================================================================

BEGIN;

INSERT INTO public.programs (
    stream,
    university,
    campus,
    course,
    course_name,
    year_level,
    stream_label,
    available_groups,
    is_active
)
VALUES (
    'BCom Accounting 2',
    'UDSM',
    'UDBS / Mlimani Campus',
    'BCom Accounting',
    'Bachelor of Commerce in Accounting',
    2,
    'BCom Accounting 2',
    ARRAY['ALL']::TEXT[],
    TRUE
)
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

UPDATE public.profiles
SET group_name = 'ALL',
    updated_at = NOW()
WHERE stream = 'BCom Accounting 2'
  AND group_name <> 'ALL';

DELETE FROM public.timetables
WHERE stream = 'BCom Accounting 2';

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
    ('BCom Accounting 2', 'ALL', 1, '17:00', '17:55', 'Seminar', 'AC 200', 'Managerial Accounting', 'ALRB', '', '#FD79A8'),
    ('BCom Accounting 2', 'ALL', 2, '11:00', '12:55', 'Lecture', 'EC 219', 'Econometrics', 'YOMBO 5', '', '#0984E3'),
    ('BCom Accounting 2', 'ALL', 3, '10:00', '10:55', 'Seminar', 'AC 204', 'Accounting Theory', 'ALRB', '', '#6C5CE7'),
    ('BCom Accounting 2', 'ALL', 3, '11:00', '11:55', 'Seminar', 'EC 219', 'Econometrics', 'SR5', '', '#0984E3'),
    ('BCom Accounting 2', 'ALL', 3, '16:00', '17:55', 'Seminar', 'AC 201', 'Intermediate Accounting', 'ALRA', '', '#00CEC9'),
    ('BCom Accounting 2', 'ALL', 3, '18:00', '19:55', 'Lecture', 'HR 200', 'Organization Behaviour', 'THEATRE 2', '', '#00B894'),
    ('BCom Accounting 2', 'ALL', 4, '12:00', '14:00', 'Lecture', 'AC 201', 'Intermediate Accounting', 'YOMBO 2', '', '#00CEC9'),
    ('BCom Accounting 2', 'ALL', 4, '18:00', '18:55', 'Seminar', 'HR 200', 'Organization Behaviour', 'HEALTH LR1', '', '#00B894'),
    ('BCom Accounting 2', 'ALL', 5, '07:00', '08:55', 'Lecture', 'AC 204', 'Accounting Theory', 'NKRUMAH HALL', '', '#6C5CE7'),
    ('BCom Accounting 2', 'ALL', 5, '09:00', '10:55', 'Lecture', 'AC 202', 'AC 202', 'THEATRE 2', '', '#E17055'),
    ('BCom Accounting 2', 'ALL', 5, '16:00', '16:55', 'Seminar', 'AC 202', 'AC 202', 'ALRD', '', '#E17055'),
    ('BCom Accounting 2', 'ALL', 5, '17:00', '18:55', 'Lecture', 'AC 200', 'Managerial Accounting', 'THEATRE 2', '', '#FD79A8');

INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version, update_url)
VALUES (
    'BCom Accounting 2',
    2,
    'Updated UDSM BCom Accounting 2 Semester 1 timetable',
    COALESCE((SELECT MAX(min_app_version) FROM public.timetable_versions), 20),
    COALESCE((SELECT MAX(latest_app_version) FROM public.timetable_versions), 23),
    COALESCE((SELECT NULLIF(MAX(update_url), '') FROM public.timetable_versions), 'https://play.google.com/store/apps/details?id=com.timetable.reminder')
)
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = 'Updated UDSM BCom Accounting 2 Semester 1 timetable',
    updated_at = NOW();

COMMIT;
