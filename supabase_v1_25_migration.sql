-- ============================================================================
-- Timetable Reminder — v1.19 (versionCode 20) Supabase Cloud Migration
-- Run this in Supabase SQL Editor. Safe & idempotent on any live database.
--
-- Includes:
--   1. Global timetable_versions bump across ALL streams to latest_app_version = 20 & min_app_version = 20
--   2. Public app_releases entry for v1.19 (versionCode = 20)
--   3. Broadcast announcement for v1.19 (Do Not Disturb permission registration fix)
--
-- Remember to replace PASTE_YOUR_V1_19_APK_URL_HERE with your APK download URL.
-- ============================================================================

BEGIN;

-- 1. Update minimum and latest app version across all tracked timetable streams to trigger forced update popup
UPDATE public.timetable_versions
SET min_app_version = 20,
    latest_app_version = GREATEST(latest_app_version, 20),
    update_url = 'PASTE_YOUR_V1_19_APK_URL_HERE',
    updated_at = NOW();

-- 2. Publish v1.19 (versionCode 20) release note to public.app_releases
INSERT INTO public.app_releases (
    version_code,
    version_name,
    title,
    changes_summary,
    released_at,
    download_url
)
VALUES (
    20,
    '1.19',
    'Timetable Reminder v1.19 — Do Not Disturb System Integration Fix',
    'Registered the required Notification Policy Access permission in app manifest so Timetable Reminder correctly appears in Android system settings for automatic Do Not Disturb mode during Focus Sessions.',
    '02 Dec 2026',
    'PASTE_YOUR_V1_19_APK_URL_HERE'
)
ON CONFLICT (version_code) DO UPDATE SET
    version_name = EXCLUDED.version_name,
    title = EXCLUDED.title,
    changes_summary = EXCLUDED.changes_summary,
    released_at = EXCLUDED.released_at,
    download_url = COALESCE(NULLIF(EXCLUDED.download_url, ''), public.app_releases.download_url);

-- 3. Broadcast v1.19 update announcement to all users (14-day expiry)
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
    'update_v1_19_dnd_permission_fix',
    'Focus Mode DND Access Fix in v1.19 🌙✨',
    'Timetable Reminder v1.19 (versionCode 20) is out now! Fixed system policy access registration so Timetable Reminder now properly appears in your Android Do Not Disturb permission settings for seamless automatic silence during study focus sessions. Update today from App Updates!',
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
