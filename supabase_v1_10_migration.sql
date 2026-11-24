-- ============================================================================
-- Timetable Reminder v1.10 APK-Free Live Sync, Deduplication & Catalog Update
-- Updates & Adds:
--   1. Deduplicates public.timetables & adds UNIQUE index uq_timetables_slot
--   2. Adds Ardhi University: BSc. LMV Year 2 (LMV 2, 16 sessions)
--   3. Updates IFM BAIT 2A-2D full module names (100 entries, scoped strictly to IFM)
--   4. Fixes NIT HDBA II STREAM A (227) Monday BAU 07318 slot to 14:00-15:00
--   5. Bumps timetable_versions.version across all streams (keeps latest_app_version = 9)
--      so existing APKs flush any locally duplicated Room rows cleanly with ZERO
--      APK update popups.
-- ============================================================================

BEGIN;

-- 1. Remove any pre-existing duplicate rows in public.timetables and enforce uniqueness
DELETE FROM public.timetables t
USING (
    SELECT id,
           ROW_NUMBER() OVER (
               PARTITION BY stream, group_name, day_of_week, start_time, end_time, course_code
               ORDER BY id ASC
           ) AS rn
    FROM public.timetables
) dup
WHERE t.id = dup.id AND dup.rn > 1;

CREATE UNIQUE INDEX IF NOT EXISTS uq_timetables_slot
    ON public.timetables (stream, group_name, day_of_week, start_time, end_time, course_code);

-- 2. Upsert Ardhi University (LMV Year 2) into public.programs
INSERT INTO public.programs (stream, university, campus, course, course_name, year_level, stream_label, available_groups, is_active)
VALUES
    ('LMV 2', 'Ardhi University', 'School of Earth Sciences Real Business Studies and Informatics (SERBI)', 'LMV', 'Bachelor of Land Management and Valuation (LMV)', 2, 'Year 2', ARRAY['ALL']::TEXT[], TRUE)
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

-- 3. Replace timetable rows for added/updated streams only
DELETE FROM public.timetables WHERE stream IN ('LMV 2', 'BAIT 2A', 'BAIT 2B', 'BAIT 2C', 'BAIT 2D', 'HDBA II STREAM A (227)');

