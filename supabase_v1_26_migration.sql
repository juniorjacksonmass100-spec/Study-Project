-- ============================================================================
-- Timetable Reminder — v1.21 (versionCode 22) Supabase Cloud Migration
-- Run this in your Supabase SQL Editor. Safe & idempotent on any live database.
--
-- Includes:
--   1. Global timetable_versions update: latest_app_version = 22 & min_app_version = 20
--      (Prompts all users on older versions while letting them cancel and keep using)
--   2. Secure public RPC public.get_active_users_count() returning live student count
--      (Exposes only the verified total count, never student personal info)
--   3. Public app_releases entry for v1.21 (versionCode 22)
--   4. Broadcast announcement for v1.21 (Persistent Focus Mode & Free Venue Finder)
--
-- Remember to replace PASTE_YOUR_V1_21_APK_URL_HERE with your APK download URL.
-- ============================================================================

BEGIN;

-- 1. Update minimum/latest app version & replace stale DraftTHREE timetable summaries with 'Update available'
UPDATE public.timetable_versions
SET change_summary = 'Update available',
    min_app_version = 20,
    latest_app_version = GREATEST(latest_app_version, 22),
    update_url = 'PASTE_YOUR_V1_21_APK_URL_HERE',
    updated_at = NOW();

-- 1b. Deactivate any legacy DraftTHREE / Draft 3 timetable announcements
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

-- 2. Secure public RPC to get verified student count for Free Venue Finder threshold
CREATE OR REPLACE FUNCTION public.get_active_users_count()
RETURNS INT
LANGUAGE sql
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT COUNT(*)::INT FROM public.profiles;
$$;

GRANT EXECUTE ON FUNCTION public.get_active_users_count() TO anon, authenticated, service_role;

-- 3. Publish v1.21 (versionCode 22) release note to public.app_releases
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

-- 4. Broadcast v1.21 update announcement to all users (14-day expiry)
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
    'Focus Continuity & Free Venue Finder in v1.21 🎯🏛️',
    'Timetable Reminder v1.21 is out! Study focus sessions now seamlessly survive app restarts without notification flickering or repetitive alerts. Plus, preview the new Free Venue Finder with our live 400+ active IFM students community goal counter and check out the refreshed Quick Actions layout! Update anytime from App Updates.',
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
