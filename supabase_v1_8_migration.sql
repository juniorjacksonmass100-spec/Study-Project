-- ============================================================================
-- Timetable Reminder v1.8 Non-Destructive Upgrade (DMI BMME 2 + DIT Stream A/B)
-- 1) Replaces DMI BMME 2 with the updated 15-session timetable & bumps version.
-- 2) Splits DIT CE Year 2 into 'CE 2A' (Stream A / BENG25CE-1, 12 sessions) and
--    'CE 2B' (Stream B, 11 existing sessions), migrating existing 'CE 2' users
--    to 'CE 2B' without losing their profiles, routines, or news.
-- Safe to run on top of v1.5, v1.6, or v1.7.
-- ============================================================================

-- 1. Upsert DIT Stream A (CE 2A) & Stream B (CE 2B), and deactivate legacy 'CE 2'
INSERT INTO public.programs (stream, university, campus, course, course_name, year_level, stream_label, available_groups, is_active)
VALUES
    ('CE 2A', 'DIT', 'Main Campus', 'CE', 'Civil Engineering', 2, 'Stream A (BENG25CE-1)', ARRAY['ALL']::TEXT[], TRUE),
    ('CE 2B', 'DIT', 'Main Campus', 'CE', 'Civil Engineering', 2, 'Stream B', ARRAY['ALL']::TEXT[], TRUE)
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

UPDATE public.programs
SET is_active = FALSE, updated_at = NOW()
WHERE stream = 'CE 2';

-- 2. Seamlessly migrate existing DIT Stream B users from 'CE 2' to 'CE 2B'
UPDATE public.profiles
SET stream = 'CE 2B', updated_at = NOW()
WHERE stream = 'CE 2';

-- 3. Replace only DMI (BMME 2) & DIT (CE 2, CE 2A, CE 2B) timetable rows
DELETE FROM public.timetables WHERE stream IN ('BMME 2', 'CE 2', 'CE 2A', 'CE 2B');

