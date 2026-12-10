-- ============================================================================
-- StudySync Supabase FCM & Push Trigger Wipe Script
-- Safe to run multiple times in Supabase SQL Editor.
-- Preserves all user accounts, timetables, announcements, streaks & feedback.
-- ============================================================================

-- 1) Dynamically drop ANY trigger on public.announcements related to FCM / webhooks / http_request
DO $$
DECLARE
    trig RECORD;
BEGIN
    FOR trig IN
        SELECT t.tgname,
               p.proname AS func_name,
               ns.nspname AS func_schema,
               pg_get_triggerdef(t.oid) AS trig_def
        FROM pg_trigger t
        JOIN pg_class c ON c.oid = t.tgrelid
        JOIN pg_namespace n ON n.oid = c.relnamespace
        JOIN pg_proc p ON p.oid = t.tgfoid
        JOIN pg_namespace ns ON ns.oid = p.pronamespace
        WHERE n.nspname = 'public'
          AND c.relname = 'announcements'
          AND NOT t.tgisinternal
          AND (
              t.tgname ILIKE '%fcm%'
              OR t.tgname ILIKE '%push%'
              OR t.tgname ILIKE '%webhook%'
              OR p.proname ILIKE '%fcm%'
              OR p.proname ILIKE '%push%'
              OR p.proname ILIKE '%http_request%'
              OR pg_get_triggerdef(t.oid) ILIKE '%push-announcement-fcm%'
              OR pg_get_triggerdef(t.oid) ILIKE '%fcm%'
          )
    LOOP
        EXECUTE format('DROP TRIGGER IF EXISTS %I ON public.announcements;', trig.tgname);
        IF trig.func_schema = 'public' THEN
            EXECUTE format('DROP FUNCTION IF EXISTS public.%I() CASCADE;', trig.func_name);
        END IF;
    END LOOP;
END $$;

-- 2) Drop any Supabase Database Webhook rows targeting push-announcement-fcm (if pg_net / supabase_functions exists)
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.tables
        WHERE table_schema = 'supabase_functions'
          AND table_name = 'hooks'
    ) THEN
        EXECUTE 'DELETE FROM supabase_functions.hooks WHERE hook_table_id::text ILIKE ''%announcements%'' OR request_url ILIKE ''%fcm%'';';
    END IF;
EXCEPTION
    WHEN undefined_table OR insufficient_privilege THEN
        -- Standard Database Webhooks can also be deleted via Dashboard -> Database -> Webhooks
        NULL;
END $$;

-- 3) Remove FCM index and device token columns added to public.profiles
DROP INDEX IF EXISTS public.idx_profiles_fcm_stream;

ALTER TABLE public.profiles
    DROP COLUMN IF EXISTS fcm_token,
    DROP COLUMN IF EXISTS fcm_updated_at_millis;
