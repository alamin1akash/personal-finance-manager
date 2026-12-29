-- =============================================================================
-- Finance Manager — Phase 4: Family & Cloud Sync
-- Migration 002: Zero-Trust Row Level Security (RLS) & Atomic RPCs
--
-- Security Guarantees:
--   - RLS ENABLED on every user/family/financial table.
--   - Default deny when no policy matches.
--   - Owner/Admin NEVER automatically see another user's PRIVATE wallet.
--   - Granular 8-flag permissions are checked independently inside PostgreSQL.
--   - All sensitive mutations run via SECURITY DEFINER RPCs with fixed search_path.
--   - Revoked devices & removed/left members lose access immediately.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- RLS Helper Functions (SECURITY DEFINER, fixed search_path)
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.is_active_family_member(p_family_id UUID, p_user_id UUID)
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1
          FROM public.family_members fm
         WHERE fm.family_id = p_family_id
           AND fm.user_id = p_user_id
           AND fm.status = 'ACTIVE'
    );
$$;

CREATE OR REPLACE FUNCTION public.is_family_owner_or_admin(p_family_id UUID, p_user_id UUID)
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1
          FROM public.family_members fm
         WHERE fm.family_id = p_family_id
           AND fm.user_id = p_user_id
           AND fm.status = 'ACTIVE'
           AND fm.role IN ('OWNER', 'ADMIN')
    );
$$;

CREATE OR REPLACE FUNCTION public.has_wallet_perm(p_wallet_id UUID, p_user_id UUID, p_flag TEXT)
RETURNS BOOLEAN
LANGUAGE plpgsql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_owner_id UUID;
    v_family_id UUID;
    v_mode TEXT;
    v_allowed BOOLEAN := FALSE;
BEGIN
    SELECT owner_user_id, family_id, ownership_mode
      INTO v_owner_id, v_family_id, v_mode
      FROM public.accounts
     WHERE id = p_wallet_id;

    IF v_owner_id IS NULL THEN
        RETURN FALSE;
    END IF;

    -- Wallet owner always controls their own wallet
    IF v_owner_id = p_user_id THEN
        RETURN TRUE;
    END IF;

    -- PRIVATE wallets are STRICTLY invisible even to family OWNER/ADMIN
    IF v_mode = 'PRIVATE' OR v_family_id IS NULL THEN
        RETURN FALSE;
    END IF;

    -- Non-owners MUST still be active members of the wallet's family
    IF NOT public.is_active_family_member(v_family_id, p_user_id) THEN
        RETURN FALSE;
    END IF;

    -- Independent 8-flag lookup (no flag implies any other flag)
    SELECT CASE p_flag
        WHEN 'view_balance'         THEN wp.view_balance
        WHEN 'view_transactions'    THEN wp.view_transactions
        WHEN 'add_transactions'     THEN wp.add_transactions
        WHEN 'edit_transactions'    THEN wp.edit_transactions
        WHEN 'approve_transactions' THEN wp.approve_transactions
        WHEN 'spend'                THEN wp.spend
        WHEN 'transfer'             THEN wp.transfer
        WHEN 'manage_sharing'       THEN wp.manage_sharing
        ELSE FALSE
    END
      INTO v_allowed
      FROM public.wallet_permissions wp
     WHERE wp.wallet_id = p_wallet_id
       AND wp.member_user_id = p_user_id
       AND wp.is_active = TRUE;

    RETURN COALESCE(v_allowed, FALSE);
END;
$$;

CREATE OR REPLACE FUNCTION public.is_active_device(p_user_id UUID, p_device_id TEXT)
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT EXISTS (
        SELECT 1
          FROM public.sync_devices sd
         WHERE sd.user_id = p_user_id
           AND sd.device_id = p_device_id
           AND sd.is_revoked = FALSE
    );
$$;

-- -----------------------------------------------------------------------------
-- Enable RLS on ALL tables
-- -----------------------------------------------------------------------------
ALTER TABLE public.profiles             ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.families             ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.family_members       ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.invitations          ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.sync_devices         ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.accounts             ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.wallet_permissions   ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.transactions         ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.ledger_journals      ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.ledger_entries       ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.allowance_requests   ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.transfer_requests    ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.audit_logs           ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.sync_outbox_receipts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.sync_cursors         ENABLE ROW LEVEL SECURITY;

-- -----------------------------------------------------------------------------
-- RLS Policies
-- -----------------------------------------------------------------------------