INSERT INTO public.timetables (stream, group_name, day_of_week, start_time, end_time, type, course_code, course_name, room, lecturer, color_hex)
VALUES
    ('BMME 2', 'ALL', 1, '07:00', '09:00', 'Lecture', 'MMU 07323', 'Maintenance of Marine Auxiliary Machinery', 'NIC-CLASS 610', 'ENG. FREDRICK SAMSON', '#FD79A8'),
    ('BMME 2', 'ALL', 1, '09:00', '12:00', 'Workshop Practical', 'MMU 07323', 'Maintenance of Marine Auxiliary Machinery', 'TBA', 'ENG. FREDRICK SAMSON', '#FD79A8'),
    ('BMME 2', 'ALL', 1, '14:00', '15:00', 'Tutorial', 'MMU 07317', 'Engine room Watchkeeping', 'NIC-CLASS 610', 'C/Eng. Deism Mlay', '#E17055'),
    ('BMME 2', 'ALL', 2, '07:00', '09:00', 'Lecture', 'MMU 07321', 'Development Studies', 'NIC-CLASS 315', 'DR. PETER SAMWEL SEMIONO', '#A29BFE'),
    ('BMME 2', 'ALL', 2, '09:00', '10:00', 'Tutorial', 'MMU 07320', 'Statics Mechanics', 'NIC-CLASS 315', 'Eng. Omary Salehe', '#0984E3'),
    ('BMME 2', 'ALL', 2, '10:00', '12:00', 'Lecture', 'MMU 07320', 'Statics Mechanics', 'NIC-CLASS 315', 'Eng. Omary Salehe', '#0984E3'),
    ('BMME 2', 'ALL', 3, '14:00', '16:00', 'Practical', 'MMU 07320', 'Statics Mechanics', 'NIC-CLASS 404', 'Eng. Omary Salehe', '#0984E3'),
    ('BMME 2', 'ALL', 3, '16:00', '18:00', 'Lecture', 'MMU 07317', 'Engine room Watchkeeping', 'NIC-CLASS 407', 'C/Eng. Deism Mlay', '#E17055'),
    ('BMME 2', 'ALL', 3, '18:00', '21:00', 'Lecture', 'MMU 07318', 'Solid Mechanics', 'NIC-CLASS 407', 'Eng. Omary Salehe', '#6C5CE7'),
    ('BMME 2', 'ALL', 4, '09:00', '10:00', 'Tutorial', 'MMU 07321', 'Development Studies', 'NIC-CLASS 610', 'DR. PETER SAMWEL SEMIONO', '#A29BFE'),
    ('BMME 2', 'ALL', 4, '11:00', '12:00', 'Tutorial', 'MMU 07316', 'Maritime English', 'NIC-CLASS 315', 'Mr. Elinathan Blasius', '#00B894'),
    ('BMME 2', 'ALL', 5, '13:00', '15:00', 'Lecture', 'MMU 07322', 'Fluid Mechanics', 'NIC-CLASS 404', 'Eng. Renatus Kanyambo', '#00CEC9'),
    ('BMME 2', 'ALL', 5, '17:00', '19:00', 'Practical', 'MMU 07322', 'Fluid Mechanics', 'NIC-CLASS 610', 'Eng. Renatus Kanyambo', '#00CEC9'),
    ('BMME 2', 'ALL', 5, '19:00', '21:00', 'Lecture', 'MMU 07316', 'Maritime English', 'NIC-CLASS 315', 'Mr. Elinathan Blasius', '#00B894'),
    ('BMME 2', 'ALL', 6, '10:00', '11:00', 'Tutorial', 'MMU 07318', 'Solid Mechanics', 'HALL5', 'Eng. Omary Salehe', '#6C5CE7'),
    ('CE 2A', 'ALL', 1, '11:00', '13:00', 'Lecture', 'CEU 07316', 'Measurement of Building and Civil Works', 'A7', 'Ndibalema Adventina, Swila', '#FDCB6E'),
    ('CE 2A', 'ALL', 1, '13:00', '15:00', 'Lecture', 'CEU 07312', 'Building Construction and Services', 'A8', 'George Masanja', '#00B894'),
    ('CE 2A', 'ALL', 2, '07:00', '09:00', 'Lecture', 'CEU 07314', 'Land Surveying', 'RG4', 'Lameck Mkoy', '#00CEC9'),
    ('CE 2A', 'ALL', 2, '10:00', '13:00', 'Lecture', 'COU 07313', 'Computer Programming', 'Rafic- F3-19 (Smart classroom)', 'Angela Gasper Mangalu', '#0984E3'),
    ('CE 2A', 'ALL', 3, '08:00', '11:00', 'Lecture', 'CEU 07312', 'Building Construction and Services', 'TT9-1', 'George Masanja', '#00B894'),
    ('CE 2A', 'ALL', 3, '12:00', '14:00', 'Lecture', 'CEU 07311', 'Material Sciences & Engineering for Civil Engineers', 'TT10-1', 'Dr. Blasius Ngayakamo', '#6C5CE7'),
    ('CE 2A', 'ALL', 3, '16:00', '18:00', 'Lecture', 'COU 07313', 'Computer Programming', 'Rafic- F3-10 (Multimedia lab)', 'Angela Gasper Mangalu', '#0984E3'),
    ('CE 2A', 'ALL', 4, '07:00', '10:00', 'Lecture', 'CEU 07313', 'Engineering Geology', 'TT10-1', 'Judica', '#E17055'),
    ('CE 2A', 'ALL', 4, '10:00', '12:00', 'Lecture', 'CEU 07311', 'Material Sciences & Engineering for Civil Engineers', 'CEITT3-C7', 'Dr. Blasius Ngayakamo', '#6C5CE7'),
    ('CE 2A', 'ALL', 4, '12:00', '14:00', 'Lecture', 'CEU 07315', 'Strength of Materials', 'B11', 'Dr. P. Mzava', '#E84393'),
    ('CE 2A', 'ALL', 5, '07:00', '09:00', 'Lecture', 'CEU 07314', 'Land Surveying', 'TT10-1', 'Lameck Mkoy', '#00CEC9'),
    ('CE 2A', 'ALL', 5, '10:00', '13:00', 'Lecture', 'GSU 07314', 'Calculus', 'W15-4', 'Nzobo R.', '#A29BFE'),
    ('CE 2B', 'ALL', 1, '14:00', '16:00', 'Lecture', 'CE-MAT', 'Material Science', 'TBA', 'TBA', '#0984E3'),
    ('CE 2B', 'ALL', 1, '16:00', '18:00', 'Lecture', 'CE-SUR', 'Land Survey', 'TBA', 'TBA', '#00B894'),
    ('CE 2B', 'ALL', 2, '14:00', '16:00', 'Lecture', 'CE-PRG', 'Computer Programming', 'TBA', 'TBA', '#6C5CE7'),
    ('CE 2B', 'ALL', 2, '16:00', '18:00', 'Lecture', 'CE-BLD', 'Building Construction', 'TBA', 'TBA', '#E17055'),
    ('CE 2B', 'ALL', 2, '18:00', '20:00', 'Lecture', 'CE-SUR', 'Land Survey', 'TBA', 'TBA', '#00B894'),
    ('CE 2B', 'ALL', 3, '14:00', '16:00', 'Lecture', 'CE-CAL', 'Calculus', 'TBA', 'TBA', '#A29BFE'),
    ('CE 2B', 'ALL', 3, '16:00', '18:00', 'Lecture', 'CE-STR', 'Strength of Material', 'TBA', 'TBA', '#FD79A8'),
    ('CE 2B', 'ALL', 3, '18:00', '20:00', 'Lecture', 'CE-MEA', 'Measurement', 'TBA', 'TBA', '#00CEC9'),
    ('CE 2B', 'ALL', 4, '14:00', '16:00', 'Lecture', 'CE-BLD', 'Building Construction', 'TBA', 'TBA', '#E17055'),
    ('CE 2B', 'ALL', 4, '16:00', '18:00', 'Lecture', 'CE-MAT', 'Material Science', 'TBA', 'TBA', '#0984E3'),
    ('CE 2B', 'ALL', 4, '18:00', '20:00', 'Lecture', 'CE-MEA', 'Measurement', 'TBA', 'TBA', '#00CEC9');

-- 4. Bump BMME 2 version (pushes new 15-session schedule live to DMI users) and register
--    CE 2A / CE 2B without raising latest_app_version (prevents update prompt loops)
INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version, update_url)
VALUES
    ('BMME 2', 2, 'Updated DMI BMME 2 Timetable (15 sessions incl. Development Studies)', 1, (SELECT COALESCE(MAX(latest_app_version), 6) FROM public.timetable_versions), ''),
    ('CE 2A', 1, 'Added DIT CE Year 2 Stream A (BENG25CE-1)', 1, (SELECT COALESCE(MAX(latest_app_version), 6) FROM public.timetable_versions), ''),
    ('CE 2B', 2, 'Updated DIT CE Year 2 Stream B', 1, (SELECT COALESCE(MAX(latest_app_version), 6) FROM public.timetable_versions), '')
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = EXCLUDED.change_summary,
    updated_at = NOW();
