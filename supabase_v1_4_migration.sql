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

-- 3. Update version metadata for all 84 IFM programmes (optional non-destructive latest_app_version bump to v5 / 1.4)
UPDATE public.timetable_versions
SET latest_app_version = GREATEST(latest_app_version, 5),
    updated_at = NOW();
