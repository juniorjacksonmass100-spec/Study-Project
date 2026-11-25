-- ============================================================================
-- Timetable Reminder v1.12 Live Catalog Sync Migration
-- Adds & Updates:
--   1. Water Institute: Water Quality and Laboratory Technology (Year 2, NTA7_2B WQLT, 8 sessions)
--   2. NIT Year 2: HDBA II STREAM A (227) separated as standalone HDBA II Year 2 course
--      with exact timetable & Tuesday BAU 07316 lecturer set to 'Londaga'
--   3. MUST (Mbeya University of Science and Technology): Bachelor of Civil Engineering
--      UQF8 Second Year (BCE 2, 36 sessions across ALL + Practical G1..G4)
-- Safe to run on top of v1.10 / v1.11 databases without triggering APK update prompts.
-- ============================================================================

BEGIN;

-- 1. Upsert programs
INSERT INTO public.programs (stream, university, campus, course, course_name, year_level, stream_label, available_groups, is_active)
VALUES
    ('NTA7_2B WQLT', 'Water Institute', 'Main Campus', 'WQLT', 'Water Quality and Laboratory Technology', 2, 'NTA7_2B WQLT', ARRAY['ALL']::TEXT[], TRUE),
    ('HDBA II STREAM A (227)', 'NIT', 'Main Campus', 'HDBA II', 'HDBA II (Year 2)', 2, 'HDBA II STREAM A (227)', ARRAY['ALL']::TEXT[], TRUE),
    ('BCE 2', 'MUST', 'College of Engineering and Technology', 'BCE', 'Bachelor of Civil Engineering', 2, 'UQF8 Second Year', ARRAY['G1','G2','G3','G4']::TEXT[], TRUE)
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

-- 2. Replace timetable rows for added/updated streams
DELETE FROM public.timetables WHERE stream IN ('NTA7_2B WQLT', 'HDBA II STREAM A (227)', 'BCE 2');

