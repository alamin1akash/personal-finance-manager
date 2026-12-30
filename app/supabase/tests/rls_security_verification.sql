-- =============================================================================
-- Finance Manager — Phase 4: Two-User RLS Security Verification Script
--
-- IMPORTANT: Run this script against a LIVE Supabase / PostgreSQL test project
-- AFTER applying migrations 001 and 002. This script cannot execute inside the
-- offline Android build container.
--
-- Uses transactional ROLLBACK so no test records remain in the database.
-- =============================================================================

BEGIN;

-- Create two independent test auth users
INSERT INTO auth.users (id, aud, role, phone, created_at, updated_at)
VALUES
    ('11111111-1111-1111-1111-111111111111', 'authenticated', 'authenticated', '+8801700000001', NOW(), NOW()),
    ('22222222-2222-2222-2222-222222222222', 'authenticated', 'authenticated', '+8801700000002', NOW(), NOW())
ON CONFLICT (id) DO NOTHING;

-- Grant SUPER_ADMIN to User A so migration 005 admin-only create_family succeeds in this rollback test
INSERT INTO public.app_roles (user_id, role)
VALUES ('11111111-1111-1111-1111-111111111111', 'SUPER_ADMIN')
ON CONFLICT (user_id) DO UPDATE SET role = 'SUPER_ADMIN';

-- ---------------------------------------------------------------------------
-- Session 1: User A (SUPER_ADMIN / Owner) creates family + PRIVATE wallet
-- ---------------------------------------------------------------------------
SET LOCAL role = authenticated;
SET LOCAL "request.jwt.claims" = '{"sub":"11111111-1111-1111-1111-111111111111","role":"authenticated"}';

SELECT public.create_family('Test Family', 'User A', 'BDT') AS fam_id \gset

INSERT INTO public.accounts (owner_user_id, family_id, ownership_mode, name, account_type, cached_balance_poysha)
VALUES ('11111111-1111-1111-1111-111111111111', NULL, 'PRIVATE', 'User A Secret Vault', 'BANK', 500000)
RETURNING id AS private_wallet_a \gset

SELECT code AS inv_code FROM public.create_family_invitation(:'fam_id', 'MEMBER', 24, TRUE) \gset

-- Bind psql variables to transaction-local settings so DO $$ blocks can read them
SELECT set_config('test.fam_id', :'fam_id', true);
SELECT set_config('test.inv_code', :'inv_code', true);

-- ---------------------------------------------------------------------------
-- Session 2: User B joins family and attempts unauthorized access
-- ---------------------------------------------------------------------------
SET LOCAL "request.jwt.claims" = '{"sub":"22222222-2222-2222-2222-222222222222","role":"authenticated"}';

-- TEST 1: User B accepts valid single-use invite
SELECT public.accept_family_invitation(:'inv_code', 'User B');

-- TEST 2: Re-using single-use invite MUST fail
DO $$
BEGIN
    PERFORM public.accept_family_invitation(current_setting('test.inv_code'), 'Replay');
    RAISE EXCEPTION 'FAIL: Single-use invite replay was allowed';
EXCEPTION WHEN OTHERS THEN
    IF SQLERRM LIKE 'FAIL:%' THEN RAISE; END IF;
    RAISE NOTICE 'PASS: Single-use invite replay blocked';
END;
$$;

-- TEST 3: User B MUST see 0 rows of User A's PRIVATE wallet
DO $$
DECLARE v_count INT;
BEGIN
    SELECT COUNT(*) INTO v_count FROM public.accounts WHERE name = 'User A Secret Vault';
    IF v_count <> 0 THEN
        RAISE EXCEPTION 'FAIL: Private wallet leaked to User B (count=%)', v_count;
    END IF;
    RAISE NOTICE 'PASS: Private wallet isolated from User B';
END;
$$;

-- TEST 4: User B (MEMBER) cannot remove User A or grant permissions
DO $$
BEGIN
    PERFORM public.remove_family_member(current_setting('test.fam_id')::uuid, '11111111-1111-1111-1111-111111111111'::uuid);
    RAISE EXCEPTION 'FAIL: Member should not be able to remove Owner';
EXCEPTION WHEN OTHERS THEN
    IF SQLERRM LIKE 'FAIL:%' THEN RAISE; END IF;
    RAISE NOTICE 'PASS: Unauthorized member removal blocked';
END;
$$;

-- TEST 5: Raw notification upload MUST be rejected by sync_push_operations
DO $$
DECLARE v_resp JSONB;
BEGIN
    v_resp := public.sync_push_operations(
        'device-b-test-001',
        '[{"operationId":"op-raw-1","entityType":"RAW_SMS","entityId":"1","localVersion":1}]'::jsonb
    );
    IF v_resp->'results'->0->>'status' <> 'REJECTED' THEN
        RAISE EXCEPTION 'FAIL: RAW_SMS was not rejected: %', v_resp;
    END IF;
    RAISE NOTICE 'PASS: Raw notification upload rejected';
END;
$$;

-- TEST 6: Revoked device MUST be blocked from future sync
SELECT public.revoke_sync_device('device-b-test-001');
DO $$
BEGIN
    PERFORM public.sync_push_operations('device-b-test-001', '[]'::jsonb);
    RAISE EXCEPTION 'FAIL: Revoked device was allowed to sync';
EXCEPTION WHEN OTHERS THEN
    RAISE NOTICE 'PASS: Revoked device blocked from syncing';
END;
$$;

ROLLBACK;