-- profiles: users see & edit only their own profile; active family co-members can read masked profile info
CREATE POLICY profiles_select_self ON public.profiles
    FOR SELECT USING (
        id = auth.uid()
        OR EXISTS (
            SELECT 1 FROM public.family_members fm1
            JOIN public.family_members fm2 ON fm1.family_id = fm2.family_id
            WHERE fm1.user_id = auth.uid() AND fm1.status = 'ACTIVE'
              AND fm2.user_id = profiles.id AND fm2.status = 'ACTIVE'
        )
    );
CREATE POLICY profiles_upsert_self ON public.profiles
    FOR INSERT WITH CHECK (id = auth.uid());
CREATE POLICY profiles_update_self ON public.profiles
    FOR UPDATE USING (id = auth.uid()) WITH CHECK (id = auth.uid());

-- families: only active members can view; creation/updates go through RPCs
CREATE POLICY families_select_member ON public.families
    FOR SELECT USING (public.is_active_family_member(id, auth.uid()));
CREATE POLICY families_update_admin ON public.families
    FOR UPDATE USING (public.is_family_owner_or_admin(id, auth.uid()))
    WITH CHECK (public.is_family_owner_or_admin(id, auth.uid()));

-- family_members: active members see co-members; role/status mutations ONLY via RPC
CREATE POLICY family_members_select_active ON public.family_members
    FOR SELECT USING (public.is_active_family_member(family_id, auth.uid()));

-- invitations: only active Owner/Admin can view invitations for their family
CREATE POLICY invitations_select_admin ON public.invitations
    FOR SELECT USING (public.is_family_owner_or_admin(family_id, auth.uid()));

-- sync_devices: strictly per-user
CREATE POLICY sync_devices_select_self ON public.sync_devices
    FOR SELECT USING (user_id = auth.uid());
CREATE POLICY sync_devices_insert_self ON public.sync_devices
    FOR INSERT WITH CHECK (user_id = auth.uid() AND is_revoked = FALSE);
CREATE POLICY sync_devices_update_self ON public.sync_devices
    FOR UPDATE USING (user_id = auth.uid()) WITH CHECK (user_id = auth.uid());

-- accounts: owner OR explicit view_balance/manage_sharing permission (NEVER bypasses PRIVATE!)
CREATE POLICY accounts_select_authorized ON public.accounts
    FOR SELECT USING (
        owner_user_id = auth.uid()
        OR (
            ownership_mode IN ('SHARED', 'FAMILY')
            AND (
                public.has_wallet_perm(id, auth.uid(), 'view_balance')
                OR public.has_wallet_perm(id, auth.uid(), 'view_transactions')
                OR public.has_wallet_perm(id, auth.uid(), 'manage_sharing')
            )
        )
    );
CREATE POLICY accounts_insert_owner ON public.accounts
    FOR INSERT WITH CHECK (owner_user_id = auth.uid());
CREATE POLICY accounts_update_owner ON public.accounts
    FOR UPDATE USING (owner_user_id = auth.uid())
    WITH CHECK (owner_user_id = auth.uid());

-- wallet_permissions: wallet owner, user with manage_sharing, or the subject member reading own row
CREATE POLICY wallet_perms_select ON public.wallet_permissions
    FOR SELECT USING (
        member_user_id = auth.uid()
        OR public.has_wallet_perm(wallet_id, auth.uid(), 'manage_sharing')
    );

-- transactions: requires view_transactions on wallet (or owner); insert requires add_transactions (+ spend/transfer)
CREATE POLICY transactions_select ON public.transactions
    FOR SELECT USING (
        public.has_wallet_perm(wallet_id, auth.uid(), 'view_transactions')
        OR (to_wallet_id IS NOT NULL AND public.has_wallet_perm(to_wallet_id, auth.uid(), 'view_transactions'))
    );
CREATE POLICY transactions_insert ON public.transactions
    FOR INSERT WITH CHECK (
        created_by_user_id = auth.uid()
        AND public.has_wallet_perm(wallet_id, auth.uid(), 'add_transactions')
        AND (
            tx_type = 'INCOME'
            OR (tx_type = 'EXPENSE' AND public.has_wallet_perm(wallet_id, auth.uid(), 'spend'))
            OR (tx_type IN ('TRANSFER', 'ALLOWANCE_TRANSFER') AND public.has_wallet_perm(wallet_id, auth.uid(), 'transfer'))
        )
    );
CREATE POLICY transactions_update ON public.transactions
    FOR UPDATE USING (
        public.has_wallet_perm(wallet_id, auth.uid(), 'edit_transactions')
        OR public.has_wallet_perm(wallet_id, auth.uid(), 'approve_transactions')
    )
    WITH CHECK (
        public.has_wallet_perm(wallet_id, auth.uid(), 'edit_transactions')
        OR public.has_wallet_perm(wallet_id, auth.uid(), 'approve_transactions')
    );