INSERT INTO public.timetables (stream, group_name, day_of_week, start_time, end_time, type, course_code, course_name, room, lecturer, color_hex)
VALUES
    -- Water Institute: NTA7_2B WQLT (Year 2)
    ('NTA7_2B WQLT', 'ALL', 1, '13:00', '15:00', 'Lecture', 'WQU07312', 'Soil Chemistry', 'P2', 'Mr. NJIGE, Mussa Paul', '#6C5CE7'),
    ('NTA7_2B WQLT', 'ALL', 2, '10:00', '13:00', 'Lecture', 'SEU07304', 'Faecal Sludge Management Technology', 'W5', 'Mr. Abdul Magongo', '#00B894'),
    ('NTA7_2B WQLT', 'ALL', 2, '20:00', '22:00', 'Lecture', 'WQU07311', 'Waste Water Monitoring', 'R1', 'Mr. Ezra Guya (PT)', '#0984E3'),
    ('NTA7_2B WQLT', 'ALL', 3, '11:00', '13:00', 'Lecture', 'GSU07307', 'Probability and Statistics', 'P4', 'Mr. Joely Ndeese', '#E17055'),
    ('NTA7_2B WQLT', 'ALL', 3, '15:00', '18:00', 'Lecture', 'HYU07306', 'Hydrology', 'W5', 'Mr. Michael Maserino Luambano', '#00CEC9'),
    ('NTA7_2B WQLT', 'ALL', 4, '09:00', '12:00', 'Lecture', 'WQU07312', 'Soil Chemistry', 'P3', 'Mr. NJIGE, Mussa Paul', '#6C5CE7'),
    ('NTA7_2B WQLT', 'ALL', 4, '14:00', '16:00', 'Lecture', 'GSU07307', 'Probability and Statistics', 'P2', 'Mr. Joely Ndeese', '#E17055'),
    ('NTA7_2B WQLT', 'ALL', 4, '20:00', '22:00', 'Lecture', 'WQU07311', 'Waste Water Monitoring', 'W1', 'Mr. Ezra Guya (PT)', '#0984E3'),

    -- NIT: HDBA II STREAM A (227) (Standalone HDBA II Year 2)
    ('HDBA II STREAM A (227)', 'ALL', 1, '14:00', '15:00', 'Lecture', 'BAU 07318', 'Macro Economics', 'RC 01 - B 16', 'Janeth Mganilwa', '#E17055'),
    ('HDBA II STREAM A (227)', 'ALL', 2, '13:00', '15:00', 'Lecture', 'BAU 07320', 'Business Statistics', 'LWF 02 - B 15 - 250', 'Anna Tweve', '#E17055'),
    ('HDBA II STREAM A (227)', 'ALL', 2, '16:00', '18:00', 'Lecture', 'BAU 07316', 'Organization Behavior', 'RWF 04 - B 15 -240', 'Londaga', '#00CEC9'),
    ('HDBA II STREAM A (227)', 'ALL', 3, '15:00', '17:00', 'Lecture', 'BAU 07315', 'Cost Accounting', 'RWF 04 - B 15 -240', 'Romanus Mapunda', '#FD79A8'),
    ('HDBA II STREAM A (227)', 'ALL', 4, '13:00', '15:00', 'Lecture', 'BAU 07318', 'Macro Economics', 'RWF 04 - B 15 -240', 'Janeth Mganilwa', '#E17055'),
    ('HDBA II STREAM A (227)', 'ALL', 4, '17:00', '19:00', 'Lecture', 'BAU 07315', 'Cost Accounting', 'RC 01 - B 16', 'Romanus Mapunda', '#FD79A8'),
    ('HDBA II STREAM A (227)', 'ALL', 5, '14:00', '16:00', 'Lecture', 'BAU 07317', 'Business Environment', 'RC 01 - B 16', 'Dr. Muganyizi Jonas Bisheko', '#FDCB6E'),
    ('HDBA II STREAM A (227)', 'ALL', 5, '17:00', '19:00', 'Lecture', 'BAU 07319', 'Business Law', 'LWF 03 - B 15 - 240', 'Lusajo Kanyamale', '#00B894'),
    ('HDBA II STREAM A (227)', 'ALL', 6, '13:00', '15:00', 'Lecture', 'BAU 07316', 'Organization Behavior', 'RWF 04 - B 15 -240', 'Londaga Ipyana', '#00CEC9'),
    ('HDBA II STREAM A (227)', 'ALL', 6, '17:00', '19:00', 'Lecture', 'BAU 07317', 'Business Environment', 'RC 01 - B 16', 'Dr. Muganyizi Jonas Bisheko', '#FDCB6E'),

    -- MUST: Bachelor of Civil Engineering (UQF8 Second Year - BCE 2)
    ('BCE 2', 'G2', 1, '07:30', '08:15', 'Practical', 'CE 8102', 'Civil Engineering Materials I', 'SML', 'Malisa A', '#6C5CE7'),
    ('BCE 2', 'G2', 1, '08:15', '09:00', 'Practical', 'CE 8102', 'Civil Engineering Materials I', 'SML', 'Malisa A', '#6C5CE7'),
    ('BCE 2', 'G2', 1, '09:00', '09:45', 'Practical', 'CE 8102', 'Civil Engineering Materials I', 'SML', 'Malisa A', '#6C5CE7'),
    ('BCE 2', 'ALL', 1, '09:55', '10:40', 'Lecture', 'CE 8102', 'Civil Engineering Materials I', 'C.BSMT', 'Malisa A', '#6C5CE7'),
    ('BCE 2', 'ALL', 1, '10:40', '11:25', 'Lecture', 'CE 8102', 'Civil Engineering Materials I', 'C.BSMT', 'Malisa A', '#6C5CE7'),
    ('BCE 2', 'ALL', 1, '11:25', '12:10', 'Lecture', 'CE 8102', 'Civil Engineering Materials I', 'C.BSMT', 'Malisa A', '#6C5CE7'),
    ('BCE 2', 'ALL', 2, '13:50', '14:35', 'Lecture', 'CE 8201', 'Soil Mechanics I', 'LPII-GF', 'Muya M Kihogo S', '#00B894'),
    ('BCE 2', 'ALL', 2, '14:35', '15:20', 'Lecture', 'CE 8201', 'Soil Mechanics I', 'LPII-GF', 'Muya M Kihogo S', '#00B894'),
    ('BCE 2', 'ALL', 2, '15:20', '16:05', 'Lecture', 'CE 8201', 'Soil Mechanics I', 'LPII-GF', 'Muya M Kihogo S', '#00B894'),
    ('BCE 2', 'ALL', 3, '12:20', '13:05', 'Lecture', 'CE 8203', 'Fluid Mechanics', 'A-210', 'Shegwando O', '#0984E3'),
    ('BCE 2', 'ALL', 3, '13:05', '13:50', 'Lecture', 'CE 8203', 'Fluid Mechanics', 'A-210', 'Shegwando O', '#0984E3'),
    ('BCE 2', 'ALL', 3, '13:50', '14:35', 'Lecture', 'CE 8203', 'Fluid Mechanics', 'A-210', 'Shegwando O', '#0984E3'),
    ('BCE 2', 'ALL', 3, '14:35', '15:20', 'Lecture', 'CE 8206', 'Concrete Technology', 'A-210', 'Mwilongo K', '#FDCB6E'),
    ('BCE 2', 'ALL', 3, '15:20', '16:05', 'Lecture', 'CE 8206', 'Concrete Technology', 'A-210', 'Mwilongo K', '#FDCB6E'),
    ('BCE 2', 'ALL', 3, '16:05', '16:50', 'Lecture', 'CE 8206', 'Concrete Technology', 'A-210', 'Mwilongo K', '#FDCB6E'),
    ('BCE 2', 'ALL', 3, '16:50', '17:35', 'Lecture', 'CE 8205', 'Road Construction And Maintenance', 'LPII-FF', 'Owit L', '#E17055'),
    ('BCE 2', 'ALL', 3, '17:35', '18:20', 'Lecture', 'CE 8205', 'Road Construction And Maintenance', 'LPII-FF', 'Owit L', '#E17055'),
    ('BCE 2', 'ALL', 3, '18:20', '19:05', 'Lecture', 'CE 8205', 'Road Construction And Maintenance', 'LPII-FF', 'Owit L', '#E17055'),
    ('BCE 2', 'G4', 3, '19:15', '20:00', 'Practical', 'CE 8102', 'Civil Engineering Materials I', 'SML', 'Malisa A', '#6C5CE7'),
    ('BCE 2', 'G4', 3, '20:00', '20:45', 'Practical', 'CE 8102', 'Civil Engineering Materials I', 'SML', 'Malisa A', '#6C5CE7'),
    ('BCE 2', 'G1', 4, '07:30', '08:15', 'Practical', 'CE 8102', 'Civil Engineering Materials I', 'SML', 'Malisa A', '#6C5CE7'),
    ('BCE 2', 'G1', 4, '08:15', '09:00', 'Practical', 'CE 8102', 'Civil Engineering Materials I', 'SML', 'Malisa A', '#6C5CE7'),
    ('BCE 2', 'ALL', 4, '09:55', '10:40', 'Lecture', 'CE 8204', 'Engineering Survey I', 'LPII-FF', 'Gwao M', '#00CEC9'),
    ('BCE 2', 'ALL', 4, '10:40', '11:25', 'Lecture', 'CE 8204', 'Engineering Survey I', 'LPII-FF', 'Gwao M', '#00CEC9'),
    ('BCE 2', 'ALL', 4, '11:25', '12:10', 'Lecture', 'CE 8204', 'Engineering Survey I', 'LPII-FF', 'Gwao M', '#00CEC9'),
    ('BCE 2', 'ALL', 4, '12:20', '13:05', 'Lecture', 'CE 8207', 'Structural Analysis I', 'LGH 7', 'Mkindo R', '#FD79A8'),
    ('BCE 2', 'ALL', 4, '13:05', '13:50', 'Lecture', 'CE 8207', 'Structural Analysis I', 'LGH 7', 'Mkindo R', '#FD79A8'),
    ('BCE 2', 'ALL', 4, '13:50', '14:35', 'Lecture', 'CE 8207', 'Structural Analysis I', 'LGH 7', 'Mkindo R', '#FD79A8'),
    ('BCE 2', 'ALL', 4, '16:50', '17:35', 'Lecture', 'MS 8221', 'Differential Equations', 'LGH 7', 'Ngonyani B', '#A29BFE'),
    ('BCE 2', 'ALL', 4, '17:35', '18:20', 'Lecture', 'MS 8221', 'Differential Equations', 'LGH 7', 'Ngonyani B', '#A29BFE'),
    ('BCE 2', 'ALL', 4, '18:20', '19:05', 'Lecture', 'MS 8221', 'Differential Equations', 'LGH 7', 'Ngonyani B', '#A29BFE'),
    ('BCE 2', 'G3', 5, '07:30', '08:15', 'Practical', 'CE 8102', 'Civil Engineering Materials I', 'SML', 'Malisa A', '#6C5CE7'),
    ('BCE 2', 'G3', 5, '08:15', '09:00', 'Practical', 'CE 8102', 'Civil Engineering Materials I', 'SML', 'Malisa A', '#6C5CE7'),
    ('BCE 2', 'ALL', 5, '09:55', '10:40', 'Lecture', 'CE 8205', 'Road Construction And Maintenance', 'LPII-BF', 'Owit L', '#E17055'),
    ('BCE 2', 'ALL', 5, '10:40', '11:25', 'Lecture', 'CE 8205', 'Road Construction And Maintenance', 'LPII-BF', 'Owit L', '#E17055'),
    ('BCE 2', 'ALL', 5, '11:25', '12:10', 'Lecture', 'CE 8205', 'Road Construction And Maintenance', 'LPII-BF', 'Owit L', '#E17055');

-- 3. Upsert timetable versions (preserving latest_app_version & min_app_version = 1)
INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version, update_url)
VALUES
    ('NTA7_2B WQLT', 1, 'Added Water Institute WQLT Year 2 (2026/2027)', 1, (SELECT COALESCE(MAX(latest_app_version), 10) FROM public.timetable_versions), ''),
    ('BCE 2', 1, 'Added MUST Bachelor of Civil Engineering Year 2 (2026/2027)', 1, (SELECT COALESCE(MAX(latest_app_version), 10) FROM public.timetable_versions), ''),
    ('HDBA II STREAM A (227)', 1, 'Separated NIT HDBA II STREAM A (227) Year 2 & verified Londaga slot', 1, (SELECT COALESCE(MAX(latest_app_version), 10) FROM public.timetable_versions), '')
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = EXCLUDED.change_summary,
    updated_at = NOW();

COMMIT;
