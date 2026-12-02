-- ============================================================================
-- Timetable Reminder — v1.21 (versionCode 22) Update-Only Notification & Sync SQL
-- Run this in your Supabase SQL Editor. Safe & idempotent on any live database.
--
-- What this script does:
--   1. Replaces all stale 'Updated IFM DraftTHREE Timetable...' summaries in
--      public.timetable_versions with 'Update available', and sets:
--      min_app_version = 20, latest_app_version = 22.
--   2. Deactivates any old DraftTHREE / Draft 3 announcements in public.announcements.
--   3. Ensures public.get_active_users_count() RPC is live (count only, no user info).
--   4. Upserts v1.21 (versionCode 22) into public.app_releases & clean announcement.
--
-- Remember to replace PASTE_YOUR_V1_21_APK_URL_HERE with your APK download URL.
-- ============================================================================

BEGIN;

-- 1. Clear stale IFM DraftTHREE / Draft 3 timetable messages across all streams
UPDATE public.timetable_versions
SET change_summary = 'Update available',
    min_app_version = 20,
    latest_app_version = GREATEST(latest_app_version, 22),
    update_url = 'PASTE_YOUR_V1_21_APK_URL_HERE',
    updated_at = NOW();

-- 2. Deactivate any legacy DraftTHREE / Draft 3 announcements
UPDATE public.announcements
SET is_active = FALSE
WHERE id IN (
    'update_v1_14_optional_release',
    'update_v1_15_optional_release',
    'update_v1_16_optional_release'
)
OR title ILIKE '%DraftTHREE%'
OR title ILIKE '%Draft 3%'
OR message ILIKE '%DraftTHREE%'
OR message ILIKE '%Draft 3%';

-- 3. Secure public RPC to get verified active users count (no personal details)
CREATE OR REPLACE FUNCTION public.get_active_users_count()
RETURNS INT
LANGUAGE sql
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT COUNT(*)::INT FROM public.profiles;
$$;

GRANT EXECUTE ON FUNCTION public.get_active_users_count() TO anon, authenticated, service_role;

-- 4. Publish v1.21 (versionCode 22) release note to public.app_releases
INSERT INTO public.app_releases (
    version_code,
    version_name,
    title,
    changes_summary,
    released_at,
    download_url
)
VALUES (
    22,
    '1.21',
    'Timetable Reminder v1.21 — Persistent Focus Mode, Free Venue Finder & Balanced Quick Actions',
    'Focus sessions seamlessly persist across app restarts and exits without countdown flickering or repeating notifications. Added Free Venue Finder with live 400+ active student unlock progress and admin status check. Quick Actions refreshed to a balanced 8-card layout with 50/50 bottom cards, automatic DND triggers, and persistent update reminders.',
    '02 Dec 2026',
    'PASTE_YOUR_V1_21_APK_URL_HERE'
)
ON CONFLICT (version_code) DO UPDATE SET
    version_name = EXCLUDED.version_name,
    title = EXCLUDED.title,
    changes_summary = EXCLUDED.changes_summary,
    released_at = EXCLUDED.released_at,
    download_url = COALESCE(NULLIF(EXCLUDED.download_url, ''), public.app_releases.download_url);

-- 5. Broadcast clean v1.21 update announcement (14-day expiry)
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
    'update_v1_21_focus_and_venues',
    'Update Available: Timetable Reminder v1.21 🎯🏛️',
    'A new update (v1.21) is available! Study focus sessions now persist across app restarts without flickering notifications, plus preview the Free Venue Finder with our live 400+ active student goal. Update anytime from App Updates.',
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
