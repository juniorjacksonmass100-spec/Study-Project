-- ============================================================================
-- Timetable Reminder v1.11 Non-Destructive Backend Upgrade
-- Adds:
--   1. Secure Admin RPC `public.admin_get_users_summary()` returning active users'
--      names, universities, streams, and real sign-in contact (phone or email)
--   2. Enables Realtime broadcasts on `public.profiles` for live Admin Console
--   3. Creates & seeds `public.app_releases` so the App Updates card displays
--      accurate version history and live APK release buttons
-- Safe to run on top of v1.10 or earlier databases.
-- ============================================================================

BEGIN;

-- 1. Enable Realtime on public.profiles so Admin Console updates live on signups
ALTER TABLE public.profiles REPLICA IDENTITY FULL;

DO $$
DECLARE
    tbl TEXT;
BEGIN
    FOREACH tbl IN ARRAY ARRAY['announcements', 'timetable_versions', 'programs', 'profiles']
    LOOP
        IF NOT EXISTS (
            SELECT 1
            FROM pg_publication_tables
            WHERE pubname = 'supabase_realtime'
              AND schemaname = 'public'
              AND tablename = tbl
        ) THEN
            EXECUTE format('ALTER PUBLICATION supabase_realtime ADD TABLE public.%I', tbl);
        END IF;
    END LOOP;
END $$;

-- 2. Secure Admin RPC to list active students with name, university & real contact (phone or email)
CREATE OR REPLACE FUNCTION public.admin_get_users_summary()
RETURNS TABLE (
    id UUID,
    full_name TEXT,
    university TEXT,
    campus TEXT,
    course TEXT,
    year_level INT,
    stream TEXT,
    group_name TEXT,
    phone_number TEXT,
    email TEXT,
    contact_type TEXT,
    contact_value TEXT,
    role TEXT,
    created_at TIMESTAMPTZ,
    last_sign_in_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ
)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, auth
AS $$
BEGIN
    IF auth.uid() IS NULL OR NOT EXISTS (
        SELECT 1
        FROM public.profiles admin_check
        WHERE admin_check.id = auth.uid()
          AND admin_check.role = 'admin'
    ) THEN
        RAISE EXCEPTION 'Unauthorized: Administrator role required.' USING ERRCODE = '42501';
    END IF;

    RETURN QUERY
    SELECT
        p.id,
        COALESCE(NULLIF(TRIM(p.full_name), ''), 'Student') AS full_name,
        COALESCE(NULLIF(TRIM(p.university), ''), 'IFM') AS university,
        COALESCE(NULLIF(TRIM(p.campus), ''), 'Main Campus') AS campus,
        COALESCE(NULLIF(TRIM(p.course), ''), 'BEF') AS course,
        COALESCE(p.year_level, 1) AS year_level,
        COALESCE(NULLIF(TRIM(p.stream), ''), 'BEF 2A') AS stream,
        COALESCE(NULLIF(TRIM(p.group_name), ''), 'ALL') AS group_name,
        COALESCE(TRIM(p.phone_number), '') AS phone_number,
        CASE
            WHEN u.email IS NOT NULL AND u.email NOT LIKE 'p_%@phone.studysync.app' THEN u.email::TEXT
            ELSE ''
        END AS email,
        CASE
            WHEN COALESCE(TRIM(p.phone_number), '') <> '' THEN 'Phone'
            WHEN u.email IS NOT NULL AND u.email NOT LIKE 'p_%@phone.studysync.app' THEN 'Email'
            ELSE 'Account'
        END AS contact_type,
        CASE
            WHEN COALESCE(TRIM(p.phone_number), '') <> '' THEN TRIM(p.phone_number)
            WHEN u.email IS NOT NULL AND u.email NOT LIKE 'p_%@phone.studysync.app' THEN u.email::TEXT
            ELSE COALESCE(u.phone::TEXT, 'Not provided')
        END AS contact_value,
        COALESCE(NULLIF(TRIM(p.role), ''), 'student') AS role,
        u.created_at,
        u.last_sign_in_at,
        p.updated_at
    FROM public.profiles p
    JOIN auth.users u ON u.id = p.id
    ORDER BY u.created_at DESC;
