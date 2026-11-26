-- ============================================================================
-- Timetable Reminder v1.15 Live Catalog Sync & v1.13 Release Migration
-- Adds:
--   1. UDSM (University of Dar es Salaam — UDBS / Mlimani Campus)
--      Course: BCom Accounting (Bachelor of Commerce in Accounting) — Year 2
--      Stream: BCom Accounting 2 [12 sessions: 6 Lectures + 6 Tutorials]
--   2. MoCU (Moshi Co-operative University — Main Campus)
--      Course: LL.B (Bachelor of Laws) — Year 2
--      Stream: LL.B II [16 Lectures]
--   3. Optional App Update v1.13 (versionCode 14) changelog & notification
-- Safe & idempotent on any live database (does not force update prompts).
-- ============================================================================

BEGIN;

-- 1. Upsert new programmes
INSERT INTO public.programs (stream, university, campus, course, course_name, year_level, stream_label, available_groups, is_active)
VALUES
    ('BCom Accounting 2', 'UDSM', 'UDBS / Mlimani Campus', 'BCom Accounting', 'Bachelor of Commerce in Accounting', 2, 'BCom Accounting 2', ARRAY['ALL']::TEXT[], TRUE),
    ('LL.B II', 'MoCU', 'Main Campus', 'LL.B', 'Bachelor of Laws', 2, 'LL.B II', ARRAY['ALL']::TEXT[], TRUE)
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
DELETE FROM public.timetables WHERE stream IN ('BCom Accounting 2', 'LL.B II');

INSERT INTO public.timetables (stream, group_name, day_of_week, start_time, end_time, type, course_code, course_name, room, lecturer, color_hex)
VALUES
    -- UDSM BCom Accounting 2 — 12 sessions
    ('BCom Accounting 2', 'ALL', 1, '10:00', '11:00', 'Tutorial', 'AC 204', 'Accounting Theory', 'A108', '', '#6C5CE7'),
    ('BCom Accounting 2', 'ALL', 2, '11:00', '13:00', 'Lecture', 'EC 219', 'Econometrics', 'YOMBO 5', '', '#0984E3'),
    ('BCom Accounting 2', 'ALL', 2, '14:00', '15:00', 'Tutorial', 'HR 200', 'Organization Behaviour', 'A 4', '', '#00B894'),
    ('BCom Accounting 2', 'ALL', 2, '17:00', '18:00', 'Tutorial', 'AC 203', 'Accounting Systems and Data Analytics', 'ALRC', '', '#E17055'),
    ('BCom Accounting 2', 'ALL', 3, '11:00', '12:00', 'Tutorial', 'EC 219', 'Econometrics', 'SR5', '', '#0984E3'),
    ('BCom Accounting 2', 'ALL', 3, '16:00', '17:00', 'Tutorial', 'AC 200', 'Managerial Accounting', 'ALRA', '', '#FD79A8'),
    ('BCom Accounting 2', 'ALL', 3, '18:00', '20:00', 'Lecture', 'HR 200', 'Organization Behaviour', 'THEATRE 2', '', '#00B894'),
    ('BCom Accounting 2', 'ALL', 4, '13:00', '15:00', 'Lecture', 'AC 201', 'Intermediate Accounting', 'YOMBO 2', '', '#00CEC9'),
    ('BCom Accounting 2', 'ALL', 4, '19:00', '20:00', 'Tutorial', 'AC 201', 'Intermediate Accounting', 'PB 07', '', '#00CEC9'),
    ('BCom Accounting 2', 'ALL', 5, '07:00', '09:00', 'Lecture', 'AC 204', 'Accounting Theory', 'NKRUMAH', '', '#6C5CE7'),
    ('BCom Accounting 2', 'ALL', 5, '09:00', '11:00', 'Lecture', 'AC 203', 'Accounting Systems and Data Analytics', 'THEATRE 2', '', '#E17055'),
    ('BCom Accounting 2', 'ALL', 5, '17:00', '19:00', 'Lecture', 'AC 200A', 'Managerial Accounting', 'THEATRE 2', '', '#FD79A8'),

    -- MoCU LL.B II — 16 Lectures
    ('LL.B II', 'ALL', 1, '09:20', '10:20', 'Lecture', 'LAW 211', 'Land Law I', 'LECTURE ROOM 1 - WAZALENDO COMPLEX', 'MR. MWIGAMBA E., MS. MWANTONA N.', '#6C5CE7'),
    ('LL.B II', 'ALL', 1, '15:10', '16:10', 'Lecture', 'LAW 216', 'Public International Law', 'LECTURE ROOM 1 - WAZALENDO COMPLEX', 'MR. ABAYO G.', '#FD79A8'),
    ('LL.B II', 'ALL', 1, '18:40', '19:40', 'Lecture', 'LAW 219', 'Insurance Law', 'LECTURE THEATRE 4', 'MS. NDALAHWA C.', '#A29BFE'),
    ('LL.B II', 'ALL', 2, '08:10', '10:20', 'Lecture', 'LAW 215', 'Criminal Procedure I', 'LECTURE ROOM 5 - WAZALENDO COMPLEX', 'MR. MWAKISIKI E.', '#00CEC9'),
    ('LL.B II', 'ALL', 2, '17:30', '19:40', 'Lecture', 'LAW 214', 'Environmental Law', 'LECTURE THEATRE 3', 'MS. RAMLA M.', '#E17055'),
    ('LL.B II', 'ALL', 3, '07:00', '09:10', 'Lecture', 'LAW 218', 'International Trade Finance and Investment Law', 'LECTURE THEATRE 2', 'MR. ABAYO G.', '#FDCB6E'),
    ('LL.B II', 'ALL', 3, '11:40', '12:40', 'Lecture', 'LAW 213', 'Law of Torts', 'LECTURE THEATRE 1', 'DR. NKUHI M., MS. MAGRETH N.', '#0984E3'),
    ('LL.B II', 'ALL', 3, '12:50', '15:00', 'Lecture', 'LAW 219', 'Insurance Law', 'LECTURE THEATRE 1', 'MS. NDALAHWA C.', '#A29BFE'),
    ('LL.B II', 'ALL', 4, '07:00', '08:00', 'Lecture', 'LAW 215', 'Criminal Procedure I', 'LECTURE THEATRE 2', 'MR. MWAKISIKI E.', '#00CEC9'),
    ('LL.B II', 'ALL', 4, '08:10', '10:20', 'Lecture', 'LAW 211', 'Land Law I', 'LECTURE THEATRE 2', 'MR. MWIGAMBA E., MS. MWANTONA N.', '#6C5CE7'),
    ('LL.B II', 'ALL', 4, '10:30', '11:30', 'Lecture', 'LAW 214', 'Environmental Law', 'LECTURE THEATRE 4', 'MS. RAMLA M.', '#E17055'),
    ('LL.B II', 'ALL', 4, '17:30', '19:40', 'Lecture', 'LAW 216', 'Public International Law', 'LECTURE ROOM 4 - WAZALENDO COMPLEX', 'MR. ABAYO G.', '#FD79A8'),
    ('LL.B II', 'ALL', 5, '09:20', '11:30', 'Lecture', 'LAW 213', 'Law of Torts', 'LECTURE THEATRE 3', 'DR. NKUHI M., MS. MAGRETH N.', '#0984E3'),
    ('LL.B II', 'ALL', 5, '15:10', '16:10', 'Lecture', 'LAW 212', 'Law of Evidence I', 'SOKOINE LECTURE THEATRE', 'MR. KITANG’ITA H.D.', '#00B894'),
    ('LL.B II', 'ALL', 5, '16:20', '18:30', 'Lecture', 'LAW 212', 'Law of Evidence I', 'NYERERE HALL', 'MR. KITANG’ITA H.D.', '#00B894'),
    ('LL.B II', 'ALL', 5, '18:40', '19:40', 'Lecture', 'LAW 218', 'International Trade Finance and Investment Law', 'NYERERE HALL', 'MR. ABAYO G.', '#FDCB6E');