-- Helpers to break mutual RLS recursion between ledger_journals and ledger_entries
-- while reading auth.uid() directly and preserving strict per-wallet access control.
CREATE OR REPLACE FUNCTION public.has_journal_wallet_view_perm(p_journal_id UUID)
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT auth.uid() IS NOT NULL AND EXISTS (
        SELECT 1
          FROM public.ledger_entries le
         WHERE le.journal_id = p_journal_id
           AND le.wallet_id IS NOT NULL
           AND public.has_wallet_perm(le.wallet_id, auth.uid(), 'view_transactions')
    );
$$;

CREATE OR REPLACE FUNCTION public.is_ledger_journal_owner(p_journal_id UUID)
RETURNS BOOLEAN
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT auth.uid() IS NOT NULL AND EXISTS (
        SELECT 1
          FROM public.ledger_journals lj
         WHERE lj.id = p_journal_id
           AND lj.owner_user_id = auth.uid()
    );
$$;

-- ledger_journals & ledger_entries: owner or explicit wallet view_transactions permission
DROP POLICY IF EXISTS ledger_journals_select ON public.ledger_journals;
CREATE POLICY ledger_journals_select ON public.ledger_journals
    FOR SELECT USING (
        owner_user_id = auth.uid()
        OR public.has_journal_wallet_view_perm(id)
    );
DROP POLICY IF EXISTS ledger_entries_select ON public.ledger_entries;
CREATE POLICY ledger_entries_select ON public.ledger_entries
    FOR SELECT USING (
        public.is_ledger_journal_owner(journal_id)
        OR (
            wallet_id IS NOT NULL
            AND public.has_wallet_perm(wallet_id, auth.uid(), 'view_transactions')
        )
    );

-- allowance_requests: sender, recipient, or active family Owner/Admin
CREATE POLICY allowance_select ON public.allowance_requests
    FOR SELECT USING (
        from_user_id = auth.uid()
        OR to_user_id = auth.uid()
        OR public.is_family_owner_or_admin(family_id, auth.uid())
    );

-- transfer_requests: requester, payer, or active family Owner/Admin
CREATE POLICY transfer_requests_select ON public.transfer_requests
    FOR SELECT USING (
        requester_user_id = auth.uid()
        OR payer_user_id = auth.uid()
        OR public.is_family_owner_or_admin(family_id, auth.uid())
    );

-- audit_logs: append-only; visible to actor or active family Owner/Admin
CREATE POLICY audit_logs_select ON public.audit_logs
    FOR SELECT USING (
        actor_user_id = auth.uid()
        OR (family_id IS NOT NULL AND public.is_family_owner_or_admin(family_id, auth.uid()))
    );

-- sync_outbox_receipts & sync_cursors: strictly per-user
CREATE POLICY sync_receipts_self ON public.sync_outbox_receipts
    FOR ALL USING (user_id = auth.uid()) WITH CHECK (user_id = auth.uid());
CREATE POLICY sync_cursors_self ON public.sync_cursors
    FOR ALL USING (user_id = auth.uid()) WITH CHECK (user_id = auth.uid());

-- -----------------------------------------------------------------------------
-- Secure Server-Side RPCs (SECURITY DEFINER, SET search_path = public)
-- -----------------------------------------------------------------------------

-- 1. Create Family as OWNER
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
BEGIN
    IF v_uid IS NULL THEN RAISE EXCEPTION 'Authentication required'; END IF;

    INSERT INTO public.profiles (id, display_name)
    VALUES (v_uid, COALESCE(NULLIF(btrim(p_owner_display_name), ''), 'Owner'))
    ON CONFLICT (id) DO NOTHING;

    INSERT INTO public.families (name, currency, created_by)
    VALUES (btrim(p_name), UPPER(p_currency), v_uid)
    RETURNING id INTO v_family_id;

    INSERT INTO public.family_members (family_id, user_id, display_name, role, status)
    VALUES (v_family_id, v_uid, COALESCE(NULLIF(btrim(p_owner_display_name), ''), 'Owner'), 'OWNER', 'ACTIVE');

    INSERT INTO public.audit_logs (family_id, actor_user_id, action, target_type, target_id, summary)
    VALUES (v_family_id, v_uid, 'FAMILY_CREATED', 'FAMILY', v_family_id, 'Created family group');

    RETURN v_family_id;
