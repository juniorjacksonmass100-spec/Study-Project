-- ============================================================================
-- Timetable Reminder — BCom Accounting 2 Tutorial 3 Adjustment
-- Updates BCom Accounting 2 Tutorial 3 slots (AC 200 Wed 12:00 CASSB, AC 201 Thu 19:00 PB)
-- Safe & idempotent on any live database.
-- ============================================================================

BEGIN;

DELETE FROM public.timetables WHERE stream = 'BCom Accounting 2';

INSERT INTO public.timetables (stream, group_name, day_of_week, start_time, end_time, type, course_code, course_name, room, lecturer, color_hex)
VALUES
    ('BCom Accounting 2', 'ALL', 2, '11:00', '13:00', 'Lecture', 'EC 219', 'Econometrics', 'YOMBO 5', '', '#0984E3'),
    ('BCom Accounting 2', 'ALL', 3, '18:00', '20:00', 'Lecture', 'HR 200', 'Organization Behaviour', 'THEATRE 2', '', '#00B894'),
    ('BCom Accounting 2', 'ALL', 4, '13:00', '15:00', 'Lecture', 'AC 201', 'Intermediate Accounting', 'YOMBO 2', '', '#00CEC9'),
    ('BCom Accounting 2', 'ALL', 5, '07:00', '09:00', 'Lecture', 'AC 204', 'Accounting Theory', 'NKRUMAH', '', '#6C5CE7'),
    ('BCom Accounting 2', 'ALL', 5, '09:00', '11:00', 'Lecture', 'AC 203', 'Accounting Systems and Data Analytics', 'THEATRE 2', '', '#E17055'),
    ('BCom Accounting 2', 'ALL', 5, '17:00', '19:00', 'Lecture', 'AC 200A', 'Managerial Accounting', 'THEATRE 2', '', '#FD79A8'),
    ('BCom Accounting 2', 'Tutorial 1', 1, '10:00', '11:00', 'Tutorial', 'AC 204', 'Accounting Theory', 'A108', '', '#6C5CE7'),
    ('BCom Accounting 2', 'Tutorial 1', 2, '14:00', '15:00', 'Tutorial', 'HR 200', 'Organization Behaviour', 'A 4', '', '#00B894'),
    ('BCom Accounting 2', 'Tutorial 1', 2, '17:00', '18:00', 'Tutorial', 'AC 203', 'Accounting Systems and Data Analytics', 'ALRC', '', '#E17055'),
    ('BCom Accounting 2', 'Tutorial 1', 3, '11:00', '12:00', 'Tutorial', 'EC 219', 'Econometrics', 'SR5', '', '#0984E3'),
    ('BCom Accounting 2', 'Tutorial 1', 3, '16:00', '17:00', 'Tutorial', 'AC 200', 'Managerial Accounting', 'ALRA', '', '#FD79A8'),
    ('BCom Accounting 2', 'Tutorial 1', 4, '19:00', '20:00', 'Tutorial', 'AC 201', 'Intermediate Accounting', 'PB 07', '', '#00CEC9'),
    ('BCom Accounting 2', 'Tutorial 2', 2, '17:00', '18:00', 'Tutorial', 'AC 204', 'Accounting Theory', '', '', '#6C5CE7'),
    ('BCom Accounting 2', 'Tutorial 2', 3, '09:00', '10:00', 'Tutorial', 'AC 203', 'Accounting Systems and Data Analytics', '', '', '#E17055'),
    ('BCom Accounting 2', 'Tutorial 2', 3, '11:00', '12:00', 'Tutorial', 'HR 200', 'Organization Behaviour', '', '', '#00B894'),
    ('BCom Accounting 2', 'Tutorial 2', 3, '13:00', '14:00', 'Tutorial', 'EC 219', 'Econometrics', '', '', '#0984E3'),
    ('BCom Accounting 2', 'Tutorial 2', 3, '16:00', '17:00', 'Tutorial', 'AC 200', 'Managerial Accounting', '', '', '#FD79A8'),
    ('BCom Accounting 2', 'Tutorial 2', 3, '17:00', '18:00', 'Tutorial', 'AC 201', 'Intermediate Accounting', '', '', '#00CEC9'),
    ('BCom Accounting 2', 'Tutorial 3', 1, '17:00', '18:00', 'Seminar', 'AC 200', 'Managerial Accounting', 'ALRB', '', '#FD79A8'),
    ('BCom Accounting 2', 'Tutorial 3', 2, '14:00', '15:00', 'Seminar', 'HR 200', 'Organization Behaviour', 'A4 COET', '', '#00B894'),
    ('BCom Accounting 2', 'Tutorial 3', 3, '09:00', '10:00', 'Seminar', 'AC 203', 'Accounting Systems and Data Analytics', 'ALRA', '', '#E17055'),
    ('BCom Accounting 2', 'Tutorial 3', 3, '10:00', '11:00', 'Seminar', 'AC 204', 'Accounting Theory', 'ALRB', '', '#6C5CE7'),
    ('BCom Accounting 2', 'Tutorial 3', 3, '11:00', '12:00', 'Seminar', 'EC 219', 'Econometrics', 'SR6', '', '#0984E3'),
    ('BCom Accounting 2', 'Tutorial 4', 1, '11:00', '12:55', 'Lecture', 'FN 229', 'FN 229 (Optional)', 'UDBS1 / C033', '', '#A29BFE'),
    ('BCom Accounting 2', 'Tutorial 4', 1, '11:00', '12:55', 'Lecture', 'AC 211', 'AC 211 (Optional)', 'UDBS2 / C124', '', '#E84393'),
    ('BCom Accounting 2', 'Tutorial 4', 2, '14:00', '15:00', 'Seminar', 'HR 200', 'Organization Behaviour', 'A4', '', '#00B894'),
    ('BCom Accounting 2', 'Tutorial 4', 3, '09:00', '10:00', 'Seminar', 'AC 203', 'Accounting Systems and Data Analytics', 'ALRA', '', '#E17055'),
    ('BCom Accounting 2', 'Tutorial 4', 3, '10:00', '11:00', 'Seminar', 'AC 204', 'Accounting Theory', 'ALRB', '', '#6C5CE7'),
    ('BCom Accounting 2', 'Tutorial 4', 3, '11:00', '12:00', 'Seminar', 'EC 219', 'Econometrics', 'SR 5', '', '#0984E3'),
    ('BCom Accounting 2', 'Tutorial 3', 3, '12:00', '13:00', 'Seminar', 'AC 200', 'Managerial Accounting', 'CASSB', '', '#FD79A8'),
    ('BCom Accounting 2', 'Tutorial 3', 4, '19:00', '20:00', 'Seminar', 'AC 201', 'Intermediate Accounting', 'PB', '', '#00CEC9');

COMMIT;