END;
$$;

REVOKE ALL ON FUNCTION public.admin_get_users_summary() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.admin_get_users_summary() TO authenticated;

-- 3. App Release Changelog & Update History Table
CREATE TABLE IF NOT EXISTS public.app_releases (
    version_code INT PRIMARY KEY,
    version_name TEXT NOT NULL,
    title TEXT NOT NULL,
    changes_summary TEXT NOT NULL,
    released_at TEXT NOT NULL DEFAULT '',
    download_url TEXT NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.app_releases ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Public read app releases" ON public.app_releases;
DROP POLICY IF EXISTS "Admin manage app releases" ON public.app_releases;
CREATE POLICY "Public read app releases" ON public.app_releases FOR SELECT USING (true);
CREATE POLICY "Admin manage app releases" ON public.app_releases FOR ALL
    USING (EXISTS (SELECT 1 FROM public.profiles WHERE profiles.id = auth.uid() AND profiles.role = 'admin'))
    WITH CHECK (EXISTS (SELECT 1 FROM public.profiles WHERE profiles.id = auth.uid() AND profiles.role = 'admin'));

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_publication_tables
        WHERE pubname = 'supabase_realtime'
          AND schemaname = 'public'
          AND tablename = 'app_releases'
    ) THEN
        ALTER PUBLICATION supabase_realtime ADD TABLE public.app_releases;
    END IF;
END $$;

INSERT INTO public.app_releases (version_code, version_name, title, changes_summary, released_at, download_url)
VALUES
    (10, '1.9', 'Admin Live Directory, Dec 20 Goal & App Updates Center', 'Added live Admin Users directory with 200-student December 20 goal tracker, alphabetical university sorting, symmetric Quick Actions layout, and the App Updates history card.', '24 Nov 2026', ''),
    (9, '1.8', 'Ardhi University, BAIT 2 Modules & Notification Fix', 'Added Ardhi University (LMV Year 2), updated IFM BAIT 2 module names, fixed NIT HDBA Monday time slot, and eliminated duplicate lecture alarms.', '22 Nov 2026', ''),
    (8, '1.7', 'UDOM & Multi-University Expansion', 'Added University of Dodoma (ME2, MPE2, PE2), SFUCHAS MD 2, updated IFM DraftTHREE Bachelor streams, and refined DIT Stream A/B civil engineering tracks.', '20 Nov 2026', ''),
    (7, '1.6', 'NIT Catalog & Phone Number Sign-In', 'Added 189 NIT programmes (2,631 sessions), instant phone-number registration without SMS codes, WhatsApp timetable request card, and Report Error shortcut.', '14 Nov 2026', ''),
    (6, '1.5', 'DIT, DMI & Cascading University Picker', 'Added DIT Civil Engineering and DMI BMME 2 timetables alongside a searchable University -> Campus -> Course -> Year -> Stream selector.', '10 Nov 2026', ''),
    (5, '1.4', 'Live Campus News & Real-Time Cloud Sync', 'Introduced the live scrolling Campus News ticker, WebSocket instant timetable updates, and expanded Admin Console broadcast controls.', '07 Nov 2026', ''),
    (4, '1.3', 'Full IFM 84-Stream Offline Catalog', 'Expanded IFM coverage to 84 degree streams with dynamic cloud programme refreshing and lecture check-in reflections.', '06 Nov 2026', ''),
    (3, '1.2', 'Smart Preparation Checklists & Custom Audio', 'Added automatic per-course preparation checklists, custom alarm ringtone picker, and time-of-day adaptive theme palettes.', '03 Nov 2026', ''),
    (1, '1.0', 'Initial StudySync Release', 'Launched offline university timetable organizer, personal daily routine planner, assignment reminders, and exact-time lecture alerts.', '01 Nov 2026', '')
ON CONFLICT (version_code) DO UPDATE SET
    version_name = EXCLUDED.version_name,
    title = EXCLUDED.title,
    changes_summary = EXCLUDED.changes_summary,
    released_at = EXCLUDED.released_at;

COMMIT;