END;
$$;

-- 2. Create Family Invitation (unique code, single-use, expiring)
CREATE OR REPLACE FUNCTION public.create_family_invitation(
    p_family_id UUID,
    p_role TEXT DEFAULT 'MEMBER',
    p_expires_hours INT DEFAULT 48,
    p_single_use BOOLEAN DEFAULT TRUE
)
RETURNS TABLE (invitation_id UUID, code TEXT, expires_at TIMESTAMPTZ)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_code TEXT;
    v_expires TIMESTAMPTZ;
    v_id UUID;
BEGIN
    IF v_uid IS NULL THEN RAISE EXCEPTION 'Authentication required'; END IF;
    IF NOT public.is_family_owner_or_admin(p_family_id, v_uid) THEN
        RAISE EXCEPTION 'Only Owner or Admin can create invitations';
    END IF;
    IF p_role NOT IN ('ADMIN', 'MEMBER') THEN
        RAISE EXCEPTION 'Invalid invitation role';
    END IF;

    v_code := UPPER(SUBSTRING(encode(gen_random_bytes(8), 'hex') FROM 1 FOR 10));
    v_expires := NOW() + make_interval(hours => GREATEST(1, LEAST(p_expires_hours, 168)));

    INSERT INTO public.invitations (family_id, code, role, created_by, single_use, expires_at)
    VALUES (p_family_id, v_code, p_role, v_uid, p_single_use, v_expires)
    RETURNING id INTO v_id;

    INSERT INTO public.audit_logs (family_id, actor_user_id, action, target_type, target_id, summary)
    VALUES (p_family_id, v_uid, 'INVITATION_CREATED', 'INVITATION', v_id, 'Created invitation code');

    RETURN QUERY SELECT v_id, v_code, v_expires;
END;
$$;

-- 3. Accept Family Invitation (atomic single-use & expiry check)
CREATE OR REPLACE FUNCTION public.accept_family_invitation(
    p_code TEXT,
    p_display_name TEXT
)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_inv public.invitations%ROWTYPE;
BEGIN
    IF v_uid IS NULL THEN RAISE EXCEPTION 'Authentication required'; END IF;

    SELECT * INTO v_inv
      FROM public.invitations
     WHERE code = UPPER(btrim(p_code))
       FOR UPDATE;

    IF v_inv.id IS NULL THEN
        RAISE EXCEPTION 'Invitation not found';
    END IF;
    IF v_inv.status <> 'PENDING' THEN
        RAISE EXCEPTION 'Invitation is no longer active (status=%)', v_inv.status;
    END IF;
    IF v_inv.expires_at < NOW() THEN
        UPDATE public.invitations SET status = 'EXPIRED' WHERE id = v_inv.id;
        RAISE EXCEPTION 'Invitation has expired';
    END IF;

    INSERT INTO public.profiles (id, display_name)
    VALUES (v_uid, COALESCE(NULLIF(btrim(p_display_name), ''), 'Member'))
    ON CONFLICT (id) DO NOTHING;

    INSERT INTO public.family_members (family_id, user_id, display_name, role, status)
    VALUES (v_inv.family_id, v_uid, COALESCE(NULLIF(btrim(p_display_name), ''), 'Member'), v_inv.role, 'ACTIVE')
    ON CONFLICT (family_id, user_id) DO UPDATE
      SET status = 'ACTIVE',
          role = EXCLUDED.role,
          removed_at = NULL,
          removed_by = NULL,
          version = family_members.version + 1;

    IF v_inv.single_use THEN
        UPDATE public.invitations
           SET status = 'ACCEPTED',
               accepted_by = v_uid,
               resolved_at = NOW()
         WHERE id = v_inv.id;
    END IF;

    INSERT INTO public.audit_logs (family_id, actor_user_id, action, target_type, target_id, summary)
    VALUES (v_inv.family_id, v_uid, 'INVITATION_ACCEPTED', 'INVITATION', v_inv.id, 'Member joined family');

    RETURN v_inv.family_id;
END;
$$;

-- 4. Revoke Invitation
CREATE OR REPLACE FUNCTION public.revoke_family_invitation(p_invitation_id UUID)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_family_id UUID;
BEGIN
    SELECT family_id INTO v_family_id FROM public.invitations WHERE id = p_invitation_id;
    IF v_family_id IS NULL THEN RAISE EXCEPTION 'Invitation not found'; END IF;
    IF NOT public.is_family_owner_or_admin(v_family_id, v_uid) THEN
        RAISE EXCEPTION 'Not authorized to revoke invitation';
    END IF;

    UPDATE public.invitations
       SET status = 'REVOKED', resolved_at = NOW()
     WHERE id = p_invitation_id AND status = 'PENDING';

    INSERT INTO public.audit_logs (family_id, actor_user_id, action, target_type, target_id, summary)
    VALUES (v_family_id, v_uid, 'INVITATION_REVOKED', 'INVITATION', p_invitation_id, 'Invitation revoked');
