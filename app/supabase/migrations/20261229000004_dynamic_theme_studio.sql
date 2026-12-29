-- =============================================================================
-- Finance Manager — Dynamic 3-Tier Theme Studio (Additive Migration 004)
--
-- Strict Preservation:
--   - Additive only: zero changes to accounts, transactions, ledgers, or family data.
--   - Admin theme controls require verified public.is_super_admin() server-side.
--   - Every Admin theme change appends an immutable record to public.admin_audit_logs.
--   - Global Theme Lock preserves every user's personal_theme_json intact.
-- =============================================================================

CREATE TABLE IF NOT EXISTS public.global_theme_settings (
    id                    INT PRIMARY KEY CHECK (id = 1),
    mode                  TEXT NOT NULL DEFAULT 'default_plus_personal'
                          CHECK (mode IN ('force_global', 'default_plus_personal', 'selective')),
    lock_global           BOOLEAN NOT NULL DEFAULT FALSE,
    default_theme_json    JSONB NOT NULL DEFAULT '{}'::jsonb,
    available_themes_json JSONB NOT NULL DEFAULT '["water_glass","flower","embossed_3d","gradient","neumorphic","metallic","holographic","carbon_fiber","frosted_bento","linen"]'::jsonb,
    featured_theme        TEXT NOT NULL DEFAULT 'water_glass',
    updated_by            UUID REFERENCES auth.users(id) ON DELETE SET NULL,
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO public.global_theme_settings (id) VALUES (1) ON CONFLICT (id) DO NOTHING;

ALTER TABLE public.global_theme_settings ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS global_theme_select_all ON public.global_theme_settings;
CREATE POLICY global_theme_select_all ON public.global_theme_settings
    FOR SELECT USING (auth.role() IN ('anon', 'authenticated'));

-- Users have their own personal theme + per-account card overrides (survives logout/login).
CREATE TABLE IF NOT EXISTS public.user_theme_preferences (
    user_id                  UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    personal_theme_json      JSONB,
    account_card_styles_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.user_theme_preferences ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS user_theme_select_own ON public.user_theme_preferences;
CREATE POLICY user_theme_select_own ON public.user_theme_preferences
    FOR SELECT USING (user_id = auth.uid());

DROP POLICY IF EXISTS user_theme_insert_own ON public.user_theme_preferences;
CREATE POLICY user_theme_insert_own ON public.user_theme_preferences
    FOR INSERT WITH CHECK (user_id = auth.uid());

DROP POLICY IF EXISTS user_theme_update_own ON public.user_theme_preferences;
CREATE POLICY user_theme_update_own ON public.user_theme_preferences
    FOR UPDATE USING (user_id = auth.uid()) WITH CHECK (user_id = auth.uid());

-- Protected Admin RPC to update global theme rules (audited immutably).
CREATE OR REPLACE FUNCTION public.admin_update_global_theme_settings(
    p_mode TEXT,
    p_lock_global BOOLEAN,
    p_default_theme JSONB,
    p_available_themes JSONB,
    p_featured_theme TEXT
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_row public.global_theme_settings%ROWTYPE;
BEGIN
    IF NOT public.is_super_admin() THEN
        RAISE EXCEPTION 'FORBIDDEN: SUPER_ADMIN access required';
    END IF;
    IF p_mode NOT IN ('force_global', 'default_plus_personal', 'selective') THEN
        RAISE EXCEPTION 'Invalid theme mode';
    END IF;

    UPDATE public.global_theme_settings
       SET mode = p_mode,
           lock_global = COALESCE(p_lock_global, FALSE),
           default_theme_json = COALESCE(p_default_theme, '{}'::jsonb),
           available_themes_json = COALESCE(p_available_themes, '[]'::jsonb),
           featured_theme = COALESCE(NULLIF(btrim(p_featured_theme), ''), 'water_glass'),
           updated_by = auth.uid(),
           updated_at = NOW()
     WHERE id = 1
     RETURNING * INTO v_row;

    PERFORM public._log_admin_action(
        'ADMIN_UPDATE_GLOBAL_THEME',
        NULL,
        NULL,
        'Updated global theme policy: ' || p_mode || CASE WHEN p_lock_global THEN ' (LOCKED)' ELSE '' END,
        jsonb_build_object('mode', p_mode, 'lockGlobal', p_lock_global, 'featuredTheme', p_featured_theme)
    );

    RETURN to_jsonb(v_row);
END;
$$;
