-- ============================================================================
-- Timetable Reminder — IFM Year 3 (BBF 3A–3C & BEF 3A–3C) Module Names Sync
-- Updates course_name for:
--   • BFU 08101 → Corporate Governance
--   • BFU 08102 → Risk Management in Banking
--   • BFU 08103 → Financial Market and Institutions
--   • BFU 08104 → International Finance
--   • BFU 08105 → Entrepreneurship
--   • BFU 08107 → Electronic Business
-- Leaves BFU 08106 unchanged and does NOT bump app versionCode.
-- Sends targeted announcements ONLY to BBF 3A, BBF 3B, BBF 3C, BEF 3A, BEF 3B, BEF 3C.
-- ============================================================================

BEGIN;

-- 1. Update full module names in public.timetables for BBF 3A–3C & BEF 3A–3C
UPDATE public.timetables
SET course_name = CASE REPLACE(TRIM(course_code), ' ', '')
    WHEN 'BFU08101' THEN 'Corporate Governance'
    WHEN 'BFU08102' THEN 'Risk Management in Banking'
    WHEN 'BFU08103' THEN 'Financial Market and Institutions'
    WHEN 'BFU08104' THEN 'International Finance'
    WHEN 'BFU08105' THEN 'Entrepreneurship'
    WHEN 'BFU08107' THEN 'Electronic Business'
    ELSE course_name
END
WHERE stream IN ('BBF 3A', 'BBF 3B', 'BBF 3C', 'BEF 3A', 'BEF 3B', 'BEF 3C')
  AND REPLACE(TRIM(course_code), ' ', '') IN (
      'BFU08101',
      'BFU08102',
      'BFU08103',
      'BFU08104',
      'BFU08105',
      'BFU08107'
  );

-- 2. Bump timetable stream versions so live users auto-sync without an APK update
INSERT INTO public.timetable_versions (stream, version, change_summary, min_app_version, latest_app_version)
VALUES
    ('BBF 3A', 2, 'Updated BFU 08101–08105 & BFU 08107 full module names', 1, 17),
    ('BBF 3B', 2, 'Updated BFU 08101–08105 & BFU 08107 full module names', 1, 17),
    ('BBF 3C', 2, 'Updated BFU 08101–08105 & BFU 08107 full module names', 1, 17),
    ('BEF 3A', 2, 'Updated BFU 08101 & BFU 08103 full module names', 1, 17),
    ('BEF 3B', 2, 'Updated BFU 08101 & BFU 08103 full module names', 1, 17),
    ('BEF 3C', 2, 'Updated BFU 08101 & BFU 08103 full module names', 1, 17)
ON CONFLICT (stream) DO UPDATE SET
    version = public.timetable_versions.version + 1,
    change_summary = EXCLUDED.change_summary,
    updated_at = NOW();

-- 3. Notify ONLY BBF 3A–3C and BEF 3A–3C students that full module names are live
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
VALUES
    (
        'bbf_3a_module_names_update_2026',
        'BBF 3A Module Names Updated 📚',
        'Your BBF 3A timetable now displays full module names for Corporate Governance, Risk Management in Banking, Financial Market and Institutions, International Finance, Entrepreneurship, and Electronic Business. Tap Refresh or reopen your timetable if it hasn''t synced yet!',
        'NORMAL',
        'IFM',
        'BBF 3A',
        (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT,
        ((EXTRACT(EPOCH FROM NOW()) + 14 * 86400) * 1000)::BIGINT,
        TRUE
    ),
    (
        'bbf_3b_module_names_update_2026',
        'BBF 3B Module Names Updated 📚',
        'Your BBF 3B timetable now displays full module names for Corporate Governance, Risk Management in Banking, Financial Market and Institutions, International Finance, Entrepreneurship, and Electronic Business. Tap Refresh or reopen your timetable if it hasn''t synced yet!',
        'NORMAL',
        'IFM',
        'BBF 3B',
        (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT,
        ((EXTRACT(EPOCH FROM NOW()) + 14 * 86400) * 1000)::BIGINT,
        TRUE
    ),
    (
        'bbf_3c_module_names_update_2026',
        'BBF 3C Module Names Updated 📚',
        'Your BBF 3C timetable now displays full module names for Corporate Governance, Risk Management in Banking, Financial Market and Institutions, International Finance, Entrepreneurship, and Electronic Business. Tap Refresh or reopen your timetable if it hasn''t synced yet!',
        'NORMAL',
        'IFM',
        'BBF 3C',
        (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT,
        ((EXTRACT(EPOCH FROM NOW()) + 14 * 86400) * 1000)::BIGINT,
        TRUE
    ),
    (
        'bef_3a_module_names_update_2026',
        'BEF 3A Module Names Updated 📚',
        'Your BEF 3A timetable now shows full module names for Corporate Governance (BFU 08101) and Financial Market and Institutions (BFU 08103). Tap Refresh or reopen your timetable if it hasn''t synced yet!',
        'NORMAL',
        'IFM',
        'BEF 3A',
        (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT,
        ((EXTRACT(EPOCH FROM NOW()) + 14 * 86400) * 1000)::BIGINT,
        TRUE
    ),
    (
        'bef_3b_module_names_update_2026',
        'BEF 3B Module Names Updated 📚',
        'Your BEF 3B timetable now shows full module names for Corporate Governance (BFU 08101) and Financial Market and Institutions (BFU 08103). Tap Refresh or reopen your timetable if it hasn''t synced yet!',
        'NORMAL',
        'IFM',
        'BEF 3B',
        (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT,
        ((EXTRACT(EPOCH FROM NOW()) + 14 * 86400) * 1000)::BIGINT,
        TRUE
    ),
    (
        'bef_3c_module_names_update_2026',
        'BEF 3C Module Names Updated 📚',
        'Your BEF 3C timetable now shows full module names for Corporate Governance (BFU 08101) and Financial Market and Institutions (BFU 08103). Tap Refresh or reopen your timetable if it hasn''t synced yet!',
        'NORMAL',
        'IFM',
        'BEF 3C',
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