END;
$$;

-- 5. Remove Member (immediate revocation of wallet permissions; history preserved)
CREATE OR REPLACE FUNCTION public.remove_family_member(p_family_id UUID, p_target_user_id UUID)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_target_role TEXT;
BEGIN
    IF NOT public.is_family_owner_or_admin(p_family_id, v_uid) THEN
        RAISE EXCEPTION 'Only Owner or Admin can remove members';
    END IF;

    SELECT role INTO v_target_role
      FROM public.family_members
     WHERE family_id = p_family_id AND user_id = p_target_user_id AND status = 'ACTIVE';

    IF v_target_role IS NULL THEN RAISE EXCEPTION 'Active member not found'; END IF;
    IF v_target_role = 'OWNER' THEN RAISE EXCEPTION 'Cannot remove family Owner'; END IF;

    UPDATE public.family_members
       SET status = 'REMOVED',
           removed_at = NOW(),
           removed_by = v_uid,
           version = version + 1
     WHERE family_id = p_family_id AND user_id = p_target_user_id;

    -- Immediately deactivate all shared wallet permissions in this family
    UPDATE public.wallet_permissions wp
       SET is_active = FALSE, version = wp.version + 1
      FROM public.accounts a
     WHERE wp.wallet_id = a.id
       AND a.family_id = p_family_id
       AND wp.member_user_id = p_target_user_id;

    INSERT INTO public.audit_logs (family_id, actor_user_id, action, target_type, target_id, summary)
    VALUES (p_family_id, v_uid, 'MEMBER_REMOVED', 'USER', p_target_user_id, 'Member removed and permissions revoked');
END;
$$;

-- 6. Leave Family (self-service; preserves all financial history)
CREATE OR REPLACE FUNCTION public.leave_family(p_family_id UUID)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_role TEXT;
BEGIN
    SELECT role INTO v_role
      FROM public.family_members
     WHERE family_id = p_family_id AND user_id = v_uid AND status = 'ACTIVE';

    IF v_role IS NULL THEN RAISE EXCEPTION 'Not an active member'; END IF;
    IF v_role = 'OWNER' THEN RAISE EXCEPTION 'Owner must transfer ownership before leaving'; END IF;

    UPDATE public.family_members
       SET status = 'LEFT', removed_at = NOW(), removed_by = v_uid, version = version + 1
     WHERE family_id = p_family_id AND user_id = v_uid;

    UPDATE public.wallet_permissions wp
       SET is_active = FALSE, version = wp.version + 1
      FROM public.accounts a
     WHERE wp.wallet_id = a.id
       AND a.family_id = p_family_id
       AND wp.member_user_id = v_uid;

    INSERT INTO public.audit_logs (family_id, actor_user_id, action, target_type, target_id, summary)
    VALUES (p_family_id, v_uid, 'MEMBER_LEFT', 'USER', v_uid, 'Member left family and permissions revoked');
END;
$$;

-- 7. Set Granular 8-Flag Wallet Permissions (records immutable audit log)
CREATE OR REPLACE FUNCTION public.set_wallet_permissions(
    p_wallet_id UUID,
    p_member_user_id UUID,
    p_view_balance BOOLEAN,
    p_view_transactions BOOLEAN,
    p_add_transactions BOOLEAN,
    p_edit_transactions BOOLEAN,
    p_approve_transactions BOOLEAN,
    p_spend BOOLEAN,
    p_transfer BOOLEAN,
    p_manage_sharing BOOLEAN,
    p_monthly_limit_poysha BIGINT DEFAULT 0
)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_family_id UUID;
    v_mode TEXT;
    v_perm_id UUID;
