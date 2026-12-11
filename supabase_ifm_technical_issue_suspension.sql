-- ============================================================================
-- Timetable Reminder — Temporary Technical Issue Suspension for IFM
-- Temporarily clears IFM timetables/tests and broadcasts a technical notice.
-- ============================================================================

BEGIN;

-- 1. Remove active IFM timetable and test rows temporarily
DELETE FROM public.timetables
WHERE stream IN (SELECT stream FROM public.programs WHERE university = 'IFM');

-- 2. Broadcast technical issue announcement to all IFM students
INSERT INTO public.announcements (
    id, title, message, priority, target_university, target_stream,
    created_at_millis, expires_at_millis, is_active
)
VALUES (
    'ifm_technical_issue_notice_dec_2026',
    'Timetable Temporary Suspension - Technical Issue ⚠️',
    'Dear IFM Students,

We have encountered a temporary technical issue regarding the scheduling system and timetable data feeds. 

As a precautionary measure, IFM timetables and test schedules have been temporarily suspended while our engineering team resolves the issue. Your regular schedules and test slots will be restored shortly once verification is complete. 

We apologize for any inconvenience caused and appreciate your patience.',
    'HIGH',
    'IFM',
    'ALL',
    (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT,
    (EXTRACT(EPOCH FROM TIMESTAMPTZ '2026-12-25 23:59:59+03:00') * 1000)::BIGINT,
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

-- 3. Bump timetable_versions for IFM streams to trigger instant client refresh
INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version, update_url)
SELECT
    p.stream,
    15,
    'Timetable Temporarily Suspended - Technical Issue',
    COALESCE((SELECT MAX(min_app_version) FROM public.timetable_versions), 20),
    COALESCE((SELECT MAX(latest_app_version) FROM public.timetable_versions), 23),
    COALESCE((SELECT NULLIF(MAX(update_url), '') FROM public.timetable_versions), '')
FROM public.programs p
WHERE p.university = 'IFM'
ON CONFLICT (stream) DO UPDATE SET
    version = timetable_versions.version + 1,
    change_summary = 'Timetable Temporarily Suspended - Technical Issue',
    updated_at = NOW();

COMMIT;