INSERT INTO public.timetables (stream, group_name, day_of_week, start_time, end_time, type, course_code, course_name, room, lecturer, color_hex)
VALUES
    ('BAIT 2A', 'ALL', 1, '07:00', '09:00', 'Lecture', 'GSU 07305', 'Global Business Environment', 'IFM_MK5', 'Mchembe, S (Dr)', '#00B894'),
    ('BAIT 2A', 'ALL', 1, '07:00', '09:00', 'Lecture', 'ITU 07308', 'Communication And Networking', 'TH_B', 'Kwesigabo, E. (Dr)', '#FD79A8'),
    ('BAIT 2A', 'ALL', 1, '15:00', '17:00', 'Lecture', 'AFU 07316', 'Accounting Information Systems', 'IFM_MK9', 'Swedi, Z (Mr)', '#00CEC9'),
    ('BAIT 2A', 'ALL', 2, '19:00', '21:00', 'Lecture', 'ITU 07305', 'Database Principles', 'IFM_MK7', 'Munissi, H (Miss)', '#A29BFE'),
    ('BAIT 2A', 'ALL', 3, '19:00', '21:00', 'Lecture', 'AFU 07305', 'Principles Of Auditing', 'IFM_MK7', 'Mwambuli, E (Dr)', '#00B894'),
    ('BAIT 2A', 'ALL', 4, '11:00', '13:00', 'Lecture', 'AFU 07304', 'Intermediate Financial Accounting', 'IFM_MK9', 'Mulamula, H. (Dr)', '#FD79A8'),
    ('BAIT 2A', 'ALL', 4, '13:00', '15:00', 'Lecture', 'AFU 07303', 'Corporate Finance', 'IFM_MK6', 'Mapendo, J. (Mr), Ngole, S (Dr)', '#E84393'),
    ('BAIT 2A', 'G1', 1, '12:00', '13:00', 'Tutorial', 'GSU 07305', 'Global Business Environment', '337', 'Mtitu, E (Mr)', '#00B894'),
    ('BAIT 2A', 'G1', 1, '13:00', '14:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', '115', 'Mayenga (Mr)', '#00CEC9'),
    ('BAIT 2A', 'G1', 2, '13:00', '14:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', 'TH_B', 'Linda', '#E84393'),
    ('BAIT 2A', 'G1', 2, '15:00', '16:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', '214', 'Makene, M (Mrs)', '#FD79A8'),
    ('BAIT 2A', 'G1', 2, '16:00', '17:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', '112', 'Saad (Dr)', '#00B894'),
    ('BAIT 2A', 'G1', 4, '08:00', '09:00', 'Tutorial', 'ITU 07308', 'Communication And Networking', 'LAB_7', 'Kibugi, V (Mr)', '#FD79A8'),
    ('BAIT 2A', 'G1', 4, '09:00', '10:00', 'Tutorial', 'ITU 07305', 'Database Principles', 'LAB_2', 'Bakiri, A.H (Dr)', '#A29BFE'),
    ('BAIT 2A', 'G2', 1, '11:00', '12:00', 'Tutorial', 'GSU 07305', 'Global Business Environment', '216', 'Mtitu, E (Mr)', '#00B894'),
    ('BAIT 2A', 'G2', 2, '16:00', '17:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', '214', 'Linda', '#E84393'),
    ('BAIT 2A', 'G2', 3, '13:00', '14:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', '346', 'Saad (Dr)', '#00B894'),
    ('BAIT 2A', 'G2', 5, '07:00', '08:00', 'Tutorial', 'ITU 07308', 'Communication And Networking', '117', 'Kibugi, V (Mr)', '#FD79A8'),
    ('BAIT 2A', 'G2', 5, '08:00', '09:00', 'Tutorial', 'ITU 07305', 'Database Principles', 'LAB_7', 'Bakiri, A.H (Dr)', '#A29BFE'),
    ('BAIT 2A', 'G2', 5, '09:00', '10:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', '220', 'Makene, M (Mrs)', '#FD79A8'),
    ('BAIT 2A', 'G2', 5, '10:00', '11:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', '120', 'Mayenga (Mr)', '#00CEC9'),
    ('BAIT 2A', 'G3', 3, '14:00', '15:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', 'TH_K', 'Saad (Dr)', '#00B894'),
    ('BAIT 2A', 'G3', 5, '08:00', '09:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', '217', 'Mayenga (Mr)', '#00CEC9'),
    ('BAIT 2A', 'G3', 5, '09:00', '10:00', 'Tutorial', 'ITU 07305', 'Database Principles', 'LAB_7', 'Bakiri, A.H (Dr)', '#A29BFE'),
    ('BAIT 2A', 'G3', 5, '10:00', '11:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', '343', 'Makene, M (Mrs)', '#FD79A8'),
    ('BAIT 2A', 'G3', 5, '20:00', '21:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', '112', 'Linda', '#E84393'),
    ('BAIT 2A', 'G4', 2, '15:00', '16:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', '215', 'Linda', '#E84393'),
    ('BAIT 2A', 'G4', 2, '15:00', '16:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', 'TH_J', 'Saad (Dr)', '#00B894'),
    ('BAIT 2A', 'G4', 5, '08:00', '09:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', '215', 'Makene, M (Mrs)', '#FD79A8'),
    ('BAIT 2A', 'G4', 5, '10:00', '11:00', 'Tutorial', 'ITU 07305', 'Database Principles', 'LAB_5', 'Bakiri, A.H (Dr)', '#A29BFE'),
    ('BAIT 2A', 'G4', 5, '11:00', '12:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', '220', 'Lema, J (Mr)', '#00CEC9'),
    ('BAIT 2B', 'ALL', 1, '07:00', '09:00', 'Lecture', 'GSU 07305', 'Global Business Environment', 'IFM_MK5', 'Mchembe, S (Dr)', '#00B894'),
    ('BAIT 2B', 'ALL', 1, '09:00', '11:00', 'Lecture', 'ITU 07308', 'Communication And Networking', 'TH_B', 'Kwesigabo, E. (Dr)', '#FD79A8'),
    ('BAIT 2B', 'ALL', 3, '17:00', '19:00', 'Lecture', 'AFU 07303', 'Corporate Finance', 'IFM_MK1', 'Mapendo, J. (Mr), Ngole, S (Dr)', '#E84393'),
    ('BAIT 2B', 'ALL', 4, '09:00', '11:00', 'Lecture', 'ITU 07305', 'Database Principles', 'IFM_MK9', 'Munissi, H (Miss)', '#A29BFE'),
    ('BAIT 2B', 'ALL', 4, '13:00', '15:00', 'Lecture', 'AFU 07316', 'Accounting Information Systems', 'IFM_MK9', 'Swedi, Z (Mr)', '#00CEC9'),
    ('BAIT 2B', 'ALL', 4, '19:00', '21:00', 'Lecture', 'AFU 07305', 'Principles Of Auditing', 'IFM_MK6', 'Mwambuli, E (Dr)', '#00B894'),
    ('BAIT 2B', 'ALL', 5, '19:00', '21:00', 'Lecture', 'AFU 07304', 'Intermediate Financial Accounting', 'IFM_MK7', 'Mulamula, H. (Dr)', '#FD79A8'),
    ('BAIT 2B', 'G1', 1, '12:00', '13:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', '346', 'Amos (Mr)', '#00B894'),
    ('BAIT 2B', 'G1', 1, '16:00', '17:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', '337', 'John, Z (Mr)', '#E84393'),
    ('BAIT 2B', 'G1', 4, '16:00', '17:00', 'Tutorial', 'ITU 07308', 'Communication And Networking', 'LAB_5', 'Kibugi, V (Mr)', '#FD79A8'),
    ('BAIT 2B', 'G1', 5, '07:00', '08:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', '219', 'Lema, J (Mr)', '#00CEC9'),
    ('BAIT 2B', 'G1', 5, '10:00', '11:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', '111', 'Mkwepa, A (Mr)', '#FD79A8'),
    ('BAIT 2B', 'G1', 5, '18:00', '19:00', 'Tutorial', 'ITU 07305', 'Database Principles', 'LAB_5', 'Bakiri, A.H (Dr)', '#A29BFE'),
    ('BAIT 2B', 'G2', 1, '17:00', '18:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', '112', 'Amos (Mr)', '#00B894'),
    ('BAIT 2B', 'G2', 1, '18:00', '19:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', '112', 'John, Z (Mr)', '#E84393'),
    ('BAIT 2B', 'G2', 4, '15:00', '16:00', 'Tutorial', 'ITU 07308 / GSU 07305', 'Communication And Networking / Global Business Environment', '120, LAB_7', 'Kibugi, V (Mr), Kwesigabo, E. (Dr), Rutaigwa', '#FD79A8'),
    ('BAIT 2B', 'G2', 4, '16:00', '17:00', 'Tutorial', 'GSU 07305', 'Global Business Environment', '117', 'Rutaigwa', '#00B894'),
    ('BAIT 2B', 'G2', 5, '08:00', '09:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', '343', 'Lema, J (Mr)', '#00CEC9'),
    ('BAIT 2B', 'G2', 5, '14:00', '15:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', '336', 'Mkwepa, A (Mr)', '#FD79A8'),
    ('BAIT 2B', 'G2', 5, '15:00', '16:00', 'Tutorial', 'ITU 07305', 'Database Principles', 'LAB_7', 'Bakiri, A.H (Dr)', '#A29BFE'),
    ('BAIT 2B', 'G3', 1, '16:00', '17:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', '346', 'Amos (Mr)', '#00B894'),
    ('BAIT 2B', 'G3', 1, '17:00', '18:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', 'TH_J', 'John, Z (Mr)', '#E84393'),
    ('BAIT 2B', 'G3', 5, '09:00', '10:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', '336', 'Lema, J (Mr)', '#00CEC9'),
    ('BAIT 2B', 'G3', 5, '16:00', '17:00', 'Tutorial', 'ITU 07105', 'ITU 07105', 'LAB_7', 'Bakiri, A.H (Dr)', '#E84393'),
    ('BAIT 2B', 'G3', 5, '18:00', '19:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', '220', 'Mkwepa, A (Mr)', '#FD79A8'),
    ('BAIT 2B', 'G4', 1, '18:00', '19:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', '211', 'Amos (Mr)', '#00B894'),
    ('BAIT 2B', 'G4', 1, '19:00', '20:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', '119', 'John, Z (Mr)', '#E84393'),
    ('BAIT 2B', 'G4', 5, '10:00', '11:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', 'TH_K', 'Lema, J (Mr)', '#00CEC9'),
    ('BAIT 2B', 'G4', 5, '11:00', '12:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', '117', 'Mkwepa, A (Mr)', '#FD79A8'),
    ('BAIT 2B', 'G4', 5, '17:00', '18:00', 'Tutorial', 'ITU 07305', 'Database Principles', 'LAB_5', 'Bakiri, A.H (Dr)', '#A29BFE'),
    ('BAIT 2C', 'ALL', 1, '07:00', '09:00', 'Lecture', 'ITU 07308', 'Communication And Networking', 'TH_B', 'Kwesigabo, E. (Dr)', '#FD79A8'),
    ('BAIT 2C', 'ALL', 1, '11:00', '13:00', 'Lecture', 'GSU 07305', 'Global Business Environment', 'IFM_MK2', 'Mchembe, S (Dr)', '#00B894'),
    ('BAIT 2C', 'ALL', 1, '13:00', '15:00', 'Lecture', 'AFU 07316', 'Accounting Information Systems', 'IFM_MK9', 'Swedi, Z (Mr)', '#00CEC9'),
    ('BAIT 2C', 'ALL', 1, '17:00', '19:00', 'Lecture', 'AFU 07304', 'Intermediate Financial Accounting', 'IFM_MK9', 'Mulamula, H. (Dr)', '#FD79A8'),
    ('BAIT 2C', 'ALL', 1, '19:00', '21:00', 'Lecture', 'AFU 07305', 'Principles Of Auditing', 'IFM_MK9', 'Mwambuli, E (Dr)', '#00B894'),
    ('BAIT 2C', 'ALL', 2, '07:00', '09:00', 'Lecture', 'AFU 07303', 'Corporate Finance', 'IFM_MK9', 'Mapendo, J. (Mr), Ngole, S (Dr)', '#E84393'),
    ('BAIT 2C', 'ALL', 2, '09:00', '11:00', 'Lecture', 'ITU 07305', 'Database Principles', 'IFM_MK9', 'Munissi, H (Miss)', '#A29BFE'),
    ('BAIT 2C', 'G1', 1, '10:00', '11:00', 'Tutorial', 'ITU 07305', 'Database Principles', 'LAB_8', 'Munissi, H (Miss)', '#A29BFE'),
    ('BAIT 2C', 'G1', 2, '15:00', '16:00', 'Tutorial', 'GSU 07305', 'Global Business Environment', '212', 'Mfalamagoha, DSM (Dr)', '#00B894'),
    ('BAIT 2C', 'G1', 4, '12:00', '13:00', 'Tutorial', 'ITU 07308', 'Communication And Networking', 'LAB_3', 'Kibugi, V (Mr), Kwesigabo, E. (Dr)', '#FD79A8'),
    ('BAIT 2C', 'G1', 4, '16:00', '17:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', '342', 'Mayenga (Mr)', '#00CEC9'),
    ('BAIT 2C', 'G1', 4, '17:00', '18:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', '212', 'Barnabas', '#00B894'),
    ('BAIT 2C', 'G1', 4, '18:00', '19:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', '217', 'Shirima (Miss)', '#E84393'),
    ('BAIT 2C', 'G1', 4, '20:00', '21:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', '119', 'John, Z (Mr)', '#FD79A8'),
    ('BAIT 2C', 'G2', 2, '13:00', '14:00', 'Tutorial', 'GSU 07305', 'Global Business Environment', 'TH_J', 'Mfalamagoha, DSM (Dr)', '#00B894'),
    ('BAIT 2C', 'G2', 2, '14:00', '15:00', 'Tutorial', 'ITU 07305', 'Database Principles', 'LAB_8', 'Munissi, H (Miss)', '#A29BFE'),
    ('BAIT 2C', 'G2', 4, '11:00', '12:00', 'Tutorial', 'ITU 07308', 'Communication And Networking', 'LAB_5', 'Kibugi, V (Mr), Kwesigabo, E. (Dr)', '#FD79A8'),
    ('BAIT 2C', 'G2', 4, '16:00', '17:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', '219', 'John, Z (Mr)', '#FD79A8'),
    ('BAIT 2C', 'G2', 4, '18:00', '19:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', '116', 'Barnabas', '#00B894'),
    ('BAIT 2C', 'G2', 4, '19:00', '20:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', '119', 'Mayenga (Mr)', '#00CEC9'),
    ('BAIT 2C', 'G2', 4, '20:00', '21:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', '212', 'Shirima (Miss)', '#E84393'),
    ('BAIT 2C', 'G3', 2, '15:00', '16:00', 'Tutorial', 'ITU 07305', 'Database Principles', 'LAB_2', 'Munissi, H (Miss)', '#A29BFE'),
    ('BAIT 2C', 'G3', 4, '07:00', '08:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', 'TH_D', 'Shirima (Miss)', '#E84393'),
    ('BAIT 2C', 'G3', 4, '14:00', '15:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', '337', 'John, Z (Mr)', '#FD79A8'),
    ('BAIT 2C', 'G3', 4, '17:00', '18:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', '220', 'Mnenegwa (Mr)', '#00CEC9'),
    ('BAIT 2C', 'G3', 4, '19:00', '20:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', '220', 'Barnabas', '#00B894'),
    ('BAIT 2C', 'G4', 2, '16:00', '17:00', 'Tutorial', 'ITU 07305', 'Database Principles', 'LAB_3', 'Munissi, H (Miss)', '#A29BFE'),
    ('BAIT 2C', 'G4', 4, '17:00', '18:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', 'TH_J', 'Shirima (Miss)', '#E84393'),
    ('BAIT 2C', 'G4', 4, '18:00', '19:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', '220', 'Mayenga (Mr)', '#00CEC9'),
    ('BAIT 2C', 'G4', 4, '20:00', '21:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', '116', 'Barnabas', '#00B894'),
    ('BAIT 2C', 'G4', 5, '11:00', '12:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', 'IFM_MK7', 'John, Z (Mr)', '#FD79A8'),
    ('BAIT 2D', 'ALL', 1, '07:00', '09:00', 'Lecture', 'ITU 07305', 'Database Principles', 'IFM_MK9', 'Munissi, H (Miss)', '#A29BFE'),
    ('BAIT 2D', 'ALL', 1, '09:00', '11:00', 'Lecture', 'ITU 07308', 'Communication And Networking', 'TH_B', 'Kwesigabo, E. (Dr)', '#FD79A8'),
    ('BAIT 2D', 'ALL', 1, '11:00', '13:00', 'Lecture', 'GSU 07305', 'Global Business Environment', 'IFM_MK2', 'Mchembe, S (Dr)', '#00B894'),
    ('BAIT 2D', 'ALL', 2, '11:00', '13:00', 'Lecture', 'AFU 07305', 'Principles Of Auditing', 'IFM_MK9', 'Mwambuli, E (Dr)', '#00B894'),
    ('BAIT 2D', 'ALL', 2, '13:00', '15:00', 'Lecture', 'AFU 07316', 'Accounting Information Systems', 'IFM_MK9', 'Swedi, Z (Mr)', '#00CEC9'),
    ('BAIT 2D', 'ALL', 2, '19:00', '21:00', 'Lecture', 'AFU 07304', 'Intermediate Financial Accounting', 'IFM_MK9', 'Mulamula, H. (Dr)', '#FD79A8'),
    ('BAIT 2D', 'ALL', 4, '09:00', '11:00', 'Lecture', 'AFU 07303', 'Corporate Finance', 'IFM_MK7', 'Mapendo, J. (Mr), Ngole, S (Dr)', '#E84393'),
    ('BAIT 2D', 'G1', 1, '16:00', '17:00', 'Tutorial', 'ITU 07308 / GSU 07305', 'Communication And Networking / Global Business Environment', 'TH_D, TH_J', 'Kibugi, V (Mr), Rutaigwa', '#FD79A8'),
    ('BAIT 2D', 'G1', 5, '08:00', '09:00', 'Tutorial', 'ITU 07305', 'Database Principles', '337', 'PTCS1', '#A29BFE'),
    ('BAIT 2D', 'G1', 5, '09:00', '10:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', '111', 'Amos (Mr)', '#00B894'),
    ('BAIT 2D', 'G1', 5, '10:00', '11:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', '110', 'Mnenegwa (Mr)', '#00CEC9'),
    ('BAIT 2D', 'G1', 5, '13:00', '14:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', '220', 'Chaula, F (Dr)', '#E84393'),
    ('BAIT 2D', 'G1', 5, '16:00', '17:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', 'IFM_MK2', 'Makene, M (Mrs)', '#FD79A8'),
    ('BAIT 2D', 'G2', 1, '15:00', '16:00', 'Tutorial', 'ITU 07308', 'Communication And Networking', '214', 'Kibugi, V (Mr)', '#FD79A8'),
    ('BAIT 2D', 'G2', 5, '07:00', '08:00', 'Tutorial', 'ITU 07305', 'Database Principles', 'LAB_4', 'PTCS1', '#A29BFE'),
    ('BAIT 2D', 'G2', 5, '08:00', '09:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', '336', 'Chaula, F (Dr)', '#E84393'),
    ('BAIT 2D', 'G2', 5, '09:00', '10:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', '215', 'Mnenegwa (Mr)', '#00CEC9'),
    ('BAIT 2D', 'G2', 5, '10:00', '11:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', '214', 'Amos (Mr)', '#00B894'),
    ('BAIT 2D', 'G2', 5, '17:00', '18:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', 'IFM_MK4', 'Makene, M (Mrs)', '#FD79A8'),
    ('BAIT 2D', 'G3', 5, '07:00', '08:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', '215', 'Barnabas', '#00B894'),
    ('BAIT 2D', 'G3', 5, '08:00', '09:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', 'TH_J', 'Mnenegwa (Mr)', '#00CEC9'),
    ('BAIT 2D', 'G3', 5, '09:00', '10:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', '337', 'Chaula, F (Dr)', '#E84393'),
    ('BAIT 2D', 'G3', 5, '10:00', '11:00', 'Tutorial', 'ITU 07305', 'Database Principles', 'LAB_8', 'PTCS1', '#A29BFE'),
    ('BAIT 2D', 'G3', 5, '11:00', '12:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', '342', 'Makene, M (Mrs)', '#FD79A8'),
    ('BAIT 2D', 'G4', 2, '15:00', '16:00', 'Tutorial', 'AFU 07316', 'Accounting Information Systems', '111', 'Mnenegwa (Mr)', '#00CEC9'),
    ('BAIT 2D', 'G4', 5, '07:00', '08:00', 'Tutorial', 'AFU 07304', 'Intermediate Financial Accounting', '341', 'Makene, M (Mrs)', '#FD79A8'),
    ('BAIT 2D', 'G4', 5, '08:00', '09:00', 'Tutorial', 'AFU 07305', 'Principles Of Auditing', '346', 'Amos (Mr)', '#00B894'),
    ('BAIT 2D', 'G4', 5, '09:00', '10:00', 'Tutorial', 'ITU 07305', 'Database Principles', 'TH_K', 'PTCS1', '#A29BFE'),
    ('BAIT 2D', 'G4', 5, '10:00', '11:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', '336', 'Chaula, F (Dr)', '#E84393'),
    ('HDBA II STREAM A (227)', 'ALL', 1, '14:00', '15:00', 'Lecture', 'BAU 07318', 'Macro Economics', 'RC 01 - B 16', 'Janeth Mganilwa', '#E17055'),
    ('HDBA II STREAM A (227)', 'ALL', 2, '13:00', '15:00', 'Lecture', 'BAU 07320', 'Business Statistics', 'LWF 02 - B 15 - 250', 'Anna Tweve', '#E17055'),
    ('HDBA II STREAM A (227)', 'ALL', 2, '16:00', '18:00', 'Lecture', 'BAU 07316', 'Organization Behavior', 'RWF 04 - B 15 -240', 'Londaga Ipyana', '#00CEC9'),
    ('HDBA II STREAM A (227)', 'ALL', 3, '15:00', '17:00', 'Lecture', 'BAU 07315', 'Cost Accounting', 'RWF 04 - B 15 -240', 'Romanus Mapunda', '#FD79A8'),
    ('HDBA II STREAM A (227)', 'ALL', 4, '13:00', '15:00', 'Lecture', 'BAU 07318', 'Macro Economics', 'RWF 04 - B 15 -240', 'Janeth Mganilwa', '#E17055'),
    ('HDBA II STREAM A (227)', 'ALL', 4, '17:00', '19:00', 'Lecture', 'BAU 07315', 'Cost Accounting', 'RC 01 - B 16', 'Romanus Mapunda', '#FD79A8'),
    ('HDBA II STREAM A (227)', 'ALL', 5, '14:00', '16:00', 'Lecture', 'BAU 07317', 'Business Environment', 'RC 01 - B 16', 'Dr. Muganyizi Jonas Bisheko', '#FDCB6E'),
    ('HDBA II STREAM A (227)', 'ALL', 5, '17:00', '19:00', 'Lecture', 'BAU 07319', 'Business Law', 'LWF 03 - B 15 - 240', 'Lusajo Kanyamale', '#00B894'),
    ('HDBA II STREAM A (227)', 'ALL', 6, '13:00', '15:00', 'Lecture', 'BAU 07316', 'Organization Behavior', 'RWF 04 - B 15 -240', 'Londaga Ipyana', '#00CEC9'),
    ('HDBA II STREAM A (227)', 'ALL', 6, '17:00', '19:00', 'Lecture', 'BAU 07317', 'Business Environment', 'RC 01 - B 16', 'Dr. Muganyizi Jonas Bisheko', '#FDCB6E'),
    ('LMV 2', 'ALL', 1, '07:00', '09:00', 'Lecture', 'LM 262', 'LM 262', '8B (#187)', 'Prof. Lucian C.', '#6C5CE7'),
    ('LMV 2', 'ALL', 1, '09:10', '11:10', 'Lecture', 'LM 253', 'LM 253', 'R76 (#369)', 'Mr. Muzahula D., Mr. Faraja J.', '#00CEC9'),
    ('LMV 2', 'ALL', 1, '11:20', '13:20', 'Lecture', 'RE 233', 'RE 233', '4B (#187)', 'Mr. Simple T., Mr. Jasco', '#0984E3'),
    ('LMV 2', 'ALL', 1, '15:40', '17:40', 'Lecture', 'RE 233', 'RE 233 [LMV]', '4B (#187)', 'Mr. Simple T., Mr. Jasco', '#0984E3'),
    ('LMV 2', 'ALL', 1, '17:50', '19:50', 'Lecture', 'LM 213', 'LM 213', 'R76 (#369)', 'Dr. Millanzi E.', '#FD79A8'),
    ('LMV 2', 'ALL', 2, '09:10', '11:10', 'Lecture', 'LM 232', 'LM 232', 'R68 (#130)', 'Dr. Kachenje Y.', '#FDCB6E'),
    ('LMV 2', 'ALL', 2, '11:20', '13:20', 'Lecture', 'LM 253', 'LM 253', '4B (#187)', 'Mr. Muzahula D., Mr. Faraja J.', '#00CEC9'),
    ('LMV 2', 'ALL', 2, '15:40', '17:40', 'Lecture', 'LM 242', 'LM 242', 'R68 (#130)', 'Mr. Mwassa L.', '#00B894'),
    ('LMV 2', 'ALL', 2, '17:50', '19:50', 'Lecture', 'PM 213', 'PM 213', 'R56 (#130)', 'Dr. Mselle J.', '#E17055'),
    ('LMV 2', 'ALL', 3, '13:30', '15:30', 'Lecture', 'LM 242', 'LM 242', 'R67 (#130)', 'Mr. Mwassa L.', '#00B894'),
    ('LMV 2', 'ALL', 3, '17:50', '19:50', 'Lecture', 'LM 232', 'LM 232', '2B (#187)', 'Dr. Kachenje Y.', '#FDCB6E'),
    ('LMV 2', 'ALL', 4, '07:00', '09:00', 'Lecture', 'LM 212', 'LM 212', 'R38+39 (#212)', 'Dr. Kayera H.', '#A29BFE'),
    ('LMV 2', 'ALL', 4, '09:10', '11:10', 'Lecture', 'LM 262', 'LM 262', 'R38+39 (#212)', 'Prof. Lucian C.', '#6C5CE7'),
    ('LMV 2', 'ALL', 4, '11:20', '13:20', 'Lecture', 'LM 213', 'LM 213 [LMV]', 'R68 (#130)', 'Dr. Millanzi E.', '#FD79A8'),
    ('LMV 2', 'ALL', 4, '15:40', '17:40', 'Lecture', 'LM 212', 'LM 212', 'R38+39 (#212)', 'Dr. Kayera H.', '#A29BFE'),
    ('LMV 2', 'ALL', 5, '13:30', '15:30', 'Lecture', 'PM 213', 'PM 213', 'R67 (#130)', 'Dr. Mselle J.', '#E17055');

-- 4. Seed Ardhi LMV 2 version & bump all existing streams by +1 (preserving latest_app_version = 9)
--    so existing APKs re-sync cleanly, wipe any locally duplicated Room rows, and never prompt for an APK update.
UPDATE public.timetable_versions
SET version = version + 1,
    change_summary = CASE
        WHEN stream IN ('BAIT 2A', 'BAIT 2B', 'BAIT 2C', 'BAIT 2D') THEN 'Updated IFM BAIT 2 Module Names & Notification Dedup Sync'
        WHEN stream = 'HDBA II STREAM A (227)' THEN 'Fixed Monday BAU 07318 Slot (14:00-15:00) & Notification Dedup Sync'
        ELSE 'Clean Schedule & Notification Deduplication Sync'
    END,
    updated_at = NOW();

INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version, update_url)
VALUES ('LMV 2', 1, 'Added Ardhi University BSc. LMV Year 2 (2026/2027)', 1, (SELECT COALESCE(MAX(latest_app_version), 9) FROM public.timetable_versions), '')
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = EXCLUDED.change_summary,
    updated_at = NOW();

COMMIT;
