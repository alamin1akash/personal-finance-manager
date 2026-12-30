-- =============================================================================
-- My Finance — Admin-Only Family Creation & Tightened RLS (Additive Migration 005)
--
-- Purpose:
--   - Only verified SUPER_ADMIN accounts can create new family groups.
--   - Regular users (FAMILY_OWNER / FAMILY_MEMBER) cannot self-create families
--     either via the UI or by calling PostgREST / RPC directly.
--   - Every Admin family creation is recorded in immutable admin_audit_logs.
--
-- Strict Preservation:
--   - Additive only: preserves existing families, members, wallets, transactions,
--     private-wallet isolation, and Phase 4 migration history.
-- =============================================================================

-- 1. Ensure no direct client INSERT policy exists on public.families (default-deny).
DROP POLICY IF EXISTS families_insert_authenticated ON public.families;
DROP POLICY IF EXISTS families_insert_member ON public.families;
DROP POLICY IF EXISTS families_insert_owner ON public.families;

-- 2. Restrict legacy create_family RPC to verified SUPER_ADMIN only.
CREATE OR REPLACE FUNCTION public.create_family(
    p_name TEXT,
    p_owner_display_name TEXT,
    p_currency TEXT DEFAULT 'BDT'
)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_family_id UUID;
    v_clean_name TEXT := btrim(COALESCE(p_name, ''));
    v_clean_currency TEXT := UPPER(btrim(COALESCE(p_currency, 'BDT')));
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Authentication required';
    END IF;
    IF NOT public.is_super_admin() THEN
        RAISE EXCEPTION 'FORBIDDEN: Only SUPER_ADMIN can create families';
    END IF;
    IF char_length(v_clean_name) < 2 OR char_length(v_clean_name) > 100 THEN
        RAISE EXCEPTION 'Family name must be between 2 and 100 characters';
    END IF;
    IF v_clean_currency !~ '^[A-Z]{3}$' THEN
        v_clean_currency := 'BDT';
    END IF;

    INSERT INTO public.profiles (id, display_name)
    VALUES (v_uid, COALESCE(NULLIF(btrim(p_owner_display_name), ''), 'Admin'))
    ON CONFLICT (id) DO NOTHING;

    INSERT INTO public.families (name, currency, created_by)
    VALUES (v_clean_name, v_clean_currency, v_uid)
    RETURNING id INTO v_family_id;

    INSERT INTO public.family_members (family_id, user_id, display_name, role, status)
    VALUES (
        v_family_id,
        v_uid,
        COALESCE(NULLIF(btrim(p_owner_display_name), ''), 'Admin'),
        'OWNER',
        'ACTIVE'
    );

    INSERT INTO public.audit_logs (family_id, actor_user_id, action, target_type, target_id, summary)
    VALUES (v_family_id, v_uid, 'FAMILY_CREATED', 'FAMILY', v_family_id, 'Created family group by SUPER_ADMIN');

    PERFORM public._log_admin_action(
        'ADMIN_CREATE_FAMILY',
        v_family_id,
        NULL,
        'Created family: ' || v_clean_name,
        jsonb_build_object('currency', v_clean_currency)
    );

    RETURN v_family_id;
END;
$$;

-- 3. Dedicated Admin RPC returning full AdminFamilySummary JSON for Admin Console.
CREATE OR REPLACE FUNCTION public.admin_create_family(
    p_name TEXT,
    p_currency TEXT DEFAULT 'BDT'
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_family_id UUID;
    v_owner_name TEXT;
    v_clean_name TEXT := btrim(COALESCE(p_name, ''));
    v_clean_currency TEXT := UPPER(btrim(COALESCE(p_currency, 'BDT')));
    v_created_at TIMESTAMPTZ;
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Authentication required';
    END IF;
    IF NOT public.is_super_admin() THEN
        RAISE EXCEPTION 'FORBIDDEN: SUPER_ADMIN access required';
    END IF;
    IF char_length(v_clean_name) < 2 OR char_length(v_clean_name) > 100 THEN
        RAISE EXCEPTION 'Family name must be between 2 and 100 characters';
    END IF;
    IF v_clean_currency !~ '^[A-Z]{3}$' THEN
        v_clean_currency := 'BDT';
    END IF;

    INSERT INTO public.profiles (id, display_name)
    VALUES (v_uid, 'Admin')
    ON CONFLICT (id) DO NOTHING;

    SELECT COALESCE(NULLIF(btrim(display_name), ''), 'Admin')
      INTO v_owner_name
      FROM public.profiles
     WHERE id = v_uid;

    INSERT INTO public.families (name, currency, created_by)
    VALUES (v_clean_name, v_clean_currency, v_uid)
    RETURNING id, created_at INTO v_family_id, v_created_at;

    INSERT INTO public.family_members (family_id, user_id, display_name, role, status)
    VALUES (v_family_id, v_uid, v_owner_name, 'OWNER', 'ACTIVE');

    INSERT INTO public.audit_logs (family_id, actor_user_id, action, target_type, target_id, summary)
    VALUES (v_family_id, v_uid, 'FAMILY_CREATED', 'FAMILY', v_family_id, 'Created family group by SUPER_ADMIN');

    PERFORM public._log_admin_action(
        'ADMIN_CREATE_FAMILY',
        v_family_id,
        NULL,
        'Created family: ' || v_clean_name,
        jsonb_build_object('currency', v_clean_currency)
    );

    RETURN jsonb_build_object(
        'id', v_family_id,
        'name', v_clean_name,
        'currency', v_clean_currency,
        'isArchived', FALSE,
        'ownerUserId', v_uid,
        'ownerName', v_owner_name,
        'activeMemberCount', 1,
        'sharedWalletCount', 0,
        'sharedBalancePoysha', 0,
        'createdAt', v_created_at
    );
END;
$$;

REVOKE ALL ON FUNCTION public.admin_create_family(TEXT, TEXT) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.admin_create_family(TEXT, TEXT) TO authenticated;
