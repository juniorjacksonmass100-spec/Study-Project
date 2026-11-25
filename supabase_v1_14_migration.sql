-- ============================================================================
-- Timetable Reminder v1.14 Live Catalog Sync & v1.12 Release Migration
-- Adds:
--   1. CBE (College of Business Education — Dar es Salaam Campus)
--      Course: BAT (Bachelor in Accounting and Taxation) — Year 1
--      Streams: BAT 1A (TFC-A) [12 Lectures] & BAT 1B (TFC-B) [12 Lectures]
--   2. MoCU (Moshi Co-operative University — Main Campus)
--      Course: BPSCM (Bachelor of Procurement and Supply Chain Management) — Year 1
--      Stream: BPSCM I [20 sessions]
--   3. TIA (Tanzania Institute of Accountancy — Dar es Salaam Main Campus)
--      Course: BPSAF (Bachelor of Public Sector Accounting and Finance) — Year 2
--      Stream: BPSAF2-FTime [21 sessions incl. Evening class & Religion]
--   4. Optional App Update v1.12 (versionCode 13) changelog & notification
-- Safe & idempotent on any live database (does not force update prompts).
-- ============================================================================

BEGIN;

-- 1. Upsert new programmes
INSERT INTO public.programs (stream, university, campus, course, course_name, year_level, stream_label, available_groups, is_active)
VALUES
    ('BAT 1A (TFC-A)', 'CBE', 'Dar es Salaam Campus', 'BAT', 'Bachelor in Accounting and Taxation', 1, 'BAT 1A (TFC - A)', ARRAY['ALL']::TEXT[], TRUE),
    ('BAT 1B (TFC-B)', 'CBE', 'Dar es Salaam Campus', 'BAT', 'Bachelor in Accounting and Taxation', 1, 'BAT 1B (TFC - B)', ARRAY['ALL']::TEXT[], TRUE),
    ('BPSCM I', 'MoCU', 'Main Campus', 'BPSCM', 'Bachelor of Procurement and Supply Chain Management', 1, 'BPSCM I', ARRAY['ALL']::TEXT[], TRUE),
    ('BPSAF2-FTime', 'TIA', 'Dar es Salaam Main Campus', 'BPSAF', 'Bachelor of Public Sector Accounting and Finance', 2, 'BPSAF2-FTime', ARRAY['ALL']::TEXT[], TRUE)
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

-- 2. Replace timetable rows for the new streams
DELETE FROM public.timetables WHERE stream IN ('BAT 1A (TFC-A)', 'BAT 1B (TFC-B)', 'BPSCM I', 'BPSAF2-FTime');