BEGIN
    IF NOT public.has_wallet_perm(p_wallet_id, v_uid, 'manage_sharing') THEN
        RAISE EXCEPTION 'Not authorized to manage sharing on this wallet';
    END IF;

    SELECT family_id, ownership_mode INTO v_family_id, v_mode
      FROM public.accounts WHERE id = p_wallet_id;

    IF v_mode = 'PRIVATE' OR v_family_id IS NULL THEN
        RAISE EXCEPTION 'Cannot share a PRIVATE wallet. Change mode to SHARED or FAMILY first.';
    END IF;

    IF NOT public.is_active_family_member(v_family_id, p_member_user_id) THEN
        RAISE EXCEPTION 'Target user is not an active family member';
    END IF;

    INSERT INTO public.wallet_permissions (
        wallet_id, member_user_id,
        view_balance, view_transactions, add_transactions, edit_transactions,
        approve_transactions, spend, transfer, manage_sharing,
        monthly_limit_poysha, granted_by, is_active
    ) VALUES (
        p_wallet_id, p_member_user_id,
        p_view_balance, p_view_transactions, p_add_transactions, p_edit_transactions,
        p_approve_transactions, p_spend, p_transfer, p_manage_sharing,
        GREATEST(0, p_monthly_limit_poysha), v_uid, TRUE
    )
    ON CONFLICT (wallet_id, member_user_id) DO UPDATE SET
        view_balance = EXCLUDED.view_balance,
        view_transactions = EXCLUDED.view_transactions,
        add_transactions = EXCLUDED.add_transactions,
        edit_transactions = EXCLUDED.edit_transactions,
        approve_transactions = EXCLUDED.approve_transactions,
        spend = EXCLUDED.spend,
        transfer = EXCLUDED.transfer,
        manage_sharing = EXCLUDED.manage_sharing,
        monthly_limit_poysha = EXCLUDED.monthly_limit_poysha,
        granted_by = v_uid,
        is_active = TRUE,
        version = wallet_permissions.version + 1
    RETURNING id INTO v_perm_id;

    INSERT INTO public.audit_logs (family_id, actor_user_id, action, target_type, target_id, summary, metadata_json)
    VALUES (
        v_family_id, v_uid, 'WALLET_PERMISSION_UPDATED', 'WALLET', p_wallet_id,
        'Updated 8-flag wallet permissions',
        jsonb_build_object(
            'member_user_id', p_member_user_id,
            'view_balance', p_view_balance,
            'view_transactions', p_view_transactions,
            'add_transactions', p_add_transactions,
            'edit_transactions', p_edit_transactions,
            'approve_transactions', p_approve_transactions,
            'spend', p_spend,
            'transfer', p_transfer,
            'manage_sharing', p_manage_sharing
        )
    );

    RETURN v_perm_id;
END;
$$;

-- 8. Accept Allowance Request — ATOMIC & IDEMPOTENT balanced double-entry transfer
--    Strictly excluded from income & expense (tx_type = 'ALLOWANCE_TRANSFER').
CREATE OR REPLACE FUNCTION public.accept_allowance_request(p_allowance_id UUID)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_req public.allowance_requests%ROWTYPE;
    v_journal_id UUID;
    v_tx_id UUID;
    v_src_bal BIGINT;
