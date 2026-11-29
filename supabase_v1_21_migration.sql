-- ============================================================================
-- Timetable Reminder v1.21 Release Migration: v1.16 (versionCode 17)
-- Updates:
--   1. Announces v1.16 (WhatsApp-Style Notification Statuses + Animations)
--   2. Updates timetable_versions.latest_app_version to 17 (optional update)
--   3. Publishes v1.16 changelog entry to public.app_releases
-- Safe & idempotent on any live database (does not force update prompts).
-- Replace PASTE_YOUR_V1_16_APK_URL_HERE with your direct APK download URL.
-- ============================================================================

BEGIN;

-- 1. Update latest optional app version across all tracked timetable streams
UPDATE public.timetable_versions
SET min_app_version = 1,
    latest_app_version = GREATEST(latest_app_version, 17),
    update_url = 'PASTE_YOUR_V1_16_APK_URL_HERE',
    updated_at = NOW();

-- 2. Publish v1.16 (versionCode 17) release note to public.app_releases
INSERT INTO public.app_releases (version_code, version_name, title, changes_summary, released_at, download_url)
VALUES (
    17,
    '1.16',
    'WhatsApp-Style Notification Statuses & Smooth Animations',
    'Added interactive WhatsApp-style Notification Status Stories grouped by category above the News Ticker with live online sync, full offline caching, segmented progress rings, and smooth spring opening/closing & swipe-to-dismiss animations.',
    '29 Nov 2026',
    'PASTE_YOUR_V1_16_APK_URL_HERE'
)
ON CONFLICT (version_code) DO UPDATE SET
    version_name = EXCLUDED.version_name,
    title = EXCLUDED.title,
    changes_summary = EXCLUDED.changes_summary,
    released_at = EXCLUDED.released_at,
    download_url = COALESCE(NULLIF(EXCLUDED.download_url, ''), public.app_releases.download_url);

-- 3. Broadcast v1.16 optional update announcement to all users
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
    'update_v1_16_optional_release',
    'New Status Updates Feature in v1.16 ✨',
    'Timetable Reminder v1.16 (versionCode 17) is out now! Browse campus announcements, app updates, urgent alerts, and today''s live classes in our new WhatsApp-style Status Stories right above the News Ticker—complete with offline caching and smooth story animations. Update anytime from App Updates!',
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
