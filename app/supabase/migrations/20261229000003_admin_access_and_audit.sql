-- =============================================================================
-- Finance Manager — Admin + Family Access System (Additive Migration 003)
--
-- Strict Preservation:
--   - Additive only: does NOT alter, drop, or reset existing Phase 4 tables.
--   - Preserves all existing Family Owner & Member RLS policies and private wallets.
--   - Zero client self-escalation: roles are enforced exclusively server-side.
--   - Admin audit log is strictly immutable (UPDATE/DELETE blocked by trigger).
--
-- Bootstrap your first SUPER_ADMIN in the Supabase SQL Editor (server-side):
--   INSERT INTO public.app_roles (user_id, role)
--   SELECT id, 'SUPER_ADMIN'
--     FROM auth.users
--    WHERE email = 'YOUR_ADMIN_EMAIL@example.com'
--   ON CONFLICT (user_id) DO UPDATE SET role = 'SUPER_ADMIN', is_restricted = FALSE;
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1. Server-Side Application Roles (SUPER_ADMIN / FAMILY_OWNER / FAMILY_MEMBER)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.app_roles (
    user_id            UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    role               TEXT NOT NULL DEFAULT 'FAMILY_MEMBER'
                       CHECK (role IN ('SUPER_ADMIN', 'FAMILY_OWNER', 'FAMILY_MEMBER')),
    is_restricted      BOOLEAN NOT NULL DEFAULT FALSE,
    restriction_reason TEXT NOT NULL DEFAULT '',
    assigned_by        UUID REFERENCES auth.users(id) ON DELETE SET NULL,
    assigned_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

DROP TRIGGER IF EXISTS trg_app_roles_updated_at ON public.app_roles;
CREATE TRIGGER trg_app_roles_updated_at
    BEFORE UPDATE ON public.app_roles
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();

ALTER TABLE public.app_roles ENABLE ROW LEVEL SECURITY;

-- Users can only read their own role; no direct client INSERT/UPDATE/DELETE allowed.
DROP POLICY IF EXISTS app_roles_select_self ON public.app_roles;
CREATE POLICY app_roles_select_self ON public.app_roles
    FOR SELECT USING (user_id = auth.uid());

-- -----------------------------------------------------------------------------
-- 2. Immutable Administrative Audit Logs
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.admin_audit_logs (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    admin_user_id     UUID NOT NULL REFERENCES auth.users(id) ON DELETE RESTRICT,
    action            TEXT NOT NULL CHECK (char_length(btrim(action)) BETWEEN 1 AND 80),
    target_family_id  UUID REFERENCES public.families(id) ON DELETE SET NULL,
    target_user_id    UUID REFERENCES auth.users(id) ON DELETE SET NULL,
    summary           TEXT NOT NULL DEFAULT '',
    metadata          JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_admin_audit_admin ON public.admin_audit_logs(admin_user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_admin_audit_family ON public.admin_audit_logs(target_family_id, created_at DESC);

ALTER TABLE public.admin_audit_logs ENABLE ROW LEVEL SECURITY;

-- Hard immutability: block UPDATE and DELETE unconditionally even for admins.
CREATE OR REPLACE FUNCTION public.prevent_admin_audit_mutation()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'admin_audit_logs is immutable and cannot be modified or deleted';
END;
$$;

DROP TRIGGER IF EXISTS trg_admin_audit_logs_immutable ON public.admin_audit_logs;
CREATE TRIGGER trg_admin_audit_logs_immutable
    BEFORE UPDATE OR DELETE ON public.admin_audit_logs
    FOR EACH ROW EXECUTE FUNCTION public.prevent_admin_audit_mutation();

-- -----------------------------------------------------------------------------
-- 3. Server-Side Role Verification Helpers (pinned to auth.uid())
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.is_super_admin()
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT auth.uid() IS NOT NULL AND EXISTS (
        SELECT 1
          FROM public.app_roles ar
         WHERE ar.user_id = auth.uid()
           AND ar.role = 'SUPER_ADMIN'
           AND ar.is_restricted = FALSE
    );
$$;

-- Only verified SUPER_ADMIN can SELECT admin_audit_logs; writes happen ONLY via RPC.
DROP POLICY IF EXISTS admin_audit_select_super_admin ON public.admin_audit_logs;
CREATE POLICY admin_audit_select_super_admin ON public.admin_audit_logs
    FOR SELECT USING (public.is_super_admin());

-- Helper to append immutable admin audit records inside SECURITY DEFINER RPCs.
CREATE OR REPLACE FUNCTION public._log_admin_action(
    p_action TEXT,
    p_target_family_id UUID DEFAULT NULL,
    p_target_user_id UUID DEFAULT NULL,
    p_summary TEXT DEFAULT '',
    p_metadata JSONB DEFAULT '{}'::jsonb
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    IF auth.uid() IS NULL THEN
        RAISE EXCEPTION 'Authentication required';
    END IF;
    INSERT INTO public.admin_audit_logs (
        admin_user_id, action, target_family_id, target_user_id, summary, metadata
    ) VALUES (
        auth.uid(), p_action, p_target_family_id, p_target_user_id, COALESCE(p_summary, ''), COALESCE(p_metadata, '{}'::jsonb)
    );
END;
$$;

-- -----------------------------------------------------------------------------
-- 4. Caller Role Check RPC (never trusts client role values)
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.get_my_access_role()
RETURNS JSONB
LANGUAGE plpgsql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_app_role public.app_roles%ROWTYPE;
    v_owns_family BOOLEAN := FALSE;
    v_effective_role TEXT := 'FAMILY_MEMBER';
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Authentication required';
    END IF;

    SELECT * INTO v_app_role FROM public.app_roles WHERE user_id = v_uid;

    SELECT EXISTS (
        SELECT 1
          FROM public.family_members fm
         WHERE fm.user_id = v_uid
           AND fm.role = 'OWNER'
           AND fm.status = 'ACTIVE'
    ) INTO v_owns_family;

    IF v_app_role.user_id IS NOT NULL AND v_app_role.role = 'SUPER_ADMIN' THEN
        v_effective_role := 'SUPER_ADMIN';
    ELSIF v_owns_family OR (v_app_role.user_id IS NOT NULL AND v_app_role.role = 'FAMILY_OWNER') THEN
        v_effective_role := 'FAMILY_OWNER';
    ELSE
        v_effective_role := 'FAMILY_MEMBER';
    END IF;

    RETURN jsonb_build_object(
        'userId', v_uid,
        'role', v_effective_role,
        'isRestricted', COALESCE(v_app_role.is_restricted, FALSE),
        'restrictionReason', COALESCE(v_app_role.restriction_reason, '')
    );
END;
$$;

-- -----------------------------------------------------------------------------
-- 5. Protected SUPER_ADMIN RPCs (every access is strictly audited)
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.admin_list_families()
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_rows JSONB;
BEGIN
    IF NOT public.is_super_admin() THEN
        RAISE EXCEPTION 'FORBIDDEN: SUPER_ADMIN access required';
    END IF;

    SELECT COALESCE(
        jsonb_agg(
            jsonb_build_object(
                'id', f.id,
                'name', f.name,
                'currency', f.currency,
                'isArchived', f.is_archived,
                'createdAt', f.created_at,
                'ownerUserId', f.created_by,
                'ownerName', COALESCE(p.display_name, 'Owner'),
                'activeMemberCount', (SELECT COUNT(*) FROM public.family_members fm WHERE fm.family_id = f.id AND fm.status = 'ACTIVE'),
                'sharedWalletCount', (SELECT COUNT(*) FROM public.accounts a WHERE a.family_id = f.id AND a.ownership_mode <> 'PRIVATE' AND a.is_archived = FALSE),
                'sharedBalancePoysha', COALESCE((SELECT SUM(a.cached_balance_poysha) FROM public.accounts a WHERE a.family_id = f.id AND a.ownership_mode <> 'PRIVATE' AND a.is_archived = FALSE), 0)
            )
            ORDER BY f.created_at DESC
        ),
        '[]'::jsonb
    )
    INTO v_rows
    FROM public.families f
    LEFT JOIN public.profiles p ON p.id = f.created_by;

    PERFORM public._log_admin_action('ADMIN_LIST_FAMILIES', NULL, NULL, 'Listed all registered families');
    RETURN jsonb_build_object('families', v_rows);
END;
$$;

CREATE OR REPLACE FUNCTION public.admin_get_family_overview(p_family_id UUID)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_family public.families%ROWTYPE;
    v_members JSONB;
    v_wallets JSONB;
    v_tx_count BIGINT;
    v_pending_allowances BIGINT;
    v_pending_requests BIGINT;
BEGIN
    IF NOT public.is_super_admin() THEN
        RAISE EXCEPTION 'FORBIDDEN: SUPER_ADMIN access required';
    END IF;

    SELECT * INTO v_family FROM public.families WHERE id = p_family_id;
    IF v_family.id IS NULL THEN
        RAISE EXCEPTION 'Family not found';
    END IF;

    SELECT COALESCE(
        jsonb_agg(
            jsonb_build_object(
                'memberId', fm.id,
                'userId', fm.user_id,
                'displayName', fm.display_name,
                'phoneMasked', fm.phone_masked,
                'role', fm.role,
                'status', fm.status,
                'isRestricted', COALESCE(ar.is_restricted, FALSE)
            )
            ORDER BY fm.role, fm.display_name
        ),
        '[]'::jsonb
    )
    INTO v_members
    FROM public.family_members fm
    LEFT JOIN public.app_roles ar ON ar.user_id = fm.user_id
    WHERE fm.family_id = p_family_id;

    -- Family-authorized wallets (SHARED/FAMILY only; raw SMS/notifications never exist in cloud)
    SELECT COALESCE(
        jsonb_agg(
            jsonb_build_object(
                'id', a.id,
                'name', a.name,
                'accountType', a.account_type,
                'ownershipMode', a.ownership_mode,
                'balancePoysha', a.cached_balance_poysha,
                'isArchived', a.is_archived
            )
            ORDER BY a.name
        ),
        '[]'::jsonb
    )
    INTO v_wallets
    FROM public.accounts a
    WHERE a.family_id = p_family_id
      AND a.ownership_mode <> 'PRIVATE';

    SELECT COUNT(*) INTO v_tx_count
      FROM public.transactions t
     WHERE t.family_id = p_family_id AND t.is_archived = FALSE;

    SELECT COUNT(*) INTO v_pending_allowances
      FROM public.allowance_requests ar
     WHERE ar.family_id = p_family_id AND ar.status = 'PENDING';

    SELECT COUNT(*) INTO v_pending_requests
      FROM public.transfer_requests tr
     WHERE tr.family_id = p_family_id AND tr.status IN ('PENDING', 'PARTIALLY_APPROVED');

    PERFORM public._log_admin_action(
        'ADMIN_VIEW_FAMILY',
        p_family_id,
        NULL,
        'Accessed family overview: ' || v_family.name,
        jsonb_build_object('txCount', v_tx_count)
    );

    RETURN jsonb_build_object(
        'familyId', v_family.id,
        'familyName', v_family.name,
        'currency', v_family.currency,
        'members', v_members,
        'wallets', v_wallets,
        'transactionCount', v_tx_count,
        'pendingAllowances', v_pending_allowances,
        'pendingRequests', v_pending_requests
    );
END;
$$;

CREATE OR REPLACE FUNCTION public.admin_set_member_role(
    p_family_id UUID,
    p_target_user_id UUID,
    p_new_role TEXT
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    IF NOT public.is_super_admin() THEN
        RAISE EXCEPTION 'FORBIDDEN: SUPER_ADMIN access required';
    END IF;
    IF p_new_role NOT IN ('OWNER', 'ADMIN', 'MEMBER') THEN
        RAISE EXCEPTION 'Invalid role. Allowed: OWNER, ADMIN, MEMBER';
    END IF;

    UPDATE public.family_members
       SET role = p_new_role,
           version = version + 1
     WHERE family_id = p_family_id
       AND user_id = p_target_user_id
       AND status = 'ACTIVE';

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Active family member not found';
    END IF;

    PERFORM public._log_admin_action(
        'ADMIN_UPDATE_MEMBER_ROLE',
        p_family_id,
        p_target_user_id,
        'Updated member role to ' || p_new_role,
        jsonb_build_object('newRole', p_new_role)
    );
END;
$$;

CREATE OR REPLACE FUNCTION public.admin_remove_family_member(
    p_family_id UUID,
    p_target_user_id UUID
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    IF NOT public.is_super_admin() THEN
        RAISE EXCEPTION 'FORBIDDEN: SUPER_ADMIN access required';
    END IF;

    UPDATE public.family_members
       SET status = 'REMOVED',
           removed_at = NOW(),
           removed_by = auth.uid(),
           version = version + 1
     WHERE family_id = p_family_id
       AND user_id = p_target_user_id
       AND status = 'ACTIVE';

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Active family member not found';
    END IF;

    PERFORM public._log_admin_action(
        'ADMIN_REMOVE_MEMBER',
        p_family_id,
        p_target_user_id,
        'Removed member from family'
    );
END;
$$;

CREATE OR REPLACE FUNCTION public.admin_set_user_restriction(
    p_target_user_id UUID,
    p_restricted BOOLEAN,
    p_reason TEXT DEFAULT ''
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    IF NOT public.is_super_admin() THEN
        RAISE EXCEPTION 'FORBIDDEN: SUPER_ADMIN access required';
    END IF;
    IF p_target_user_id = auth.uid() AND p_restricted THEN
        RAISE EXCEPTION 'Cannot restrict your own SUPER_ADMIN account';
    END IF;

    INSERT INTO public.app_roles (user_id, role, is_restricted, restriction_reason, assigned_by)
    VALUES (p_target_user_id, 'FAMILY_MEMBER', p_restricted, COALESCE(p_reason, ''), auth.uid())
    ON CONFLICT (user_id) DO UPDATE
       SET is_restricted = p_restricted,
           restriction_reason = COALESCE(p_reason, ''),
           assigned_by = auth.uid();

    PERFORM public._log_admin_action(
        CASE WHEN p_restricted THEN 'ADMIN_RESTRICT_USER' ELSE 'ADMIN_RESTORE_USER' END,
        NULL,
        p_target_user_id,
        CASE WHEN p_restricted THEN 'Restricted account access' ELSE 'Restored account access' END,
        jsonb_build_object('reason', COALESCE(p_reason, ''))
    );
END;
$$;

CREATE OR REPLACE FUNCTION public.admin_get_system_status()
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_families BIGINT;
    v_profiles BIGINT;
    v_active_devices BIGINT;
    v_revoked_devices BIGINT;
    v_pending_allowances BIGINT;
    v_pending_requests BIGINT;
    v_audit_count BIGINT;
BEGIN
    IF NOT public.is_super_admin() THEN
        RAISE EXCEPTION 'FORBIDDEN: SUPER_ADMIN access required';
    END IF;

    SELECT COUNT(*) INTO v_families FROM public.families WHERE is_archived = FALSE;
    SELECT COUNT(*) INTO v_profiles FROM public.profiles;
    SELECT COUNT(*) INTO v_active_devices FROM public.sync_devices WHERE is_revoked = FALSE;
    SELECT COUNT(*) INTO v_revoked_devices FROM public.sync_devices WHERE is_revoked = TRUE;
    SELECT COUNT(*) INTO v_pending_allowances FROM public.allowance_requests WHERE status = 'PENDING';
    SELECT COUNT(*) INTO v_pending_requests FROM public.transfer_requests WHERE status IN ('PENDING', 'PARTIALLY_APPROVED');
    SELECT COUNT(*) INTO v_audit_count FROM public.admin_audit_logs;

    PERFORM public._log_admin_action('ADMIN_VIEW_SYSTEM_STATUS', NULL, NULL, 'Viewed system health dashboard');

    RETURN jsonb_build_object(
        'totalFamilies', v_families,
        'totalProfiles', v_profiles,
        'activeDevices', v_active_devices,
        'revokedDevices', v_revoked_devices,
        'pendingAllowances', v_pending_allowances,
        'pendingRequests', v_pending_requests,
        'adminAuditCount', v_audit_count,
        'serverTime', NOW()
    );
END;
$$;

CREATE OR REPLACE FUNCTION public.admin_get_audit_logs(p_limit INT DEFAULT 100)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_rows JSONB;
    v_safe_limit INT := LEAST(GREATEST(COALESCE(p_limit, 100), 1), 500);
BEGIN
    IF NOT public.is_super_admin() THEN
        RAISE EXCEPTION 'FORBIDDEN: SUPER_ADMIN access required';
    END IF;

    SELECT COALESCE(
        jsonb_agg(
            jsonb_build_object(
                'id', a.id,
                'adminUserId', a.admin_user_id,
                'adminName', COALESCE(p.display_name, 'Admin'),
                'action', a.action,
                'targetFamilyId', a.target_family_id,
                'targetFamilyName', COALESCE(f.name, ''),
                'targetUserId', a.target_user_id,
                'summary', a.summary,
                'createdAt', a.created_at
            )
            ORDER BY a.created_at DESC
        ),
        '[]'::jsonb
    )
    INTO v_rows
    FROM (
        SELECT * FROM public.admin_audit_logs ORDER BY created_at DESC LIMIT v_safe_limit
    ) a
    LEFT JOIN public.profiles p ON p.id = a.admin_user_id
    LEFT JOIN public.families f ON f.id = a.target_family_id;

    RETURN jsonb_build_object('logs', v_rows);
END;
$$;

-- Restrict direct RPC execution of internal helper from PostgREST public/anon roles
REVOKE ALL ON FUNCTION public._log_admin_action(TEXT, UUID, UUID, TEXT, JSONB) FROM PUBLIC, anon, authenticated;
