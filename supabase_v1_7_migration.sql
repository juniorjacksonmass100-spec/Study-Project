-- ============================================================================
-- Timetable Reminder v1.7 Non-Destructive Schema Upgrade & UDOM Seed
-- Adds UDOM (The University of Dodoma - College of Earth Sciences and Engineering)
-- Programmes: ME2 (14 sessions), MPE2 (15 sessions), PE2 (14 sessions) = 43 sessions.
-- Safe to run on top of v1.5 or v1.6 database (preserves all users, routines,
-- news, and all existing IFM, DIT, DMI, SFUCHAS & NIT data).
-- ============================================================================

-- 1. Ensure schema columns, tables, RLS policies & Realtime publication exist (idempotent)
ALTER TABLE public.profiles
    ADD COLUMN IF NOT EXISTS university TEXT NOT NULL DEFAULT 'IFM',
    ADD COLUMN IF NOT EXISTS campus TEXT NOT NULL DEFAULT 'Main Campus',
    ADD COLUMN IF NOT EXISTS course TEXT NOT NULL DEFAULT 'BEF',
    ADD COLUMN IF NOT EXISTS year_level INT NOT NULL DEFAULT 2,
    ADD COLUMN IF NOT EXISTS phone_number TEXT NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS terms_accepted_at_millis BIGINT NOT NULL DEFAULT 0;

-- 2. Upsert UDOM Programmes (ME2, MPE2, PE2 - Year 2)
INSERT INTO public.programs (stream, university, campus, course, course_name, year_level, stream_label, available_groups, is_active)
VALUES
    ('ME2', 'UDOM', 'College of Earth Sciences and Engineering', 'ME', 'Mining Engineering', 2, 'Year 2', ARRAY['ALL']::TEXT[], TRUE),
    ('MPE2', 'UDOM', 'College of Earth Sciences and Engineering', 'MPE', 'Mineral Processing Engineering', 2, 'Year 2', ARRAY['ALL']::TEXT[], TRUE),
    ('PE2', 'UDOM', 'College of Earth Sciences and Engineering', 'PE', 'Petroleum Engineering', 2, 'Year 2', ARRAY['ALL']::TEXT[], TRUE)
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

-- 3. Replace only UDOM Year 2 sessions cleanly (leaves all IFM/DIT/DMI/SFUCHAS/NIT rows untouched)
DELETE FROM public.timetables WHERE stream IN ('ME2', 'MPE2', 'PE2');

