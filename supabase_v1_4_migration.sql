-- ============================================================================
-- Timetable Reminder v1.4 Non-Destructive Schema Upgrade
-- Live News Ticker Banner, Admin Broadcasts & Realtime Subscriptions
-- Safe to run on top of v1.3 database (preserves all users, timetables & check-ins).
-- ============================================================================

-- 1. Admin Campus News & Announcements Table
CREATE TABLE IF NOT EXISTS public.announcements (
    id TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    message TEXT NOT NULL DEFAULT '',
    priority TEXT NOT NULL DEFAULT 'NORMAL', -- 'URGENT' or 'NORMAL'
    target_university TEXT NOT NULL DEFAULT 'ALL',
    target_stream TEXT NOT NULL DEFAULT 'ALL',
    created_at_millis BIGINT NOT NULL DEFAULT (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT,
    expires_at_millis BIGINT NOT NULL DEFAULT 0, -- 0 = does not expire
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_announcements_active_created
    ON public.announcements (is_active, created_at_millis DESC);

ALTER TABLE public.announcements ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Public read active announcements" ON public.announcements;
DROP POLICY IF EXISTS "Admin manage announcements" ON public.announcements;

CREATE POLICY "Public read active announcements"
    ON public.announcements FOR SELECT
    USING (is_active = TRUE);

CREATE POLICY "Admin manage announcements"
    ON public.announcements FOR ALL
    USING (
        EXISTS (
            SELECT 1 FROM public.profiles
            WHERE profiles.id = auth.uid() AND profiles.role = 'admin'
        )
    )
    WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.profiles
            WHERE profiles.id = auth.uid() AND profiles.role = 'admin'
        )
    );

-- 2. Enable Instant WebSocket Realtime Broadcasts on public.announcements
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_publication_tables
        WHERE pubname = 'supabase_realtime'
          AND schemaname = 'public'
          AND tablename = 'announcements'
    ) THEN
        ALTER PUBLICATION supabase_realtime ADD TABLE public.announcements;
    END IF;
END $$;

-- 3. Phone Registration (No SMS OTP) & Terms Consent Columns on public.profiles
ALTER TABLE public.profiles
    ADD COLUMN IF NOT EXISTS phone_number TEXT NOT NULL DEFAULT '';

ALTER TABLE public.profiles
    ADD COLUMN IF NOT EXISTS terms_accepted_at_millis BIGINT NOT NULL DEFAULT 0;

-- Auto-confirm synthetic phone-alias accounts (p_<digits>@phone.studysync.app)
-- so new phone-registered students sign in immediately with zero SMS OTP cost
-- while legacy email users keep standard email behavior.
CREATE OR REPLACE FUNCTION public.auto_confirm_phone_alias_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = auth, public
AS $$
BEGIN
    IF NEW.email IS NOT NULL AND NEW.email LIKE 'p_%@phone.studysync.app' THEN
        NEW.email_confirmed_at := COALESCE(NEW.email_confirmed_at, NOW());
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_auto_confirm_phone_alias_user ON auth.users;
CREATE TRIGGER trg_auto_confirm_phone_alias_user
    BEFORE INSERT ON auth.users
    FOR EACH ROW
    EXECUTE FUNCTION public.auto_confirm_phone_alias_user();

-- 4. User-Owned Daily Routines Table (Cloud Synced, No Built-In Defaults Required)
CREATE TABLE IF NOT EXISTS public.user_routines (
    id TEXT PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    category TEXT NOT NULL DEFAULT 'Personal',
    day_of_week INT NOT NULL DEFAULT 0,
    start_time TEXT NOT NULL,
    end_time TEXT NOT NULL,
    priority TEXT NOT NULL DEFAULT 'MEDIUM',
    sound_key TEXT NOT NULL DEFAULT 'sound_morning_chime',
    is_completed BOOLEAN NOT NULL DEFAULT FALSE,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at_millis BIGINT NOT NULL DEFAULT (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_user_routines_user_time
    ON public.user_routines (user_id, start_time ASC);

ALTER TABLE public.user_routines ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Users manage own routines" ON public.user_routines;
CREATE POLICY "Users manage own routines"
    ON public.user_routines FOR ALL
    USING (auth.uid() = user_id)
    WITH CHECK (auth.uid() = user_id);

-- 5. Update version metadata for all 84 IFM programmes (optional non-destructive latest_app_version bump to v5 / 1.4)
UPDATE public.timetable_versions
SET latest_app_version = GREATEST(latest_app_version, 5),
    updated_at = NOW();