INSERT INTO public.timetables (stream, group_name, day_of_week, start_time, end_time, type, course_code, course_name, room, lecturer, color_hex)
VALUES
    -- CBE BAT 1A (TFC-A) — 12 Lectures
    ('BAT 1A (TFC-A)', 'ALL', 1, '11:00', '13:00', 'Lecture', '', 'Corporate Business Communication', 'TENT 2', 'PRISCA MAKULILO', '#6C5CE7'),
    ('BAT 1A (TFC-A)', 'ALL', 1, '15:00', '17:00', 'Lecture', '', 'Computer Applications and Information Literacy', 'NB2/3', 'NURDIN MLELI', '#0984E3'),
    ('BAT 1A (TFC-A)', 'ALL', 3, '11:00', '13:00', 'Lecture', '', 'Business Economics', 'B3-6', 'BUSHIRI LILIAN', '#FD79A8'),
    ('BAT 1A (TFC-A)', 'ALL', 3, '13:00', '15:00', 'Lecture', '', 'Applied Business Mathematics', 'NB3/3', 'MFANO PETRO', '#00CEC9'),
    ('BAT 1A (TFC-A)', 'ALL', 3, '19:00', '21:00', 'Lecture', '', 'Financial Accounting', 'NB3/1', 'UPENDO ACKIM', '#E17055'),
    ('BAT 1A (TFC-A)', 'ALL', 4, '09:00', '11:00', 'Lecture', '', 'Business Economics', 'B3-5', 'BUSHIRI LILIAN', '#FD79A8'),
    ('BAT 1A (TFC-A)', 'ALL', 4, '13:00', '15:00', 'Lecture', '', 'Direct Tax Management', 'BLOCK A', 'DEOGRATIAS DAFI', '#00B894'),
    ('BAT 1A (TFC-A)', 'ALL', 4, '17:00', '19:00', 'Lecture', '', 'Computer Applications and Information Literacy', 'NB3/2', 'NURDIN MLELI', '#0984E3'),
    ('BAT 1A (TFC-A)', 'ALL', 5, '13:00', '15:00', 'Lecture', '', 'Applied Business Mathematics', 'NB3/3', 'MFANO PETRO', '#00CEC9'),
    ('BAT 1A (TFC-A)', 'ALL', 5, '17:00', '19:00', 'Lecture', '', 'Financial Accounting', 'NB3/3', 'UPENDO ACKIM', '#E17055'),
    ('BAT 1A (TFC-A)', 'ALL', 6, '15:00', '17:00', 'Lecture', '', 'Direct Tax Management', 'TENT 3', 'DEOGRATIAS DAFI', '#00B894'),
    ('BAT 1A (TFC-A)', 'ALL', 6, '17:00', '19:00', 'Lecture', '', 'Corporate Business Communication', 'TENT 2', 'PRISCA MAKULILO', '#6C5CE7'),

    -- CBE BAT 1B (TFC-B) — 12 Lectures
    ('BAT 1B (TFC-B)', 'ALL', 1, '15:00', '17:00', 'Lecture', '', 'Computer Applications and Information Literacy', 'NB2/3', 'NURDIN MLELI', '#0984E3'),
    ('BAT 1B (TFC-B)', 'ALL', 2, '11:00', '13:00', 'Lecture', '', 'Direct Tax Management', 'B3-6', 'DEOGRATIAS DAFI', '#00B894'),
    ('BAT 1B (TFC-B)', 'ALL', 2, '17:00', '19:00', 'Lecture', '', 'Financial Accounting', 'TENT 1', 'UPENDO ACKIM', '#E17055'),
    ('BAT 1B (TFC-B)', 'ALL', 3, '13:00', '15:00', 'Lecture', '', 'Applied Business Mathematics', 'NB3/3', 'MFANO PETRO', '#00CEC9'),
    ('BAT 1B (TFC-B)', 'ALL', 3, '17:00', '19:00', 'Lecture', '', 'Financial Accounting', 'NB3/3', 'UPENDO ACKIM', '#E17055'),
    ('BAT 1B (TFC-B)', 'ALL', 3, '19:00', '21:00', 'Lecture', '', 'Corporate Business Communication', 'TENT 3', 'ENOCK OJWANG', '#6C5CE7'),
    ('BAT 1B (TFC-B)', 'ALL', 4, '09:00', '11:00', 'Lecture', '', 'Direct Tax Management', 'TENT 1', 'DEOGRATIAS DAFI', '#00B894'),
    ('BAT 1B (TFC-B)', 'ALL', 4, '11:00', '13:00', 'Lecture', '', 'Business Economics', 'TENT 2', 'BUSHIRI LILIAN', '#FD79A8'),
    ('BAT 1B (TFC-B)', 'ALL', 4, '17:00', '19:00', 'Lecture', '', 'Computer Applications and Information Literacy', 'NB3/2', 'NURDIN MLELI', '#0984E3'),
    ('BAT 1B (TFC-B)', 'ALL', 5, '11:00', '13:00', 'Lecture', '', 'Business Economics', 'TENT 3', 'BUSHIRI LILIAN', '#FD79A8'),
    ('BAT 1B (TFC-B)', 'ALL', 5, '13:00', '15:00', 'Lecture', '', 'Applied Business Mathematics', 'NB3/3', 'MFANO PETRO', '#00CEC9'),
    ('BAT 1B (TFC-B)', 'ALL', 6, '13:00', '15:00', 'Lecture', '', 'Corporate Business Communication', 'TENT 1', 'ENOCK OJWANG', '#6C5CE7'),

    -- MoCU BPSCM I — 20 sessions
    ('BPSCM I', 'ALL', 1, '09:20', '10:20', 'Lecture', 'COP 101', 'Co-operative Philosophy', 'G. KAHAMA HALL', 'DR. ABSANTO G., MS. KAJE L.', '#6C5CE7'),
    ('BPSCM I', 'ALL', 1, '10:30', '12:40', 'Practical', 'PSM 101', 'Procurement Principles', '', 'MR. JULI J.', '#00B894'),
    ('BPSCM I', 'ALL', 1, '12:50', '15:00', 'Practical', 'PSM 103', 'Inventory Management', '', 'MR. NDILIBANGO B.', '#0984E3'),
    ('BPSCM I', 'ALL', 1, '15:10', '16:10', 'Lecture', 'PSM 102', 'Warehouse Management', 'LECTURE THEATRE 4', 'MR. KILUMBU Y., MS. MARO W.', '#E17055'),
    ('BPSCM I', 'ALL', 1, '17:30', '19:40', 'Lecture', 'PSM 103', 'Inventory Management', 'LECTURE THEATRE 2', 'MR. NDILIBANGO B.', '#0984E3'),
    ('BPSCM I', 'ALL', 2, '07:00', '09:10', 'Lecture', 'CSC 101', 'Introduction to ICT', 'LECTURE ROOM 3 - WAZALENDO COMPLEX', 'MR. MWITA J.', '#00CEC9'),
    ('BPSCM I', 'ALL', 2, '14:00', '16:10', 'Lecture', 'PSM 101', 'Procurement Principles', 'P. MSEKWA HALL', 'MR. JULI J.', '#00B894'),
    ('BPSCM I', 'ALL', 2, '16:20', '17:20', 'Lecture', 'ECS 104B', 'Principles of Economics', 'LECTURE THEATRE 2', 'MS. ZENA B. M., DR. MALAMSHA K.', '#FD79A8'),
    ('BPSCM I', 'ALL', 3, '08:10', '09:10', 'Lecture', 'PSM 103', 'Inventory Management', 'LECTURE THEATRE 3', 'MR. NDILIBANGO B.', '#0984E3'),
    ('BPSCM I', 'ALL', 3, '10:30', '12:40', 'Lecture', 'COM 101', 'Communication Skills', 'G. KAHAMA HALL', 'DR. SHIGINI G.', '#FDCB6E'),
    ('BPSCM I', 'ALL', 3, '14:00', '16:10', 'Lecture', 'BMS 101', 'Business Mathematics and Statistics', 'USHIRIKA LECTURE THEATRE', 'MR. JOEL E., MS. REHEMA R. M.', '#A29BFE'),
    ('BPSCM I', 'ALL', 4, '07:00', '09:10', 'Lecture', 'ECS 104B', 'Principles of Economics', 'LECTURE THEATRE 4', 'MS. ZENA B. M., DR. MALAMSHA K.', '#FD79A8'),
    ('BPSCM I', 'ALL', 4, '09:20', '11:30', 'Lecture', 'COP 101', 'Co-operative Philosophy', 'G. KAHAMA HALL', 'DR. ABSANTO G., MS. KAJE L.', '#6C5CE7'),
    ('BPSCM I', 'ALL', 4, '14:00', '15:00', 'Lecture', 'CSC 101', 'Introduction to ICT', 'LECTURE ROOM 5 - WAZALENDO COMPLEX', 'MR. MWITA J.', '#00CEC9'),
    ('BPSCM I', 'ALL', 4, '15:10', '17:20', 'Lecture', 'PSM 102', 'Warehouse Management', 'LECTURE ROOM 5 - WAZALENDO COMPLEX', 'MR. KILUMBU Y., MS. MARO W.', '#E17055'),
    ('BPSCM I', 'ALL', 4, '17:30', '19:40', 'Practical', 'PSM 102', 'Warehouse Management', '', 'MR. KILUMBU Y., MS. MARO W.', '#E17055'),
    ('BPSCM I', 'ALL', 5, '10:30', '11:30', 'Lecture', 'COM 101', 'Communication Skills', 'G. KAHAMA HALL', 'DR. SHIGINI G.', '#FDCB6E'),
    ('BPSCM I', 'ALL', 5, '11:40', '12:40', 'Lecture', 'PSM 101', 'Procurement Principles', 'P. MSEKWA HALL', 'MR. JULI J.', '#00B894'),
    ('BPSCM I', 'ALL', 5, '12:50', '15:00', 'Lecture', 'BMS 101', 'Business Mathematics and Statistics', 'G. KAHAMA HALL', 'MR. JOEL E., MS. REHEMA R. M.', '#A29BFE'),
    ('BPSCM I', 'ALL', 5, '15:10', '17:20', 'Practical', 'CSC 101', 'Introduction to ICT', '', 'MR. MWITA J.', '#00CEC9'),

    -- TIA BPSAF2-FTime — 21 sessions (Daytime + Evening + Religion)
    ('BPSAF2-FTime', 'ALL', 4, '08:00', '10:00', 'Lecture', 'PSU07315', 'Advanced Financial Accounting', 'AB101', 'Chartina Charles Rwegasila', '#FD79A8'),
    ('BPSAF2-FTime', 'ALL', 1, '10:00', '12:00', 'Lecture', 'ACU07312', 'Public Sector Auditing and Control Systems', 'AB203', 'Avitus Dominick', '#6C5CE7'),
    ('BPSAF2-FTime', 'ALL', 3, '10:00', '12:00', 'Lecture', 'ACU07312', 'Public Sector Auditing and Control Systems', 'AB403', 'Avitus Dominick', '#6C5CE7'),
    ('BPSAF2-FTime', 'ALL', 2, '12:00', '14:00', 'Lecture', 'GSU07303', 'Entrepreneurship', 'AB501', 'Ms. Dorah Nestory Chenyambuga', '#00B894'),
    ('BPSAF2-FTime', 'ALL', 3, '12:00', '14:00', 'Lecture', 'PSU07312', 'Public Sector Financial Reporting', 'AB503', 'Mashaka Mbugi', '#E17055'),
    ('BPSAF2-FTime', 'ALL', 5, '12:00', '14:00', 'Lecture', '', 'Religion', '', '', '#00CEC9'),
    ('BPSAF2-FTime', 'ALL', 5, '14:00', '16:00', 'Lecture', 'PSU07315', 'Advanced Financial Accounting', 'AB303', 'Chartina Charles Rwegasila', '#FD79A8'),
    ('BPSAF2-FTime', 'ALL', 1, '16:00', '17:00', 'Seminar', 'ACU07312', 'Public Sector Auditing and Control Systems', 'AB203', 'Avitus Dominick', '#6C5CE7'),
    ('BPSAF2-FTime', 'ALL', 2, '16:00', '17:00', 'Seminar', 'GSU07303', 'Entrepreneurship', 'AB501', 'Ms. Dorah Nestory Chenyambuga', '#00B894'),
    ('BPSAF2-FTime', 'ALL', 3, '16:00', '17:00', 'Seminar', 'ACU07312', 'Public Sector Auditing and Control Systems', 'AB403', 'Avitus Dominick', '#6C5CE7'),
    ('BPSAF2-FTime', 'ALL', 4, '16:00', '17:00', 'Seminar', 'PSU07315', 'Advanced Financial Accounting', 'AB101', 'Chartina Charles Rwegasila', '#FD79A8'),
    ('BPSAF2-FTime', 'ALL', 5, '16:00', '17:00', 'Seminar', 'PSU07315', 'Advanced Financial Accounting', 'AB303', 'Chartina Charles Rwegasila', '#FD79A8'),
    ('BPSAF2-FTime', 'ALL', 3, '17:00', '18:00', 'Seminar', 'PSU07312', 'Public Sector Financial Reporting', 'AB503', 'Mashaka Mbugi', '#E17055'),
    ('BPSAF2-FTime', 'ALL', 1, '16:00', '17:00', 'Seminar', 'GSU07312', 'Principles of Management', 'AB102', 'Mbonea Mkamba', '#0984E3'),
    ('BPSAF2-FTime', 'ALL', 2, '16:00', '17:00', 'Seminar', 'PSU07312', 'Public Sector Financial Reporting', 'TRD - 77A', 'Mashaka Mbugi', '#E17055'),
    ('BPSAF2-FTime', 'ALL', 3, '16:00', '17:00', 'Seminar', 'GSU07312', 'Principles of Management', 'AB201', 'Mbonea Mkamba', '#0984E3'),
    ('BPSAF2-FTime', 'ALL', 4, '16:00', '17:00', 'Seminar', 'GSU07303', 'Entrepreneurship', 'AB203', 'Ms. Dorah Nestory Chenyambuga', '#00B894'),
    ('BPSAF2-FTime', 'ALL', 1, '17:00', '19:00', 'Lecture', 'GSU07312', 'Principles of Management', 'AB102', 'Mbonea Mkamba', '#0984E3'),
    ('BPSAF2-FTime', 'ALL', 2, '17:00', '19:00', 'Lecture', 'PSU07312', 'Public Sector Financial Reporting', 'TRD - 77A', 'Mashaka Mbugi', '#E17055'),
    ('BPSAF2-FTime', 'ALL', 3, '17:00', '19:00', 'Lecture', 'GSU07312', 'Principles of Management', 'AB201', 'Mbonea Mkamba', '#0984E3'),
    ('BPSAF2-FTime', 'ALL', 4, '17:00', '19:00', 'Lecture', 'GSU07303', 'Entrepreneurship', 'AB203', 'Ms. Dorah Nestory Chenyambuga', '#00B894');