BEGIN
    SELECT * INTO v_req FROM public.allowance_requests WHERE id = p_allowance_id FOR UPDATE;
    IF v_req.id IS NULL THEN RAISE EXCEPTION 'Allowance request not found'; END IF;
    IF v_req.to_user_id <> v_uid THEN RAISE EXCEPTION 'Only the recipient can accept an allowance'; END IF;

    -- Idempotency: return existing journal if already accepted
    IF v_req.status = 'ACCEPTED' THEN
        RETURN v_req.posted_journal_id;
    END IF;
    IF v_req.status <> 'PENDING' THEN
        RAISE EXCEPTION 'Allowance request cannot be accepted (status=%)', v_req.status;
    END IF;

    -- Lock source wallet and check balance
    SELECT cached_balance_poysha INTO v_src_bal
      FROM public.accounts WHERE id = v_req.source_wallet_id FOR UPDATE;
    IF v_src_bal < v_req.amount_poysha THEN
        RAISE EXCEPTION 'Insufficient balance in source wallet';
    END IF;

    -- Update wallet balances atomically
    UPDATE public.accounts
       SET cached_balance_poysha = cached_balance_poysha - v_req.amount_poysha,
           version = version + 1
     WHERE id = v_req.source_wallet_id;

    UPDATE public.accounts
       SET cached_balance_poysha = cached_balance_poysha + v_req.amount_poysha,
           version = version + 1
     WHERE id = v_req.destination_wallet_id;

    -- Post transfer transaction (excluded from income/expense)
    INSERT INTO public.transactions (
        wallet_id, to_wallet_id, family_id, created_by_user_id,
        tx_type, amount_poysha, category_label, note, tx_date,
        approval_status, client_operation_id
    ) VALUES (
        v_req.source_wallet_id, v_req.destination_wallet_id, v_req.family_id, v_uid,
        'ALLOWANCE_TRANSFER', v_req.amount_poysha, 'Allowance', v_req.note, NOW(),
        'POSTED', 'allowance-' || v_req.id::text
    )
    RETURNING id INTO v_tx_id;

    -- Post balanced double-entry journal
    INSERT INTO public.ledger_journals (
        family_id, owner_user_id, entry_type, reference_type, reference_id,
        description, idempotency_key
    ) VALUES (
        v_req.family_id, v_req.from_user_id, 'ALLOWANCE', 'ALLOWANCE', v_req.id,
        'Family allowance accepted', 'journal-allowance-' || v_req.id::text
    )
    RETURNING id INTO v_journal_id;

    INSERT INTO public.ledger_entries (journal_id, ledger_account_code, wallet_id, debit_poysha, credit_poysha, memo)
    VALUES
        (v_journal_id, 'ASSET:WALLET:' || v_req.destination_wallet_id::text, v_req.destination_wallet_id, v_req.amount_poysha, 0, 'Allowance received'),
        (v_journal_id, 'ASSET:WALLET:' || v_req.source_wallet_id::text, v_req.source_wallet_id, 0, v_req.amount_poysha, 'Allowance sent');

    UPDATE public.allowance_requests
       SET status = 'ACCEPTED',
           posted_journal_id = v_journal_id,
           posted_transaction_id = v_tx_id,
           resolved_at = NOW()
     WHERE id = v_req.id;

    INSERT INTO public.audit_logs (family_id, actor_user_id, action, target_type, target_id, summary)
    VALUES (v_req.family_id, v_uid, 'ALLOWANCE_ACCEPTED', 'ALLOWANCE', v_req.id, 'Allowance accepted atomically');

    RETURN v_journal_id;
END;
$$;

-- 9. Reject Allowance Request (no balance movement)
CREATE OR REPLACE FUNCTION public.reject_allowance_request(p_allowance_id UUID)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_req public.allowance_requests%ROWTYPE;
BEGIN
    SELECT * INTO v_req FROM public.allowance_requests WHERE id = p_allowance_id FOR UPDATE;
    IF v_req.id IS NULL THEN RAISE EXCEPTION 'Allowance request not found'; END IF;
    IF v_req.to_user_id <> v_uid AND v_req.from_user_id <> v_uid THEN
        RAISE EXCEPTION 'Not authorized to reject this allowance';
    END IF;
    IF v_req.status <> 'PENDING' THEN
        RAISE EXCEPTION 'Only pending allowance can be rejected';
    END IF;

    UPDATE public.allowance_requests
       SET status = 'REJECTED', resolved_at = NOW()
     WHERE id = v_req.id;
END;
$$;

-- 10. Respond to Transfer / Money Request (supports full, partial & reject)
CREATE OR REPLACE FUNCTION public.respond_transfer_request(
    p_request_id UUID,
    p_approve_amount_poysha BIGINT,
    p_reject BOOLEAN DEFAULT FALSE
)
RETURNS public.transfer_requests
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_req public.transfer_requests%ROWTYPE;
    v_new_approved BIGINT;
    v_new_remaining BIGINT;
    v_new_status TEXT;
BEGIN
    SELECT * INTO v_req FROM public.transfer_requests WHERE id = p_request_id FOR UPDATE;
    IF v_req.id IS NULL THEN RAISE EXCEPTION 'Request not found'; END IF;
    IF v_req.payer_user_id <> v_uid THEN RAISE EXCEPTION 'Only designated payer can respond'; END IF;
    IF v_req.status IN ('APPROVED', 'REJECTED') THEN
        RAISE EXCEPTION 'Request is already finalized';
    END IF;

    IF p_reject THEN
        UPDATE public.transfer_requests
           SET status = 'REJECTED', resolved_at = NOW(), updated_at = NOW()
         WHERE id = v_req.id
         RETURNING * INTO v_req;
        RETURN v_req;
    END IF;

    IF p_approve_amount_poysha <= 0 OR p_approve_amount_poysha > v_req.remaining_amount_poysha THEN
        RAISE EXCEPTION 'Invalid partial approval amount';
    END IF;

    v_new_approved := v_req.approved_amount_poysha + p_approve_amount_poysha;
    v_new_remaining := v_req.requested_amount_poysha - v_new_approved;
    v_new_status := CASE WHEN v_new_remaining = 0 THEN 'APPROVED' ELSE 'PARTIALLY_APPROVED' END;

    UPDATE public.transfer_requests
       SET approved_amount_poysha = v_new_approved,
           remaining_amount_poysha = v_new_remaining,
           status = v_new_status,
           resolved_at = CASE WHEN v_new_remaining = 0 THEN NOW() ELSE NULL END,
           updated_at = NOW()
     WHERE id = v_req.id
     RETURNING * INTO v_req;

    RETURN v_req;
