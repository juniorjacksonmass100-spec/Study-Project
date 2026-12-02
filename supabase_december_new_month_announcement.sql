-- ============================================================================
-- Timetable Reminder — December Happy New Month Announcement & Notification
-- Audience: ALL users (target_university = 'ALL', target_stream = 'ALL')
-- Priority: NORMAL (shown as normal news/status + triggers system notification)
-- Duration: 3 days (expires_at_millis = NOW() + 3 days)
-- ============================================================================

BEGIN;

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
    'happy_new_month_december_2026',
    'Welcome to December! 🎉✨',
    '🎉 Happy New Month, Timetable Reminder family!

✨ Welcome to December! May this final month of the year bring you success 🌟, good news 🎊, productive studies 📖, and countless reasons to smile 😊. Keep showing up, stay focused, and finish the year strong! 💪🎓

Thank you for being part of our journey. We are rooting for you! ❤️📚

— CEO Junior Massawe ✨',
    'NORMAL',
    'ALL',
    'ALL',
    (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT,
    ((EXTRACT(EPOCH FROM NOW()) + 3 * 86400) * 1000)::BIGINT,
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