-- 3. Upsert timetable versions & mark v1.12 (versionCode 13) as optional latest
INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version, update_url)
VALUES
    ('BAT 1A (TFC-A)', 1, 'Added CBE Dar es Salaam Campus BAT Year 1 (TFC - A)', 1, 13, ''),
    ('BAT 1B (TFC-B)', 1, 'Added CBE Dar es Salaam Campus BAT Year 1 (TFC - B)', 1, 13, ''),
    ('BPSCM I', 1, 'Added MoCU Main Campus BPSCM Year 1 (BPSCM I)', 1, 13, ''),
    ('BPSAF2-FTime', 1, 'Added TIA Dar es Salaam Main Campus BPSAF Year 2 (BPSAF2-FTime)', 1, 13, '')
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = EXCLUDED.change_summary,
    min_app_version = 1,
    latest_app_version = GREATEST(public.timetable_versions.latest_app_version, 13),
    updated_at = NOW();

UPDATE public.timetable_versions
SET min_app_version = 1,
    latest_app_version = GREATEST(latest_app_version, 13),
    updated_at = NOW();

-- 4. Publish v1.12 (versionCode 13) changelog to public.app_releases
INSERT INTO public.app_releases (version_code, version_name, title, changes_summary, released_at, download_url)
VALUES
    (
        13,
        '1.12',
        'CBE Year 1, MoCU BPSCM I & TIA Timetables',
        'Added CBE Dar Campus BAT Year 1 (BAT 1A (TFC-A) & BAT 1B (TFC-B)), added Moshi Co-operative University (MoCU — Main Campus BPSCM Year 1), and added Tanzania Institute of Accountancy (TIA — Dar es Salaam Main Campus BPSAF2-FTime Year 2).',
        '25 Nov 2026',
        ''
    )
ON CONFLICT (version_code) DO UPDATE SET
    version_name = EXCLUDED.version_name,
    title = EXCLUDED.title,
    changes_summary = EXCLUDED.changes_summary,
    released_at = EXCLUDED.released_at,
    download_url = COALESCE(NULLIF(EXCLUDED.download_url, ''), public.app_releases.download_url);

-- 5. Notify all users across all versions that optional v1.12 update is live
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
    'update_v1_12_mocu_tia_cbe1_release',
    'App Update v1.12 Available (Optional)',
    'A new update (v1.12) has been applied with CBE Dar Campus BAT Year 1, Moshi Co-operative University (MoCU — BPSCM Year 1), and Tanzania Institute of Accountancy (TIA — BPSAF2-FTime). Your current version will continue working smoothly, and you can update anytime via the App Updates card inside the app.',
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