-- 3. Upsert timetable versions & mark v1.13 (versionCode 14) as optional latest
INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version, update_url)
VALUES
    ('BCom Accounting 2', 1, 'Added UDSM UDBS / Mlimani Campus BCom Accounting Year 2', 1, 14, ''),
    ('LL.B II', 1, 'Added MoCU Main Campus LL.B Year 2 (LL.B II)', 1, 14, '')
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = EXCLUDED.change_summary,
    min_app_version = 1,
    latest_app_version = GREATEST(public.timetable_versions.latest_app_version, 14),
    updated_at = NOW();

UPDATE public.timetable_versions
SET min_app_version = 1,
    latest_app_version = GREATEST(latest_app_version, 14),
    updated_at = NOW();

-- 4. Publish v1.13 (versionCode 14) changelog to public.app_releases
INSERT INTO public.app_releases (version_code, version_name, title, changes_summary, released_at, download_url)
VALUES
    (
        14,
        '1.13',
        'UDSM BCom Accounting & MoCU LL.B II Timetables',
        'Added University of Dar es Salaam (UDSM — UDBS / Mlimani Campus Bachelor of Commerce in Accounting Year 2) and added LL.B II (Bachelor of Laws Year 2) under Moshi Co-operative University (MoCU — Main Campus).',
        '26 Nov 2026',
        ''
    )
ON CONFLICT (version_code) DO UPDATE SET
    version_name = EXCLUDED.version_name,
    title = EXCLUDED.title,
    changes_summary = EXCLUDED.changes_summary,
    released_at = EXCLUDED.released_at,
    download_url = COALESCE(NULLIF(EXCLUDED.download_url, ''), public.app_releases.download_url);

-- 5. Notify all users across all versions that optional v1.13 update is live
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
    'update_v1_13_udsm_mocu_llb2_release',
    'App Update v1.13 Available (Optional)',
    'A new update (v1.13) has been applied with University of Dar es Salaam (UDSM — BCom Accounting Year 2) and Moshi Co-operative University (MoCU — LL.B II). Your current version will continue working smoothly, and you can update anytime via the App Updates card inside the app.',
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
