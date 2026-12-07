-- ============================================================================
-- Timetable Reminder — Configurable Minimum App Version & Clean Update SQL
-- Run this in your Supabase SQL Editor. Safe & idempotent on any live database.
--
-- How minimum app version works:
--   - Any user whose installed versionCode < v_min_app_version sees the
--     persistent "New Update Available" popup on every launch (with "Update Now"
--     or "Later" to continue using their current version).
--   - Example: If latest APK is 22 (v1.21):
--       * Set v_min_app_version := 20  -> users on 19 or lower get the popup; 20–21 don't.
--       * Set v_min_app_version := 22  -> ALL users below v1.21 (22) get the popup.
-- ============================================================================

BEGIN;

DO $$
DECLARE
    v_min_app_version    INT  := 20;  -- <-- SET YOUR MINIMUM APP VERSION CODE HERE
    v_latest_app_version INT  := 22;  -- <-- Latest APK versionCode (v1.21 = 22)
    v_update_url         TEXT := 'PASTE_YOUR_V1_21_APK_URL_HERE';
BEGIN
    -- 1. Set minimum/latest app version across all streams & clear stale DraftTHREE messages
    UPDATE public.timetable_versions
    SET change_summary     = 'Update available',
        min_app_version    = v_min_app_version,
        latest_app_version = GREATEST(latest_app_version, v_latest_app_version),
        update_url         = v_update_url,
        updated_at         = NOW();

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

    -- 3. Upsert v1.21 (versionCode 22) release note to public.app_releases
    INSERT INTO public.app_releases (
        version_code,
        version_name,
        title,
        changes_summary,
        released_at,
        download_url
    )
    VALUES (
        v_latest_app_version,
        '1.21',
        'Timetable Reminder v1.21 — Persistent Focus Mode, Free Venue Finder & Balanced Quick Actions',
        'Focus sessions seamlessly persist across app restarts and exits without countdown flickering or repeating notifications. Added Free Venue Finder with live 400+ active student unlock progress and admin status check. Quick Actions refreshed to a balanced 8-card layout with 50/50 bottom cards, automatic DND triggers, and persistent update reminders.',
        '02 Dec 2026',
        v_update_url
    )
    ON CONFLICT (version_code) DO UPDATE SET
        version_name    = EXCLUDED.version_name,
        title           = EXCLUDED.title,
        changes_summary = EXCLUDED.changes_summary,
        released_at     = EXCLUDED.released_at,
        download_url    = COALESCE(NULLIF(EXCLUDED.download_url, ''), public.app_releases.download_url);

    -- 4. Broadcast clean Update Available announcement (14-day expiry)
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
        title             = EXCLUDED.title,
        message           = EXCLUDED.message,
        priority          = EXCLUDED.priority,
        target_university = EXCLUDED.target_university,
        target_stream     = EXCLUDED.target_stream,
        created_at_millis = EXCLUDED.created_at_millis,
        expires_at_millis = EXCLUDED.expires_at_millis,
        is_active         = TRUE;
END $$;

-- 5. Secure public RPC for live active user count (count only, no personal info)
CREATE OR REPLACE FUNCTION public.get_active_users_count()
RETURNS INT
LANGUAGE sql
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT COUNT(*)::INT FROM public.profiles;
$$;

GRANT EXECUTE ON FUNCTION public.get_active_users_count() TO anon, authenticated, service_role;

COMMIT;
