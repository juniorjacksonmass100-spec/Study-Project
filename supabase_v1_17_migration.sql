-- ============================================================================
-- Timetable Reminder v1.17 Live Catalog Sync & v1.15 (versionCode 16) Release
-- Updates:
--   1. IFM BCS 2: Full module names + (Optional) labels for CSU 07318 / CSU 07319
--   2. IFM BSc SP 1B: Friday 08:00-09:00 G2 Tutorial set to EFU 07102 (per DraftTHREE PDF)
--   3. Optional App Update v1.15 (versionCode 16) release note, APK URL & announcement
-- Safe & idempotent on any live database (does not force update prompts).
-- ============================================================================

BEGIN;

-- 1. Replace timetable rows for updated streams (BCS 2 & BSc SP 1B)
DELETE FROM public.timetables WHERE stream IN ('BCS 2', 'BSc SP 1B');

INSERT INTO public.timetables (stream, group_name, day_of_week, start_time, end_time, type, course_code, course_name, room, lecturer, color_hex)
VALUES
    ('BCS 2', 'ALL', 3, '07:00', '09:00', 'Lecture', 'CSU 07314', 'Database Management Systems', 'TH_F', 'Siphy, A. S (Mr)', '#6C5CE7'),
    ('BCS 2', 'ALL', 3, '15:00', '17:00', 'Lecture', 'CSU 07315', 'Web Technologies And Internet Programming', 'TH_F', 'Lupiana, D. (Dr)', '#A29BFE'),
    ('BCS 2', 'ALL', 4, '07:00', '09:00', 'Lecture', 'CSU 07320', 'Computing Mathematics', 'TH_E', 'Gyunda, Mgani, D (Dr)', '#FD79A8'),
    ('BCS 2', 'ALL', 4, '09:00', '11:00', 'Lecture', 'CSU 07316', 'Advanced Operating Systems', 'TH_F', 'Mnyawami, Y (Dr)', '#E17055'),
    ('BCS 2', 'ALL', 5, '07:00', '09:00', 'Lecture', 'CSU 07317', 'Data Structure And Algorithms', 'TH_H', 'Kazinja, E', '#E84393'),
    ('BCS 2', 'ALL', 5, '09:00', '11:00', 'Lecture', 'CSU 07318', 'Visual Basic Programming (Optional)', '346', 'Mandari, H. (Professor)', '#FD79A8'),
    ('BCS 2', 'ALL', 5, '09:00', '11:00', 'Lecture', 'CSU 07319', 'Multimedia Systems (Optional)', '345', 'Byanyuma, M (Dr)', '#00B894'),
    ('BCS 2', 'G1', 1, '11:00', '13:00', 'Practical Lab', 'CSU 07317', 'Data Structure And Algorithms', 'LAB_3', 'Kazinja, E', '#E84393'),
    ('BCS 2', 'G1', 1, '15:00', '16:00', 'Tutorial', 'CSU 07316', 'Advanced Operating Systems', '341', 'Mashaka, J (Mr)', '#E17055'),
    ('BCS 2', 'G1', 1, '16:00', '17:00', 'Tutorial', 'CSU 07320', 'Computing Mathematics', '217', 'Gyunda', '#FD79A8'),
    ('BCS 2', 'G1', 3, '13:00', '15:00', 'Tutorial', 'CSU 07318', 'Visual Basic Programming (Optional)', 'LAB_2', 'Kaizilege, M (Mr)', '#FD79A8'),
    ('BCS 2', 'G1', 4, '19:00', '21:00', 'Practical Lab', 'CSU 07314', 'Database Management Systems', 'LAB_3', 'PTCS2', '#6C5CE7'),
    ('BCS 2', 'G1', 5, '14:00', '15:00', 'Tutorial', 'CSU 07319', 'Multimedia Systems (Optional)', 'LAB_1', 'Byanyuma, M (Dr)', '#00B894'),
    ('BCS 2', 'G1', 5, '19:00', '21:00', 'Tutorial', 'CSU 07315', 'Web Technologies And Internet Programming', 'LAB_3', 'Estern, W (Mr)', '#A29BFE'),
    ('BCS 2', 'G2', 1, '16:00', '17:00', 'Tutorial', 'CSU 07316', 'Advanced Operating Systems', 'LAB_1', 'Mashaka, J (Mr)', '#E17055'),
    ('BCS 2', 'G2', 1, '17:00', '18:00', 'Tutorial', 'CSU 07320', 'Computing Mathematics', '216', 'Gyunda', '#FD79A8'),
    ('BCS 2', 'G2', 3, '09:00', '11:00', 'Practical Lab', 'CSU 07315', 'Web Technologies And Internet Programming', 'LAB_8', 'Estern, W (Mr)', '#A29BFE'),
    ('BCS 2', 'G2', 3, '13:00', '15:00', 'Practical Lab', 'CSU 07317', 'Data Structure And Algorithms', 'LAB_4', 'Kazinja, E', '#E84393'),
    ('BCS 2', 'G2', 4, '17:00', '19:00', 'Practical Lab', 'CSU 07314', 'Database Management Systems', 'LAB_7', 'PTCS2', '#6C5CE7'),
    ('BCS 2', 'G2', 5, '15:00', '16:00', 'Tutorial', 'CSU 07319', 'Multimedia Systems (Optional)', 'LAB_1', 'Byanyuma, M (Dr)', '#00B894'),
    ('BCS 2', 'G3', 1, '07:00', '08:00', 'Tutorial', 'CSU 07316', 'Advanced Operating Systems', 'LAB_3', 'Mashaka, J (Mr)', '#E17055'),
    ('BCS 2', 'G3', 1, '09:00', '11:00', 'Practical Lab', 'CSU 07315', 'Web Technologies And Internet Programming', 'LAB_7', 'Estern, W (Mr)', '#A29BFE'),
    ('BCS 2', 'G3', 1, '11:00', '12:00', 'Tutorial', 'CSU 07320', 'Computing Mathematics', 'LAB_8', 'Gyunda', '#FD79A8'),
    ('BCS 2', 'G3', 4, '13:00', '15:00', 'Practical Lab', 'CSU 07314', 'Database Management Systems', 'LAB_7', 'PTCS2', '#6C5CE7'),
    ('BCS 2', 'G3', 4, '19:00', '21:00', 'Practical Lab', 'CSU 07317', 'Data Structure And Algorithms', 'LAB_5', 'Kazinja, E', '#E84393'),
    ('BCS 2', 'G3', 5, '16:00', '17:00', 'Tutorial', 'CSU 07319', 'Multimedia Systems (Optional)', 'LAB_1', 'Byanyuma, M (Dr)', '#00B894'),
    ('BCS 2', 'G4', 1, '15:00', '16:00', 'Tutorial', 'CSU 07320', 'Computing Mathematics', 'LAB_1', 'Gyunda', '#FD79A8'),
    ('BCS 2', 'G4', 3, '17:00', '18:00', 'Tutorial', 'CSU 07317', 'Data Structure And Algorithms', 'LAB_1', 'Kazinja, E', '#E84393'),
    ('BCS 2', 'G4', 4, '11:00', '12:00', 'Tutorial', 'CSU 07316', 'Advanced Operating Systems', 'LAB_2', 'Mashaka, J (Mr)', '#E17055'),
    ('BCS 2', 'G4', 4, '13:00', '15:00', 'Practical Lab', 'CSU 07315', 'Web Technologies And Internet Programming', 'LAB_8', 'Estern, W (Mr)', '#A29BFE'),
    ('BCS 2', 'G4', 5, '19:00', '21:00', 'Tutorial', 'CSU 07314', 'Database Management Systems', 'LAB_5', 'PTCS2', '#6C5CE7'),
    ('BSc SP 1B', 'ALL', 1, '11:00', '13:00', 'Lecture', 'SPU 07101', 'Principles of Social Protection', 'TH_A', 'Hussen, M (Dr), Maruma, G (Mr)', '#A29BFE'),
    ('BSc SP 1B', 'ALL', 1, '17:00', '19:00', 'Lecture', 'SPU 07102', 'SPU 07102', 'TH_A', 'Nyanga, C (Mr)', '#E17055'),
    ('BSc SP 1B', 'ALL', 1, '19:00', '21:00', 'Lecture', 'SPU 07104', 'SPU 07104', 'TH_A', 'Sam, M. N (Dr)', '#FD79A8'),
    ('BSc SP 1B', 'ALL', 2, '11:00', '13:00', 'Lecture', 'SPU 07103', 'SPU 07103', 'TH_A', 'Hema, A', '#E84393'),
    ('BSc SP 1B', 'ALL', 2, '13:00', '15:00', 'Lecture', 'SPU 07105', 'SPU 07105', 'TH_A', 'Mbwana, J', '#00B894'),
    ('BSc SP 1B', 'ALL', 2, '17:00', '19:00', 'Lecture', 'SPU 07106', 'SPU 07106', 'TH_A', 'Mbata, U (Mr)', '#00CEC9'),
    ('BSc SP 1B', 'G1', 1, '16:00', '17:00', 'Tutorial', 'SPU 07101', 'Principles of Social Protection', '216', 'Rwegasira, N (Ms)', '#A29BFE'),
    ('BSc SP 1B', 'G1', 3, '07:00', '08:00', 'Tutorial', 'SPU 07106', 'SPU 07106', '111', 'Kayemba, R (Mr)', '#00CEC9'),
    ('BSc SP 1B', 'G1', 3, '12:00', '13:00', 'Tutorial', 'SPU 07105', 'SPU 07105', '115', 'Rutagumirwa, S (Dr)', '#00B894'),
    ('BSc SP 1B', 'G1', 4, '18:00', '19:00', 'Tutorial', 'SPU 07103', 'SPU 07103', '112', 'Busunzu, T (Mr)', '#E84393'),
    ('BSc SP 1B', 'G1', 5, '07:00', '08:00', 'Tutorial', 'SPU 07102', 'SPU 07102', '217', 'Luwago, W (Ms)', '#E17055'),
    ('BSc SP 1B', 'G1', 5, '13:00', '14:00', 'Tutorial', 'SPU 07104', 'SPU 07104', '111', 'Mwombeki, G (Dr)', '#FD79A8'),
    ('BSc SP 1B', 'G2', 1, '15:00', '16:00', 'Tutorial', 'SPU 07101', 'Principles of Social Protection', '217', 'Rwegasira, N (Ms)', '#A29BFE'),
    ('BSc SP 1B', 'G2', 3, '08:00', '09:00', 'Tutorial', 'SPU 07106', 'SPU 07106', '210', 'Kayemba, R (Mr)', '#00CEC9'),
    ('BSc SP 1B', 'G2', 3, '13:00', '14:00', 'Tutorial', 'SPU 07105', 'SPU 07105', '110', 'Rutagumirwa, S (Dr)', '#00B894'),
    ('BSc SP 1B', 'G2', 4, '13:00', '14:00', 'Tutorial', 'SPU 07104', 'SPU 07104', '345', 'Mwombeki, G (Dr)', '#FD79A8'),
    ('BSc SP 1B', 'G2', 4, '19:00', '20:00', 'Tutorial', 'SPU 07103', 'SPU 07103', '217', 'Busunzu, T (Mr)', '#E84393'),
    ('BSc SP 1B', 'G2', 5, '08:00', '09:00', 'Tutorial', 'EFU 07102', 'EFU 07102', '210', 'Luwago, W (Ms)', '#E17055'),
    ('BSc SP 1B', 'G2', 5, '09:00', '10:00', 'Tutorial', 'SPU 07102', 'SPU 07102', '119', 'Luwago, W (Ms)', '#E17055'),
    ('BSc SP 1B', 'G3', 1, '14:00', '15:00', 'Tutorial', 'SPU 07101', 'Principles of Social Protection', '116', 'Rwegasira, N (Ms)', '#A29BFE'),
    ('BSc SP 1B', 'G3', 3, '09:00', '10:00', 'Tutorial', 'SPU 07106', 'SPU 07106', '215', 'Kayemba, R (Mr)', '#00CEC9'),
    ('BSc SP 1B', 'G3', 3, '11:00', '12:00', 'Tutorial', 'SPU 07102', 'SPU 07102', '110', 'Kaunga, D (Mr)', '#E17055'),
    ('BSc SP 1B', 'G3', 3, '14:00', '15:00', 'Tutorial', 'SPU 07105', 'SPU 07105', '211', 'Rutagumirwa, S (Dr)', '#00B894'),
    ('BSc SP 1B', 'G3', 4, '12:00', '13:00', 'Tutorial', 'SPU 07104', 'SPU 07104', '336', 'Mwombeki, G (Dr)', '#FD79A8'),
    ('BSc SP 1B', 'G3', 4, '20:00', '21:00', 'Tutorial', 'SPU 07103', 'SPU 07103', '219', 'Busunzu, T (Mr)', '#E84393'),
    ('BSc SP 1B', 'G4', 1, '13:00', '14:00', 'Tutorial', 'SPU 07101', 'Principles of Social Protection', '116', 'Rwegasira, N (Ms)', '#A29BFE'),
    ('BSc SP 1B', 'G4', 2, '16:00', '17:00', 'Tutorial', 'SPU 07104', 'SPU 07104', '212', 'Mwombeki, G (Dr)', '#FD79A8'),
    ('BSc SP 1B', 'G4', 2, '20:00', '21:00', 'Tutorial', 'SPU 07103', 'SPU 07103', '216', 'Busunzu, T (Mr)', '#E84393'),
    ('BSc SP 1B', 'G4', 3, '10:00', '11:00', 'Tutorial', 'SPU 07106', 'SPU 07106', '112', 'Kayemba, R (Mr)', '#00CEC9'),
    ('BSc SP 1B', 'G4', 4, '11:00', '12:00', 'Tutorial', 'SPU 07102', 'SPU 07102', '216', 'Luwago, W (Ms)', '#E17055'),
    ('BSc SP 1B', 'G4', 5, '13:00', '14:00', 'Tutorial', 'SPU 07105', 'SPU 07105', '214', 'Rutagumirwa, S (Dr)', '#00B894');

