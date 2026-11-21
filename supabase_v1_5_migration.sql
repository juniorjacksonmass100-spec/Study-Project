-- ============================================================================
-- Timetable Reminder v1.5 Non-Destructive Schema Upgrade & Multi-University Seed
-- Adds DIT (Civil Engineering - Year 2) & DMI (BMME 2) + Live Admin Sync
-- Safe to run on top of v1.3 or v1.4 database (preserves all users & routines).
-- ============================================================================

-- 1. Ensure v1.3 & v1.4 columns/tables exist (idempotent)
ALTER TABLE public.profiles
    ADD COLUMN IF NOT EXISTS university TEXT NOT NULL DEFAULT 'IFM',
    ADD COLUMN IF NOT EXISTS campus TEXT NOT NULL DEFAULT 'Main Campus',
    ADD COLUMN IF NOT EXISTS course TEXT NOT NULL DEFAULT 'BEF',
    ADD COLUMN IF NOT EXISTS year_level INT NOT NULL DEFAULT 2,
    ADD COLUMN IF NOT EXISTS phone_number TEXT NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS terms_accepted_at_millis BIGINT NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS public.programs (
    stream TEXT PRIMARY KEY,
    university TEXT NOT NULL DEFAULT 'IFM',
    campus TEXT NOT NULL DEFAULT 'Main Campus',
    course TEXT NOT NULL,
    course_name TEXT NOT NULL,
    year_level INT NOT NULL,
    stream_label TEXT NOT NULL DEFAULT 'All Students',
    available_groups TEXT[] NOT NULL DEFAULT ARRAY['ALL']::TEXT[],
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.announcements (
    id TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    message TEXT NOT NULL DEFAULT '',
    priority TEXT NOT NULL DEFAULT 'NORMAL',
    target_university TEXT NOT NULL DEFAULT 'ALL',
    target_stream TEXT NOT NULL DEFAULT 'ALL',
    created_at_millis BIGINT NOT NULL DEFAULT (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT,
    expires_at_millis BIGINT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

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

-- 2. Enable Instant WebSocket Realtime Broadcasts for Announcements, Timetable Versions & Programs
ALTER TABLE public.announcements ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS "Public read active announcements" ON public.announcements;
CREATE POLICY "Public read active announcements" ON public.announcements FOR SELECT USING (true);
DROP POLICY IF EXISTS "Admin manage announcements" ON public.announcements;
CREATE POLICY "Admin manage announcements" ON public.announcements FOR ALL
    USING (EXISTS (SELECT 1 FROM public.profiles WHERE profiles.id = auth.uid() AND profiles.role = 'admin'))
    WITH CHECK (EXISTS (SELECT 1 FROM public.profiles WHERE profiles.id = auth.uid() AND profiles.role = 'admin'));
ALTER TABLE public.announcements REPLICA IDENTITY FULL;

DO $$
DECLARE
    tbl TEXT;
BEGIN
    FOREACH tbl IN ARRAY ARRAY['announcements', 'timetable_versions', 'programs']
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

-- 3. Upsert New University Programmes: DIT (CE 2), DMI (BMME 2) & SFUCHAS (MD 2)
INSERT INTO public.programs (stream, university, campus, course, course_name, year_level, stream_label, available_groups, is_active)
VALUES
    ('CE 2', 'DIT', 'Main Campus', 'CE', 'Civil Engineering', 2, 'All Students', ARRAY['ALL']::TEXT[], TRUE),
    ('BMME 2', 'DMI', 'Main Campus', 'BMME', 'Marine Mechanical Engineering', 2, 'All Students', ARRAY['ALL']::TEXT[], TRUE),
    ('MD 2', 'SFUCHAS', 'Main Campus', 'MD', 'Doctor of Medicine', 2, 'Semester 3 (Year 2)', ARRAY['ALL']::TEXT[], TRUE)
ON CONFLICT (stream) DO UPDATE SET
    university = EXCLUDED.university,
    campus = EXCLUDED.campus,
    course = EXCLUDED.course,
    course_name = EXCLUDED.course_name,
    year_level = EXCLUDED.year_level,
    stream_label = EXCLUDED.stream_label,
    available_groups = EXCLUDED.available_groups,
    is_active = TRUE,
    updated_at = NOW();

-- 4. Seed / Refresh DIT (CE 2), DMI (BMME 2) & SFUCHAS (MD 2) Timetable Rows Only (preserves custom edits to other streams)
DELETE FROM public.timetables WHERE stream IN ('CE 2', 'BMME 2', 'MD 2');
INSERT INTO public.timetables (stream, group_name, day_of_week, start_time, end_time, type, course_code, course_name, room, lecturer, color_hex)
VALUES
    ('CE 2', 'ALL', 1, '14:00', '16:00', 'Lecture', 'CE-MAT', 'Material Science', 'TBA', 'TBA', '#0984E3'),
    ('CE 2', 'ALL', 1, '16:00', '18:00', 'Lecture', 'CE-SUR', 'Land Survey', 'TBA', 'TBA', '#00B894'),
    ('CE 2', 'ALL', 2, '14:00', '16:00', 'Lecture', 'CE-PRG', 'Computer Programming', 'TBA', 'TBA', '#6C5CE7'),
    ('CE 2', 'ALL', 2, '16:00', '18:00', 'Lecture', 'CE-BLD', 'Building Construction', 'TBA', 'TBA', '#E17055'),
    ('CE 2', 'ALL', 2, '18:00', '20:00', 'Lecture', 'CE-SUR', 'Land Survey', 'TBA', 'TBA', '#00B894'),
    ('CE 2', 'ALL', 3, '14:00', '16:00', 'Lecture', 'CE-CAL', 'Calculus', 'TBA', 'TBA', '#A29BFE'),
    ('CE 2', 'ALL', 3, '16:00', '18:00', 'Lecture', 'CE-STR', 'Strength of Material', 'TBA', 'TBA', '#FD79A8'),
    ('CE 2', 'ALL', 3, '18:00', '20:00', 'Lecture', 'CE-MEA', 'Measurement', 'TBA', 'TBA', '#00CEC9'),
    ('CE 2', 'ALL', 4, '14:00', '16:00', 'Lecture', 'CE-BLD', 'Building Construction', 'TBA', 'TBA', '#E17055'),
    ('CE 2', 'ALL', 4, '16:00', '18:00', 'Lecture', 'CE-MAT', 'Material Science', 'TBA', 'TBA', '#0984E3'),
    ('CE 2', 'ALL', 4, '18:00', '20:00', 'Lecture', 'CE-MEA', 'Measurement', 'TBA', 'TBA', '#00CEC9'),
    ('BMME 2', 'ALL', 1, '07:00', '08:00', 'Tutorial', 'MMU 07320', 'Statics Mechanics', 'HALL5', 'Eng. Omary Salehe', '#0984E3'),
    ('BMME 2', 'ALL', 2, '12:00', '15:00', 'Lecture', 'MMU 07318', 'Solid Mechanics', 'NIC-CLASS 404', 'Eng. Omary Salehe', '#6C5CE7'),
    ('BMME 2', 'ALL', 2, '15:00', '16:00', 'Tutorial', 'MMU 07316', 'Maritime English', 'NIC-CLASS 404', 'Mr. Elinathan Blasius', '#00B894'),
    ('BMME 2', 'ALL', 2, '18:00', '19:00', 'Practical', 'MMU 07320', 'Statics Mechanics', 'NIC-CLASS 404', 'Eng. Omary Salehe', '#0984E3'),
    ('BMME 2', 'ALL', 2, '19:00', '21:00', 'Lecture', 'MMU 07322', 'Fluid Mechanics', 'NIC-CLASS 404', 'Eng. Renatus Kanyambo', '#00CEC9'),
    ('BMME 2', 'ALL', 3, '16:00', '18:00', 'Lecture', 'MMU 07320', 'Statics Mechanics', 'HALL5', 'Eng. Omary Salehe', '#0984E3'),
    ('BMME 2', 'ALL', 3, '18:00', '19:00', 'Tutorial', 'MMU 07318', 'Solid Mechanics', 'HALL5', 'Eng. Omary Salehe', '#6C5CE7'),
    ('BMME 2', 'ALL', 3, '19:00', '21:00', 'Lecture', 'MMU 07317', 'Engine room Watchkeeping', 'HALL5', 'C/Eng. Deism Mlay', '#E17055'),
    ('BMME 2', 'ALL', 4, '14:00', '16:00', 'Practical', 'MMU 07322', 'Fluid Mechanics', 'HALL5', 'Eng. Renatus Kanyambo', '#00CEC9'),
    ('BMME 2', 'ALL', 4, '18:00', '20:00', 'Lecture', 'MMU 07316', 'Maritime English', 'HALL5', 'Mr. Elinathan Blasius', '#00B894'),
    ('BMME 2', 'ALL', 4, '20:00', '21:00', 'Tutorial', 'MMU 07317', 'Engine room Watchkeeping', 'HALL5', 'C/Eng. Deism Mlay', '#E17055'),
    ('BMME 2', 'ALL', 5, '17:00', '20:00', 'Workshop Practical', 'MMU 07323', 'Maintenance of Marine Auxiliary Machinery', 'TBA', 'ENG. FREDRICK SAMSON', '#FD79A8'),
    ('BMME 2', 'ALL', 6, '10:00', '12:00', 'Lecture', 'MMU 07323', 'Maintenance of Marine Auxiliary Machinery', 'HALL5', 'ENG. FREDRICK SAMSON', '#FD79A8'),
    ('MD 2', 'ALL', 1, '08:00', '10:00', 'Lecture', 'PE200', 'Parasitology and Medical Entomology', 'LH II (Bishop Iteka)', 'TBA', '#E17055'),
    ('MD 2', 'ALL', 1, '10:30', '12:30', 'Lecture', 'MI200', 'Microbiology and Immunology', 'LH II (Bishop Iteka)', 'TBA', '#0984E3'),
    ('MD 2', 'ALL', 1, '14:00', '17:00', 'Lecture', 'BE200', 'Biostatistics and Epidemiology', 'LH II (Bishop Iteka)', 'TBA', '#00B894'),
    ('MD 2', 'ALL', 1, '17:00', '18:00', 'Self Study', 'STUDY', 'Independent Studies', 'Campus / Library', 'Self-Guided', '#636E72'),
    ('MD 2', 'ALL', 2, '08:00', '10:00', 'Lecture', 'PE200', 'Parasitology and Medical Entomology', 'LH II (Bishop Iteka)', 'TBA', '#E17055'),
    ('MD 2', 'ALL', 2, '10:30', '12:30', 'Lecture', 'MI200', 'Microbiology and Immunology', 'LH II (Bishop Iteka)', 'TBA', '#0984E3'),
    ('MD 2', 'ALL', 2, '14:00', '17:00', 'Practical', 'BE200', 'Biostatistics and Epidemiology', 'LH II (Bishop Iteka)', 'TBA', '#00B894'),
    ('MD 2', 'ALL', 2, '17:00', '18:00', 'Self Study', 'STUDY', 'Independent Studies', 'Campus / Library', 'Self-Guided', '#636E72'),
    ('MD 2', 'ALL', 3, '08:00', '09:00', 'Symposium', 'MED-SYM', 'Faculty Symposium', 'LH I (Bishop Iteka)', 'Faculty', '#6C5CE7'),
    ('MD 2', 'ALL', 3, '09:00', '10:00', 'Lecture', 'MI200', 'Microbiology and Immunology', 'LH II (Bishop Iteka)', 'TBA', '#0984E3'),
    ('MD 2', 'ALL', 3, '10:30', '12:30', 'Lecture', 'MI200', 'Microbiology and Immunology', 'LH II (Bishop Iteka)', 'TBA', '#0984E3'),
    ('MD 2', 'ALL', 3, '14:00', '17:00', 'Practical', 'PE200', 'Parasitology and Medical Entomology', 'Parasitology Lab', 'TBA', '#E17055'),
    ('MD 2', 'ALL', 3, '17:00', '18:00', 'Self Study', 'STUDY', 'Independent Studies', 'Campus / Library', 'Self-Guided', '#636E72'),
    ('MD 2', 'ALL', 4, '08:00', '10:00', 'Lecture', 'PE200', 'Parasitology and Medical Entomology', 'LH II (Bishop Iteka)', 'TBA', '#E17055'),
    ('MD 2', 'ALL', 4, '10:30', '12:30', 'Lecture', 'DS200', 'Development Studies', 'LH II (Bishop Iteka)', 'TBA', '#FDCB6E'),
    ('MD 2', 'ALL', 4, '14:00', '17:00', 'Practical', 'MI200', 'Microbiology and Immunology', 'Microbiology Lab', 'TBA', '#0984E3'),
    ('MD 2', 'ALL', 4, '17:00', '18:00', 'Self Study', 'STUDY', 'Independent Studies', 'Campus / Library', 'Self-Guided', '#636E72'),
    ('MD 2', 'ALL', 5, '08:00', '10:00', 'Self Study', 'STUDY', 'Independent Studies', 'Campus / Library', 'Self-Guided', '#636E72'),
    ('MD 2', 'ALL', 5, '10:30', '12:30', 'Lecture', 'DS200', 'Development Studies', 'LH II (Bishop Iteka)', 'TBA', '#FDCB6E'),
    ('MD 2', 'ALL', 5, '14:00', '16:00', 'Lecture', 'BE200', 'Biostatistics and Epidemiology', 'LH II (Bishop Iteka)', 'TBA', '#00B894'),
    ('MD 2', 'ALL', 5, '16:00', '18:00', 'Practical', 'MI200', 'Microbiology and Immunology', 'Microbiology Lab', 'TBA', '#0984E3');

-- 5. Register Version Metadata for CE 2, BMME 2 & MD 2 and bump latest_app_version to 6 (v1.5)
INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version, update_url)
VALUES
    ('CE 2', 1, 'Added DIT Year 2 Civil Engineering Timetable', 1, 6, ''),
    ('BMME 2', 1, 'Added DMI BMME 2 Timetable', 1, 6, ''),
    ('MD 2', 1, 'Added SFUCHAS MD 2 Semester 3 Timetable', 1, 6, '')
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = EXCLUDED.change_summary,
    latest_app_version = GREATEST(public.timetable_versions.latest_app_version, 6),
    updated_at = NOW();

UPDATE public.timetable_versions
SET latest_app_version = GREATEST(latest_app_version, 6),
    updated_at = NOW();