INSERT INTO public.timetables (stream, group_name, day_of_week, start_time, end_time, type, course_code, course_name, room, lecturer, color_hex)
VALUES
    ('ME2', 'ALL', 1, '12:30', '13:30', 'Tutorial', 'MP 217', 'Mineral Processing Engineering I', 'COESE_LR2', 'Mr. Jeremiah Mosingo', '#00CEC9'),
    ('ME2', 'ALL', 1, '14:30', '17:30', 'Theory', 'MT 2112/ MN 213', 'Engineering Mathematics III', 'COESE_LR6', 'Mr. Alberto Mathias', '#6C5CE7'),
    ('ME2', 'ALL', 1, '17:30', '20:30', 'Theory', 'MN 215', 'Mechanics of Materials I', 'LRA 020', 'Dr. Victor Masawe', '#FDCB6E'),
    ('ME2', 'ALL', 2, '10:30', '11:30', 'Tutorial', 'AG 3104', 'Hydrogeology', 'LRA 019', 'Dr. Diwakar Mishra', '#A29BFE'),
    ('ME2', 'ALL', 2, '12:30', '14:30', 'Tutorial', 'MN 216', 'Mine Surveying', 'LRA 008', 'Mr. Joseph Abraham', '#00B894'),
    ('ME2', 'ALL', 2, '17:30', '18:30', 'Tutorial', 'AG 3103', 'Metallic Mineral Deposits', 'LRA 018', 'Mr. Godson Godfray', '#FDCB6E'),
    ('ME2', 'ALL', 2, '18:30', '20:30', 'Tutorial', 'MP 215/ MP 211', 'Fluid Mechanics', 'LRA 101', 'Mr. Daniel Kadaso', '#0984E3'),
    ('ME2', 'ALL', 3, '11:30', '14:30', 'Theory', 'MP 215/ MP 211', 'Fluid Mechanics', 'COESE_LR6', 'Prof. Justin Ntalikwa, Mr. Daniel Kadaso', '#0984E3'),
    ('ME2', 'ALL', 3, '15:30', '18:30', 'Theory', 'MP 217', 'Mineral Processing Engineering I', 'LRA 008', 'Mr. Jeremiah Mosingo', '#00CEC9'),
    ('ME2', 'ALL', 4, '11:30', '12:30', 'Tutorial', 'MN 215', 'Mechanics of Materials I', 'LRA 018', 'Dr. Victor Masawe', '#FDCB6E'),
    ('ME2', 'ALL', 4, '12:30', '15:30', 'Theory', 'AG 3104', 'Hydrogeology', 'COESE_LR2', 'Dr. Diwakar Mishra', '#A29BFE'),
    ('ME2', 'ALL', 4, '15:30', '17:30', 'Tutorial', 'MT 2112/ MN 213', 'Engineering Mathematics III', 'FL2 (CIVE)', 'Mr. Alberto Mathias', '#6C5CE7'),
    ('ME2', 'ALL', 5, '07:30', '10:30', 'Theory', 'AG 3103', 'Metallic Mineral Deposits', 'LRA 019', 'Mr. Godson Godfray', '#FDCB6E'),
    ('ME2', 'ALL', 5, '17:00', '20:00', 'Theory', 'MN 216', 'Mine Surveying', 'LRA 103', 'Mr. Joseph Abraham', '#00B894'),
    ('MPE2', 'ALL', 1, '12:30', '13:30', 'Tutorial', 'MP 217', 'Mineral Processing Engineering I', 'COESE_LR2', 'Mr. Jeremiah Mosingo', '#00CEC9'),
    ('MPE2', 'ALL', 1, '14:30', '17:30', 'Theory', 'MT 2112/ MN 213', 'Engineering Mathematics III', 'COESE_LR6', 'Mr. Alberto Mathias', '#6C5CE7'),
    ('MPE2', 'ALL', 1, '17:30', '20:30', 'Theory', 'MN 215', 'Mechanics of Materials I', 'LRA 020', 'Dr. Victor Masawe', '#FDCB6E'),
    ('MPE2', 'ALL', 2, '07:30', '10:30', 'Theory', 'AG 3101', 'Industrial Minerals and Rocks', 'LRA 020', 'Prof. J Seetharamaiah', '#E17055'),
    ('MPE2', 'ALL', 2, '11:30', '12:30', 'Tutorial', 'MP 226', 'Froth Flotation', 'LRA 008', 'Not listed in timetable', '#E84393'),
    ('MPE2', 'ALL', 2, '17:30', '18:30', 'Tutorial', 'AG 3103', 'Metallic Mineral Deposits', 'LRA 018', 'Mr. Godson Godfray', '#FDCB6E'),
    ('MPE2', 'ALL', 2, '18:30', '20:30', 'Tutorial', 'MP 215/ MP 211', 'Fluid Mechanics', 'LRA 101', 'Mr. Daniel Kadaso', '#0984E3'),
    ('MPE2', 'ALL', 3, '11:30', '14:30', 'Theory', 'MP 215/ MP 211', 'Fluid Mechanics', 'COESE_LR6', 'Prof. Justin Ntalikwa, Mr. Daniel Kadaso', '#0984E3'),
    ('MPE2', 'ALL', 3, '15:30', '18:30', 'Theory', 'MP 217', 'Mineral Processing Engineering I', 'LRA 008', 'Mr. Jeremiah Mosingo', '#00CEC9'),
    ('MPE2', 'ALL', 4, '11:30', '12:30', 'Tutorial', 'MN 215', 'Mechanics of Materials I', 'LRA 018', 'Dr. Victor Masawe', '#FDCB6E'),
    ('MPE2', 'ALL', 4, '15:30', '17:30', 'Tutorial', 'MT 2112/ MN 213', 'Engineering Mathematics III', 'FL2 (CIVE)', 'Mr. Alberto Mathias', '#6C5CE7'),
    ('MPE2', 'ALL', 5, '07:30', '10:30', 'Theory', 'AG 3103', 'Metallic Mineral Deposits', 'LRA 019', 'Mr. Godson Godfray', '#FDCB6E'),
    ('MPE2', 'ALL', 5, '11:00', '12:00', 'Tutorial', 'AG 3101', 'Industrial Minerals and Rocks', 'LRA 020', 'Prof. J Seetharamaiah', '#E17055'),
    ('MPE2', 'ALL', 5, '14:00', '17:00', 'Theory', 'MP 216', 'Material and Energy Balance', 'COESE_LR1', 'Mr. Deodatus Kazawadi', '#E17055'),
    ('MPE2', 'ALL', 5, '17:30', '20:30', 'Theory', 'MP 226', 'Froth Flotation', 'LRA 104', 'Dr. Sospeter Maganga', '#E84393'),
    ('PE2', 'ALL', 1, '07:30', '10:30', 'Theory', 'PE 212', 'Mass and Energy Balance in Petroleum Industries', 'COESE_LR5', 'Dr. Ramadhani Bakari', '#00B894'),
    ('PE2', 'ALL', 1, '11:30', '12:30', 'Tutorial', 'PE 211', 'Properties of Reservoir Fluids', 'LRA 102', 'Mr. Amran Fakih', '#FD79A8'),
    ('PE2', 'ALL', 1, '14:30', '17:30', 'Theory', 'MP 215/ MP 211', 'Fluid Mechanics', 'FL2 (CIVE)', 'Mr. Daniel Kadaso, Prof. Justin Ntalikwa', '#0984E3'),
    ('PE2', 'ALL', 1, '17:30', '20:30', 'Theory', 'MN 215', 'Mechanics of Materials I', 'LRA 020', 'Dr. Victor Masawe', '#FDCB6E'),
    ('PE2', 'ALL', 2, '12:30', '14:30', 'Tutorial', 'MN 216', 'Mine Surveying', 'LRA 008', 'Mr. Joseph Abraham', '#00B894'),
    ('PE2', 'ALL', 3, '10:30', '11:30', 'Tutorial', 'PE 213', 'Drilling Engineering I', 'LRA 101', 'Dr. Samwel Lupyana', '#0984E3'),
    ('PE2', 'ALL', 3, '12:30', '15:30', 'Theory', 'MT 2112/ MN 213', 'Engineering Mathematics III', 'LRA 008', 'Mr. Alberto Mathias', '#6C5CE7'),
    ('PE2', 'ALL', 3, '16:30', '17:30', 'Tutorial', 'PE 212', 'Mass and Energy Balance in Petroleum Industries', 'COESE_LR6', 'Dr. Ramadhani Bakari', '#00B894'),
    ('PE2', 'ALL', 4, '07:30', '10:30', 'Theory', 'PE 211', 'Properties of Reservoir Fluids', 'LRA 103', 'Mr. Amran Fakih', '#FD79A8'),
    ('PE2', 'ALL', 4, '11:30', '12:30', 'Tutorial', 'MN 215', 'Mechanics of Materials I', 'LRA 018', 'Dr. Victor Masawe', '#FDCB6E'),
    ('PE2', 'ALL', 4, '18:30', '20:30', 'Tutorial', 'MT 2112/ MN 213', 'Engineering Mathematics III', 'COESE_LR3', 'Mr. Alberto Mathias', '#6C5CE7'),
    ('PE2', 'ALL', 5, '10:30', '12:30', 'Tutorial', 'MP 215/ MP 211', 'Fluid Mechanics', 'COESE_LR5', 'Mr. Daniel Kadaso', '#0984E3'),
    ('PE2', 'ALL', 5, '14:00', '17:00', 'Theory', 'PE 213', 'Drilling Engineering I', 'LRA 103', 'Dr. Samwel Lupyana', '#0984E3'),
    ('PE2', 'ALL', 5, '17:00', '20:00', 'Theory', 'MN 216', 'Mine Surveying', 'LRA 103', 'Mr. Joseph Abraham', '#00B894');

-- 4. Register UDOM Timetable Versions (keeps latest_app_version = 6 so v1.5 users do not
--    get a false APK update prompt before the v1.7 APK is uploaded)
INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version, update_url)
VALUES
    ('ME2', 1, 'Added UDOM COESE Year 2 Timetable (Semester 1)', 1, 6, ''),
    ('MPE2', 1, 'Added UDOM COESE Year 2 Timetable (Semester 1)', 1, 6, ''),
    ('PE2', 1, 'Added UDOM COESE Year 2 Timetable (Semester 1)', 1, 6, '')
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = EXCLUDED.change_summary,
    updated_at = NOW();