-- 2. Upsert timetable versions & mark v1.15 (versionCode 16) as optional latest
INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version, update_url)
VALUES
    ('BCS 2', 2, 'Added full BCS Year 2 module names & Optional labels (v1.15)', 1, 16, 'PASTE_YOUR_V1_15_APK_URL_HERE'),
    ('BSc SP 1B', 2, 'Aligned BSc SP 1B Fri 08:00 G2 to DraftTHREE PDF (v1.15)', 1, 16, 'PASTE_YOUR_V1_15_APK_URL_HERE')
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = EXCLUDED.change_summary,
    min_app_version = 1,
    latest_app_version = GREATEST(public.timetable_versions.latest_app_version, 16),
    update_url = EXCLUDED.update_url,
    updated_at = NOW();

UPDATE public.timetable_versions
SET min_app_version = 1,
    latest_app_version = GREATEST(latest_app_version, 16),
    update_url = 'PASTE_YOUR_V1_15_APK_URL_HERE',
    updated_at = NOW();

-- 3. Publish v1.15 (versionCode 16) changelog to public.app_releases
INSERT INTO public.app_releases (version_code, version_name, title, changes_summary, released_at, download_url)
VALUES (
    16,
    '1.15',
    'IFM DraftTHREE Verification & BCS Year 2 Module Names',
    'Verified all 7 IFM DraftTHREE department timetables, added full module titles (including Optional tags) for BCS Year 2, and aligned BSc SP 1B with the official DraftTHREE PDF.',
    '27 Nov 2026',
    'PASTE_YOUR_V1_15_APK_URL_HERE'
)
ON CONFLICT (version_code) DO UPDATE SET
    version_name = EXCLUDED.version_name,
    title = EXCLUDED.title,
    changes_summary = EXCLUDED.changes_summary,
    released_at = EXCLUDED.released_at,
    download_url = COALESCE(NULLIF(EXCLUDED.download_url, ''), public.app_releases.download_url);

-- 4. Notify all users across all versions that optional v1.15 update is live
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
    'update_v1_15_optional_release',
    'App Update v1.15 Available (Optional)',
    'Timetable Reminder v1.15 is now available! All 7 IFM DraftTHREE department timetables are verified, BCS Year 2 now displays full module names (with Optional indicators), and BSc SP 1B is synced to the latest PDF. Your current version will continue working normally—update anytime from App Updates.',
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
