-- StudySync Supabase Migration v1.30: Native In-App Anonymous Feedback Box
-- Safe to re-run multiple times in Supabase SQL Editor.

CREATE TABLE IF NOT EXISTS public.feedback_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    message TEXT NOT NULL CHECK (char_length(trim(message)) BETWEEN 3 AND 1500),
    category TEXT NOT NULL DEFAULT 'Suggestion',
    university TEXT NOT NULL DEFAULT 'ALL',
    stream TEXT NOT NULL DEFAULT 'ALL',
    app_version TEXT NOT NULL DEFAULT '',
    status TEXT NOT NULL DEFAULT 'NEW' CHECK (status IN ('NEW', 'REVIEWED', 'ARCHIVED')),
    admin_reply_note TEXT NOT NULL DEFAULT '',
    created_at_millis BIGINT NOT NULL DEFAULT (floor(extract(epoch from now()) * 1000))
);

ALTER TABLE public.feedback_messages ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Anyone can submit anonymous feedback" ON public.feedback_messages;
CREATE POLICY "Anyone can submit anonymous feedback"
    ON public.feedback_messages
    FOR INSERT
    TO anon, authenticated
    WITH CHECK (char_length(trim(message)) BETWEEN 3 AND 1500);

DROP POLICY IF EXISTS "Admins can read anonymous feedback" ON public.feedback_messages;
CREATE POLICY "Admins can read anonymous feedback"
    ON public.feedback_messages
    FOR SELECT
    TO authenticated
    USING (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND p.role = 'admin'
        )
    );

DROP POLICY IF EXISTS "Admins can update anonymous feedback" ON public.feedback_messages;
CREATE POLICY "Admins can update anonymous feedback"
    ON public.feedback_messages
    FOR UPDATE
    TO authenticated
    USING (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND p.role = 'admin'
        )
    )
    WITH CHECK (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND p.role = 'admin'
        )
    );

DROP POLICY IF EXISTS "Admins can delete anonymous feedback" ON public.feedback_messages;
CREATE POLICY "Admins can delete anonymous feedback"
    ON public.feedback_messages
    FOR DELETE
    TO authenticated
    USING (
        EXISTS (
            SELECT 1 FROM public.profiles p
            WHERE p.id = auth.uid() AND p.role = 'admin'
        )
    );