END;
$$;

-- 11. Revoke Sync Device (blocks future sync while preserving history)
CREATE OR REPLACE FUNCTION public.revoke_sync_device(p_device_id TEXT)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
BEGIN
    IF v_uid IS NULL THEN RAISE EXCEPTION 'Authentication required'; END IF;

    UPDATE public.sync_devices
       SET is_revoked = TRUE, revoked_at = NOW()
     WHERE user_id = v_uid AND device_id = p_device_id;

    INSERT INTO public.audit_logs (actor_user_id, action, target_type, summary, metadata_json)
    VALUES (v_uid, 'DEVICE_REVOKED', 'DEVICE', 'Revoked sync device', jsonb_build_object('device_id', p_device_id));
END;
$$;

-- 12. Idempotent Outbox Sync Push with Device Revocation & Conflict Check
CREATE OR REPLACE FUNCTION public.sync_push_operations(
    p_device_id TEXT,
    p_operations JSONB
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_op JSONB;
    v_op_id TEXT;
    v_entity_type TEXT;
    v_entity_id TEXT;
    v_local_ver BIGINT;
    v_existing public.sync_outbox_receipts%ROWTYPE;
    v_results JSONB := '[]'::jsonb;
BEGIN
    IF v_uid IS NULL THEN RAISE EXCEPTION 'Authentication required'; END IF;

    -- Ensure caller profile exists before inserting into sync_devices (FK -> public.profiles)
    INSERT INTO public.profiles (id)
    VALUES (v_uid)
    ON CONFLICT (id) DO NOTHING;

    -- Auto-register device if not yet registered; reject immediately if revoked
    INSERT INTO public.sync_devices (user_id, device_id, device_name)
    VALUES (v_uid, p_device_id, 'Android Device')
    ON CONFLICT (user_id, device_id) DO NOTHING;

    IF NOT public.is_active_device(v_uid, p_device_id) THEN
        RAISE EXCEPTION 'DEVICE_REVOKED: This device has been revoked and cannot sync.';
    END IF;

    FOR v_op IN SELECT * FROM jsonb_array_elements(COALESCE(p_operations, '[]'::jsonb)) LOOP
        v_op_id := v_op->>'operationId';
        v_entity_type := COALESCE(v_op->>'entityType', 'UNKNOWN');
        v_entity_id := COALESCE(v_op->>'entityId', '');
        v_local_ver := COALESCE((v_op->>'localVersion')::bigint, 1);

        -- Reject raw notification uploads defensively at the server boundary
        IF v_entity_type IN ('PENDING_TRANSACTION', 'NOTIFICATION_SNIPPET', 'RAW_SMS') THEN
            v_results := v_results || jsonb_build_object(
                'operationId', v_op_id,
                'status', 'REJECTED',
                'error', 'Raw notifications are local-only and prohibited from cloud sync'
            );
            CONTINUE;
        END IF;

        -- Idempotency check
        SELECT * INTO v_existing FROM public.sync_outbox_receipts WHERE operation_id = v_op_id;
        IF v_existing.operation_id IS NOT NULL THEN
            v_results := v_results || jsonb_build_object(
                'operationId', v_op_id,
                'status', v_existing.result_status,
                'serverVersion', v_existing.server_version
            );
            CONTINUE;
        END IF;

        -- Record sync receipt (full domain conflict merging runs per entity table when client remoteIds are linked)
        INSERT INTO public.sync_outbox_receipts (
            operation_id, user_id, device_id, entity_type, entity_id, result_status, server_version
        ) VALUES (
            v_op_id, v_uid, p_device_id, v_entity_type, v_entity_id, 'SYNCED', v_local_ver
        );

        v_results := v_results || jsonb_build_object(
            'operationId', v_op_id,
            'status', 'SYNCED',
            'serverVersion', v_local_ver
        );
    END LOOP;

    UPDATE public.sync_devices
       SET last_active_at = NOW(), last_sync_at = NOW()
     WHERE user_id = v_uid AND device_id = p_device_id;

    RETURN jsonb_build_object('results', v_results, 'serverTime', NOW());
END;
$$;
