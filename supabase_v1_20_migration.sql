-- ============================================================================
-- Timetable Reminder — KIUT (Kampala International University in Tanzania)
-- Adds BIT Year 1 (BIT 1.1) — Main Campus (12 sessions: Mo–Fr)
-- Safe & idempotent on any live database (no app versionCode bump needed).
-- ============================================================================

BEGIN;

-- 1. Upsert KIUT BIT 1.1 programme
INSERT INTO public.programs (stream, university, campus, course, course_name, year_level, stream_label, available_groups, is_active)
VALUES
    ('BIT 1.1', 'KIUT', 'Main Campus', 'BIT', 'Bachelor of Information Technology', 1, 'BIT 1.1', ARRAY['ALL']::TEXT[], TRUE)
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

-- 2. Replace timetable rows for BIT 1.1
DELETE FROM public.timetables WHERE stream = 'BIT 1.1';

INSERT INTO public.timetables (stream, group_name, day_of_week, start_time, end_time, type, course_code, course_name, room, lecturer, color_hex)
VALUES
    ('BIT 1.1', 'ALL', 1, '08:00', '10:00', 'Lecture', 'MA1101', 'MA1101', 'H11', 'Mr. Ochwoto', '#0984E3'),
    ('BIT 1.1', 'ALL', 1, '13:15', '14:15', 'Tutorial', 'UCC 1101', 'UCC 1101', 'H08', 'Mr. Issa', '#E17055'),
    ('BIT 1.1', 'ALL', 2, '09:00', '10:00', 'Tutorial', 'MA1101', 'MA1101', 'H11', 'Mr. Ochwoto', '#0984E3'),
    ('BIT 1.1', 'ALL', 2, '10:15', '12:15', 'Lecture', 'CS1101', 'CS1101', 'H11', 'Mr. Evans', '#6C5CE7'),
    ('BIT 1.1', 'ALL', 2, '13:15', '16:15', 'Practical Lab', 'CS 1206', 'CS 1206', 'CL 2', 'Mr. Seth', '#00B894'),
    ('BIT 1.1', 'ALL', 3, '10:15', '12:15', 'Lecture', 'UCC 1101', 'UCC 1101', 'H08', 'Mr. Issa', '#E17055'),
    ('BIT 1.1', 'ALL', 3, '13:15', '15:15', 'Lecture', 'CS 1103', 'CS 1103', 'H11', 'Mr. Rodgers', '#A29BFE'),
    ('BIT 1.1', 'ALL', 3, '15:15', '16:15', 'Tutorial', 'DVS 2105', 'DVS 2105', 'H11', 'Mr. Mnyenye', '#FD79A8'),
    ('BIT 1.1', 'ALL', 4, '08:00', '10:00', 'Lecture', 'CS 1206', 'CS 1206', 'H11', 'Mr. Seth', '#00B894'),
    ('BIT 1.1', 'ALL', 4, '13:15', '16:15', 'Practical Lab', 'CS 1103', 'CS 1103', 'CL 4', 'Mr. Rodgers', '#A29BFE'),
    ('BIT 1.1', 'ALL', 5, '08:00', '10:00', 'Lecture', 'DVS 2105', 'DVS 2105', 'H11', 'Mr. Mnyenye', '#FD79A8'),
    ('BIT 1.1', 'ALL', 5, '13:15', '16:15', 'Practical Lab', 'CS1101', 'CS1101', 'CL 5', 'Mr. Evans', '#6C5CE7');

-- 3. Upsert timetable version (live sync without requiring an app update)
INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version)
VALUES ('BIT 1.1', 1, 'Added KIUT Main Campus BIT Year 1 (BIT 1.1)', 1, 16)
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = EXCLUDED.change_summary,
    updated_at = NOW();

-- 4. Instant news & notification to all users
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
    'kiut_bit_1_1_launch_notice',
    'KIUT BIT Year 1 Timetable Now Live! 🎓',
    'Kampala International University in Tanzania (KIUT — Main Campus) Bachelor of Information Technology Year 1 (BIT 1.1) timetable is now available in the app! Switch or select KIUT anytime from Course Selection.',
    'NORMAL',
    'ALL',
    'ALL',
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
