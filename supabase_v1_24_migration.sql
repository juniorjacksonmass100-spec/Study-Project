-- ============================================================================
-- Timetable Reminder — v1.18 (versionCode 19) Supabase Cloud Migration
-- Run this in Supabase SQL Editor. Safe & idempotent on any live database.
--
-- Includes:
--   1. Global timetable_versions bump across ALL streams to latest_app_version = 19
--   2. Public app_releases entry for v1.18 (versionCode = 19)
--   3. Broadcast announcement for v1.18 features (Priority DND Focus Mode, Course Tagging & 2-Column Quick Actions)
--
-- Remember to replace PASTE_YOUR_V1_18_APK_URL_HERE with your APK download URL.
-- ============================================================================

BEGIN;

-- 1. Update latest app version across all tracked timetable streams
UPDATE public.timetable_versions
SET min_app_version = 1,
    latest_app_version = GREATEST(latest_app_version, 19),
    update_url = 'PASTE_YOUR_V1_18_APK_URL_HERE',
    updated_at = NOW();

-- 2. Publish v1.18 (versionCode 19) release note to public.app_releases
INSERT INTO public.app_releases (
    version_code,
    version_name,
    title,
    changes_summary,
    released_at,
    download_url
)
VALUES (
    19,
    '1.18',
    'Timetable Reminder v1.18 — Priority DND Focus Mode & Perfect Quick Actions',
    'Integrated active Priority Do Not Disturb (DND) mode during Focus Sessions, course/lecture tagging with cute congratulatory celebration banners, 1-tap "Focus on this subject" shortcuts inside every timetable session card, and a fully balanced 2-column Quick Actions grid with zero vacant gaps.',
    '02 Dec 2026',
    'PASTE_YOUR_V1_18_APK_URL_HERE'
)
ON CONFLICT (version_code) DO UPDATE SET
    version_name = EXCLUDED.version_name,
    title = EXCLUDED.title,
    changes_summary = EXCLUDED.changes_summary,
    released_at = EXCLUDED.released_at,
    download_url = COALESCE(NULLIF(EXCLUDED.download_url, ''), public.app_releases.download_url);

-- 3. Broadcast v1.18 optional update announcement to all users (14-day expiry)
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
    'update_v1_18_focus_dnd_release',
    'Focus Mode with Priority DND is Here! 🎯✨',
    'Timetable Reminder v1.18 (versionCode 19) is out now! Focus Sessions now automatically activate Priority Do Not Disturb (DND) on your phone, celebrate your completed study goals with cute praise, and let you jump straight into studying any class with new 1-tap "Focus on this subject" buttons right inside your timetable! Update today from App Updates.',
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
