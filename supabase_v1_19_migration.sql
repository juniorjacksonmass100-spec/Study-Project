-- ============================================================================
-- Timetable Reminder — IFM BEF 2A DraftTHREE Update (Live Sync)
-- Updates BEF 2A G3 Tutorial slots:
--   - Removed Mon 07:00-08:00 G3 AFU 07303 (214)
--   - Added Tue 12:00-13:00 G3 AFU 07303 (120, Mnenegwa (Mr))
--   - Added Tue 13:00-14:00 G3 ECU 07306 (110, Euseby, J (Dr))
-- Safe & idempotent on any live database (no app versionCode bump needed).
-- ============================================================================

BEGIN;

DELETE FROM public.timetables WHERE stream = 'BEF 2A';

INSERT INTO public.timetables (stream, group_name, day_of_week, start_time, end_time, type, course_code, course_name, room, lecturer, color_hex)
VALUES
    ('BEF 2A', 'G3', 1, '08:00', '09:00', 'Tutorial', 'ECU 07310', 'ECU 07310', '337', 'Witness, M (Miss)', '#00B894'),
    ('BEF 2A', 'G1', 1, '09:00', '10:00', 'Tutorial', 'ECU 07307', 'Intermediate Microeconomics', 'IFM_MK3', 'Pascal, J (Mr)', '#A29BFE'),
    ('BEF 2A', 'G4', 1, '10:00', '11:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', 'IFM_MK2', 'Mapendo, J . (Mr), Ngole, S (Dr)', '#6C5CE7'),
    ('BEF 2A', 'G1', 1, '11:00', '12:00', 'Tutorial', 'ECU 07308', 'Development Economics', '214, 217 *', 'Gift, Shariff (Dr) *', '#E17055'),
    ('BEF 2A', 'G2', 1, '11:00', '12:00', 'Tutorial', 'ECU 07309', 'Econometrics', '214, 217 *', 'Gift, Shariff (Dr) *', '#0984E3'),
    ('BEF 2A', 'G4', 1, '12:00', '13:00', 'Tutorial', 'ECU 07309', 'Econometrics', '214', 'Gift', '#0984E3'),
    ('BEF 2A', 'G2', 1, '13:00', '14:00', 'Tutorial', 'ECU 07310', 'ECU 07310', 'IFM_MK3', 'Witness, M (Miss)', '#00B894'),
    ('BEF 2A', 'G4', 1, '14:00', '15:00', 'Tutorial', 'ECU 07306', 'Managerial Economics', 'IFM_MK2', 'Euseby, J (Dr)', '#00B894'),
    ('BEF 2A', 'ALL', 1, '15:00', '17:00', 'Lecture', 'ECU 07308', 'Development Economics', 'IFM_MK8', 'Eliah, M', '#E17055'),
    ('BEF 2A', 'G3', 1, '19:00', '20:00', 'Tutorial', 'ECU 07308', 'Development Economics', 'IFM_MK7', 'Gift', '#E17055'),
    ('BEF 2A', 'G3', 1, '20:00', '21:00', 'Tutorial', 'ECU 07309', 'Econometrics', 'IFM_MK7', 'Gift', '#0984E3'),
    ('BEF 2A', 'G4', 1, '19:00', '20:00', 'Tutorial', 'ECU 07308', 'Development Economics', '216', 'Satta, M (Miss)', '#E17055'),
    ('BEF 2A', 'G2', 1, '08:00', '09:00', 'Tutorial', 'ECU 07307', 'Intermediate Microeconomics', 'IFM_MK4', 'Pascal, J (Mr)', '#A29BFE'),
    ('BEF 2A', 'ALL', 2, '15:00', '17:00', 'Lecture', 'ECU 07307', 'Intermediate Microeconomics', 'TH_A', 'Shekiondo, S. (Dr)', '#A29BFE'),
    ('BEF 2A', 'G1', 2, '17:00', '18:00', 'Tutorial', 'ECU 07310', 'ECU 07310', '112', 'Witness, M (Miss)', '#00B894'),
    ('BEF 2A', 'G2', 2, '18:00', '19:00', 'Tutorial', 'ECU 07306', 'Managerial Economics', '112', 'Euseby, J (Dr)', '#00B894'),
    ('BEF 2A', 'ALL', 2, '19:00', '21:00', 'Lecture', 'ECU 07309', 'Econometrics', 'TH_A', 'Dismas', '#0984E3'),
    ('BEF 2A', 'ALL', 3, '09:00', '11:00', 'Lecture', 'AFU 07303', 'Corporate Finance', 'TH_L', 'Chaula, F (Dr)', '#6C5CE7'),
    ('BEF 2A', 'G1', 3, '11:00', '12:00', 'Tutorial', 'ECU 07306', 'Managerial Economics', '111', 'Euseby, J (Dr)', '#00B894'),
    ('BEF 2A', 'G3', 3, '20:00', '21:00', 'Tutorial', 'ECU 07307', 'Intermediate Microeconomics', '345', 'Mayunga', '#A29BFE'),
    ('BEF 2A', 'G2', 4, '08:00', '09:00', 'Tutorial', 'ECU 07309', 'Econometrics', '120', 'Gift', '#0984E3'),
    ('BEF 2A', 'G1', 4, '09:00', '10:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', '212', 'Mayenga (Mr)', '#6C5CE7'),
    ('BEF 2A', 'ALL', 4, '11:00', '13:00', 'Lecture', 'ECU 07306', 'Managerial Economics', 'TH_F', 'Fikh, A (Mr)', '#00B894'),
    ('BEF 2A', 'ALL', 4, '13:00', '14:00', 'Tutorial', 'MSU 07301', 'Principles of Marketing', '219', 'Masolwa, S', '#FD79A8'),
    ('BEF 2A', 'G2', 4, '14:00', '15:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', 'TH_J', 'Mnenegwa (Mr)', '#6C5CE7'),
    ('BEF 2A', 'G1', 4, '15:00', '16:00', 'Tutorial', 'ECU 07309', 'Econometrics', '217, 345 *', 'Gift, Shariff (Dr) *', '#0984E3'),
    ('BEF 2A', 'G2', 4, '15:00', '16:00', 'Tutorial', 'ECU 07308', 'Development Economics', '217, 345 *', 'Gift, Shariff (Dr) *', '#E17055'),
    ('BEF 2A', 'G4', 4, '17:00', '18:00', 'Tutorial', 'ECU 07307', 'Intermediate Microeconomics', '112', 'Mayunga', '#A29BFE'),
    ('BEF 2A', 'ALL', 5, '07:00', '09:00', 'Lecture', 'MSU 07301', 'Principles of Marketing', 'IFM_MK2', 'Sinje, C (Dr)', '#FD79A8'),
    ('BEF 2A', 'ALL', 5, '07:00', '09:00', 'Lecture', 'ECU 07310', 'ECU 07310', 'TH_B', 'Kiangi, R (Dr)', '#00B894'),
    ('BEF 2A', 'G3', 2, '12:00', '13:00', 'Tutorial', 'AFU 07303', 'Corporate Finance', '120', 'Mnenegwa (Mr)', '#6C5CE7'),
    ('BEF 2A', 'G3', 2, '13:00', '14:00', 'Tutorial', 'ECU 07306', 'Managerial Economics', '110', 'Euseby, J (Dr)', '#00B894');

INSERT INTO public.timetable_versions (stream, version, change_summary)
VALUES ('BEF 2A', 3, 'Updated BEF 2A Group G3 Tuesday AFU 07303 & ECU 07306 tutorials')
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = EXCLUDED.change_summary,
    updated_at = NOW();

COMMIT;
