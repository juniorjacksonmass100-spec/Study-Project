-- ============================================================================
-- UDSM BCom Finance 2 Live Cloud Timetable Update (ALL Stream)
-- Replaces old BCom Finance 2 entries with the verified 9 Semester 1 lectures
-- and bumps timetable_versions for 'BCom Finance 2' so existing users auto-sync.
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
    'BCom Finance 2',
    'UDSM',
    'UDBS / Mlimani Campus',
    'BCom Finance',
    'Bachelor of Commerce in Finance',
    2,
    'BCom Finance 2',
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
WHERE stream = 'BCom Finance 2'
  AND group_name <> 'ALL';

DELETE FROM public.timetables
WHERE stream = 'BCom Finance 2';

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
    ('BCom Finance 2', 'ALL', 1, '10:00', '11:55', 'Lecture', 'IM 200', 'Quantitative Methods for Business Decisions', 'YOMBO 4', '', '#6C5CE7'),
    ('BCom Finance 2', 'ALL', 1, '13:00', '14:55', 'Lecture', 'FN 211 (Optional)', 'Financial Markets', 'BTN C124 & 520', '', '#00B894'),
    ('BCom Finance 2', 'ALL', 1, '16:00', '17:55', 'Lecture', 'FN 201', 'Introduction to Financial Services', 'NKRUMAH HALL', '', '#0984E3'),
    ('BCom Finance 2', 'ALL', 2, '12:00', '13:55', 'Lecture', 'FN 210 (Optional)', 'FN 210', 'B2-2', '', '#A29BFE'),
    ('BCom Finance 2', 'ALL', 4, '07:00', '08:55', 'Lecture', 'HR 200 (Optional)', 'Organization Behaviour', 'NKRUMAH HALL', '', '#74B9FF'),
    ('BCom Finance 2', 'ALL', 4, '11:00', '12:55', 'Lecture', 'FN 200', 'Principles of Finance', 'THEATRE 1', '', '#E17055'),
    ('BCom Finance 2', 'ALL', 4, '13:00', '14:55', 'Lecture', 'AC 201 (Optional)', 'Intermediate Accounting', 'YOMBO 2', '', '#00CEC9'),
    ('BCom Finance 2', 'ALL', 5, '16:00', '17:55', 'Lecture', 'AC 200B', 'Management Accounting I', 'NKRUMAH HALL', '', '#FD79A8'),
    ('BCom Finance 2', 'ALL', 5, '18:00', '19:55', 'Lecture', 'FN 208 (Optional)', 'FN 208', 'YOMBO 1', '', '#E84393');

INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version, update_url)
VALUES (
    'BCom Finance 2',
    2,
    'Updated UDSM BCom Finance 2 Semester 1 timetable',
    COALESCE((SELECT MAX(min_app_version) FROM public.timetable_versions), 20),
    COALESCE((SELECT MAX(latest_app_version) FROM public.timetable_versions), 23),
    COALESCE((SELECT NULLIF(MAX(update_url), '') FROM public.timetable_versions), 'https://play.google.com/store/apps/details?id=com.timetable.reminder')
)
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = 'Updated UDSM BCom Finance 2 Semester 1 timetable',
    updated_at = NOW();

COMMIT;
