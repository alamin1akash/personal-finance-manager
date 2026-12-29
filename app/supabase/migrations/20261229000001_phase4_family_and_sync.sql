-- =============================================================================
-- Finance Manager — Phase 4: Family & Cloud Sync
-- Migration 001: Core PostgreSQL Schema
--
-- Design Principles:
--   - Integer minor units (BIGINT poysha) for ALL monetary amounts. Never float.
--   - Double-entry ledger balance invariant enforced by constraint trigger.
--   - Zero-trust ownership & explicit wallet visibility (PRIVATE / SHARED / FAMILY).
--   - Idempotent client sync receipts & monotonic versions for conflict detection.
--   - Soft archival on financial records; never cascade-delete audit/ledger history.
--   - Raw notification/SMS snippets are NEVER stored in the cloud schema.
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- -----------------------------------------------------------------------------
-- Helper: updated_at trigger
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.touch_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at := NOW();
    RETURN NEW;
END;
$$;

-- -----------------------------------------------------------------------------
-- 1. User Profiles (linked to auth.users)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.profiles (
    id              UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    display_name    TEXT NOT NULL DEFAULT 'Finance Manager User',
    phone_masked    TEXT NOT NULL DEFAULT '',
    preferred_lang  TEXT NOT NULL DEFAULT 'en' CHECK (preferred_lang IN ('en', 'bn')),
    currency        TEXT NOT NULL DEFAULT 'BDT' CHECK (char_length(currency) = 3),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TRIGGER trg_profiles_updated_at
    BEFORE UPDATE ON public.profiles
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();

-- -----------------------------------------------------------------------------
-- 2. Families
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.families (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name            TEXT NOT NULL CHECK (char_length(btrim(name)) BETWEEN 1 AND 80),
    currency        TEXT NOT NULL DEFAULT 'BDT' CHECK (char_length(currency) = 3),
    created_by      UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    is_archived     BOOLEAN NOT NULL DEFAULT FALSE,
    version         BIGINT NOT NULL DEFAULT 1,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TRIGGER trg_families_updated_at
    BEFORE UPDATE ON public.families
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();

-- -----------------------------------------------------------------------------
-- 3. Family Members (explicit roles; Owner/Admin do NOT bypass private wallets)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.family_members (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    family_id       UUID NOT NULL REFERENCES public.families(id) ON DELETE RESTRICT,
    user_id         UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    display_name    TEXT NOT NULL CHECK (char_length(btrim(display_name)) BETWEEN 1 AND 80),
    phone_masked    TEXT NOT NULL DEFAULT '',
    role            TEXT NOT NULL CHECK (role IN ('OWNER', 'ADMIN', 'MEMBER')),
    status          TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'LEFT', 'REMOVED')),
    joined_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    removed_at      TIMESTAMPTZ,
    removed_by      UUID REFERENCES public.profiles(id) ON DELETE RESTRICT,
    version         BIGINT NOT NULL DEFAULT 1,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (family_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_family_members_user ON public.family_members(user_id, status);
CREATE INDEX IF NOT EXISTS idx_family_members_family ON public.family_members(family_id, status);

CREATE TRIGGER trg_family_members_updated_at
    BEFORE UPDATE ON public.family_members
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();

-- -----------------------------------------------------------------------------
-- 4. Invitations (unique code, single-use, expiring, revocable)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.invitations (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    family_id       UUID NOT NULL REFERENCES public.families(id) ON DELETE RESTRICT,
    code            TEXT NOT NULL UNIQUE CHECK (char_length(code) BETWEEN 8 AND 24),
    role            TEXT NOT NULL DEFAULT 'MEMBER' CHECK (role IN ('ADMIN', 'MEMBER')),
    created_by      UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    single_use      BOOLEAN NOT NULL DEFAULT TRUE,
    expires_at      TIMESTAMPTZ NOT NULL,
    status          TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'REVOKED', 'EXPIRED')),
    accepted_by     UUID REFERENCES public.profiles(id) ON DELETE RESTRICT,
    resolved_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_invitations_family ON public.invitations(family_id, status);
CREATE INDEX IF NOT EXISTS idx_invitations_code ON public.invitations(code);

-- -----------------------------------------------------------------------------
-- 5. Sync Devices (revocation blocks future sync without deleting history)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.sync_devices (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    device_id       TEXT NOT NULL CHECK (char_length(device_id) BETWEEN 8 AND 128),
    device_name     TEXT NOT NULL CHECK (char_length(btrim(device_name)) BETWEEN 1 AND 80),
    platform        TEXT NOT NULL DEFAULT 'ANDROID',
    is_revoked      BOOLEAN NOT NULL DEFAULT FALSE,
    revoked_at      TIMESTAMPTZ,
    last_active_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_sync_at    TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, device_id)
);

CREATE INDEX IF NOT EXISTS idx_sync_devices_user ON public.sync_devices(user_id, is_revoked);

-- -----------------------------------------------------------------------------
-- 6. Wallets / Accounts (Cash, Bank, MFS, Crypto + PRIVATE/SHARED/FAMILY)
--    NOTE: Only masked last4 digits are allowed. Full account numbers are NOT stored.
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.accounts (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_user_id           UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    family_id               UUID REFERENCES public.families(id) ON DELETE RESTRICT,
    ownership_mode          TEXT NOT NULL DEFAULT 'PRIVATE' CHECK (ownership_mode IN ('PRIVATE', 'SHARED', 'FAMILY')),
    name                    TEXT NOT NULL CHECK (char_length(btrim(name)) BETWEEN 1 AND 80),
    name_bn                 TEXT NOT NULL DEFAULT '',
    account_type            TEXT NOT NULL CHECK (account_type IN ('CASH', 'BANK', 'BKASH', 'NAGAD', 'OTHER')),
    provider_name           TEXT NOT NULL DEFAULT '',
    last4_digits            TEXT NOT NULL DEFAULT '' CHECK (char_length(last4_digits) <= 4),
    initial_balance_poysha  BIGINT NOT NULL DEFAULT 0,
    cached_balance_poysha   BIGINT NOT NULL DEFAULT 0,
    currency                TEXT NOT NULL DEFAULT 'BDT' CHECK (char_length(currency) = 3),
    is_archived             BOOLEAN NOT NULL DEFAULT FALSE,
    version                 BIGINT NOT NULL DEFAULT 1,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (
        (ownership_mode = 'PRIVATE') OR (family_id IS NOT NULL)
    )
);

CREATE INDEX IF NOT EXISTS idx_accounts_owner ON public.accounts(owner_user_id, is_archived);
CREATE INDEX IF NOT EXISTS idx_accounts_family ON public.accounts(family_id, ownership_mode) WHERE family_id IS NOT NULL;

CREATE TRIGGER trg_accounts_updated_at
    BEFORE UPDATE ON public.accounts
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();

-- -----------------------------------------------------------------------------
-- 7. Granular 8-Flag Wallet Permissions (all flags independent)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.wallet_permissions (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    wallet_id               UUID NOT NULL REFERENCES public.accounts(id) ON DELETE RESTRICT,
    member_user_id          UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    view_balance            BOOLEAN NOT NULL DEFAULT FALSE,
    view_transactions       BOOLEAN NOT NULL DEFAULT FALSE,
    add_transactions        BOOLEAN NOT NULL DEFAULT FALSE,
    edit_transactions       BOOLEAN NOT NULL DEFAULT FALSE,
    approve_transactions    BOOLEAN NOT NULL DEFAULT FALSE,
    spend                   BOOLEAN NOT NULL DEFAULT FALSE,
    transfer                BOOLEAN NOT NULL DEFAULT FALSE,
    manage_sharing          BOOLEAN NOT NULL DEFAULT FALSE,
    monthly_limit_poysha    BIGINT NOT NULL DEFAULT 0 CHECK (monthly_limit_poysha >= 0),
    granted_by              UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    is_active               BOOLEAN NOT NULL DEFAULT TRUE,
    version                 BIGINT NOT NULL DEFAULT 1,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (wallet_id, member_user_id)
);

CREATE INDEX IF NOT EXISTS idx_wallet_perms_member ON public.wallet_permissions(member_user_id, is_active);
CREATE INDEX IF NOT EXISTS idx_wallet_perms_wallet ON public.wallet_permissions(wallet_id, is_active);

CREATE TRIGGER trg_wallet_permissions_updated_at
    BEFORE UPDATE ON public.wallet_permissions
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();

-- -----------------------------------------------------------------------------
-- 8. Transactions (integer poysha; excludes raw notification/SMS content)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.transactions (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    wallet_id               UUID NOT NULL REFERENCES public.accounts(id) ON DELETE RESTRICT,
    to_wallet_id            UUID REFERENCES public.accounts(id) ON DELETE RESTRICT,
    family_id               UUID REFERENCES public.families(id) ON DELETE RESTRICT,
    created_by_user_id      UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    tx_type                 TEXT NOT NULL CHECK (tx_type IN ('INCOME', 'EXPENSE', 'TRANSFER', 'ALLOWANCE_TRANSFER')),
    amount_poysha           BIGINT NOT NULL CHECK (amount_poysha > 0),
    category_label          TEXT NOT NULL DEFAULT '',
    note                    TEXT NOT NULL DEFAULT '',
    tx_date                 TIMESTAMPTZ NOT NULL,
    approval_status         TEXT NOT NULL DEFAULT 'POSTED' CHECK (approval_status IN ('PENDING_APPROVAL', 'POSTED', 'REJECTED', 'REVERSED')),
    is_archived             BOOLEAN NOT NULL DEFAULT FALSE,
    client_operation_id     TEXT UNIQUE,
    version                 BIGINT NOT NULL DEFAULT 1,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (
        (tx_type IN ('TRANSFER', 'ALLOWANCE_TRANSFER') AND to_wallet_id IS NOT NULL AND to_wallet_id <> wallet_id)
        OR (tx_type IN ('INCOME', 'EXPENSE'))
    )
);

CREATE INDEX IF NOT EXISTS idx_transactions_wallet ON public.transactions(wallet_id, tx_date DESC);
CREATE INDEX IF NOT EXISTS idx_transactions_family ON public.transactions(family_id, tx_date DESC) WHERE family_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_transactions_updated ON public.transactions(updated_at ASC);

CREATE TRIGGER trg_transactions_updated_at
    BEFORE UPDATE ON public.transactions
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();

-- -----------------------------------------------------------------------------
-- 9. Double-Entry Ledger Journals & Lines
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.ledger_journals (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    family_id           UUID REFERENCES public.families(id) ON DELETE RESTRICT,
    owner_user_id       UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    entry_type          TEXT NOT NULL CHECK (entry_type IN ('INCOME', 'EXPENSE', 'TRANSFER', 'ALLOWANCE', 'LOAN', 'REVERSAL')),
    reference_type      TEXT NOT NULL,
    reference_id        UUID NOT NULL,
    description         TEXT NOT NULL DEFAULT '',
    reversal_of_id      UUID REFERENCES public.ledger_journals(id) ON DELETE RESTRICT,
    idempotency_key     TEXT UNIQUE,
    posted_at           TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS public.ledger_entries (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    journal_id          UUID NOT NULL REFERENCES public.ledger_journals(id) ON DELETE RESTRICT,
    ledger_account_code TEXT NOT NULL,
    wallet_id           UUID REFERENCES public.accounts(id) ON DELETE RESTRICT,
    debit_poysha        BIGINT NOT NULL DEFAULT 0 CHECK (debit_poysha >= 0),
    credit_poysha       BIGINT NOT NULL DEFAULT 0 CHECK (credit_poysha >= 0),
    memo                TEXT NOT NULL DEFAULT '',
    CHECK ((debit_poysha > 0 AND credit_poysha = 0) OR (credit_poysha > 0 AND debit_poysha = 0))
);

CREATE INDEX IF NOT EXISTS idx_ledger_entries_journal ON public.ledger_entries(journal_id);
CREATE INDEX IF NOT EXISTS idx_ledger_entries_wallet ON public.ledger_entries(wallet_id) WHERE wallet_id IS NOT NULL;

-- Constraint trigger: every committed journal MUST balance (SUM(debit) == SUM(credit))
CREATE OR REPLACE FUNCTION public.verify_journal_balance()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_journal_id UUID;
    v_debit      BIGINT;
    v_credit     BIGINT;
    v_count      INT;
BEGIN
    v_journal_id := COALESCE(NEW.journal_id, OLD.journal_id);
    SELECT COALESCE(SUM(debit_poysha), 0), COALESCE(SUM(credit_poysha), 0), COUNT(*)
      INTO v_debit, v_credit, v_count
      FROM public.ledger_entries
     WHERE journal_id = v_journal_id;

    IF v_count < 2 THEN
        RAISE EXCEPTION 'Ledger journal % must contain at least 2 entries (found %)', v_journal_id, v_count;
    END IF;
    IF v_debit <> v_credit THEN
        RAISE EXCEPTION 'Unbalanced ledger journal %: debit=% != credit=%', v_journal_id, v_debit, v_credit;
    END IF;
    RETURN NULL;
END;
$$;

DROP TRIGGER IF EXISTS trg_verify_journal_balance ON public.ledger_entries;
CREATE CONSTRAINT TRIGGER trg_verify_journal_balance
    AFTER INSERT OR UPDATE OR DELETE ON public.ledger_entries
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION public.verify_journal_balance();

-- -----------------------------------------------------------------------------
-- 10. Allowance Requests (Pending/Rejected never move money; Accepted posts once)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.allowance_requests (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    family_id               UUID NOT NULL REFERENCES public.families(id) ON DELETE RESTRICT,
    from_user_id            UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    to_user_id              UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    source_wallet_id        UUID NOT NULL REFERENCES public.accounts(id) ON DELETE RESTRICT,
    destination_wallet_id   UUID NOT NULL REFERENCES public.accounts(id) ON DELETE RESTRICT,
    amount_poysha           BIGINT NOT NULL CHECK (amount_poysha > 0),
    note                    TEXT NOT NULL DEFAULT '',
    status                  TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'CANCELLED')),
    posted_journal_id       UUID REFERENCES public.ledger_journals(id) ON DELETE RESTRICT,
    posted_transaction_id   UUID REFERENCES public.transactions(id) ON DELETE RESTRICT,
    idempotency_key         TEXT NOT NULL UNIQUE,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at             TIMESTAMPTZ,
    CHECK (source_wallet_id <> destination_wallet_id)
);

CREATE INDEX IF NOT EXISTS idx_allowance_family ON public.allowance_requests(family_id, status);

-- -----------------------------------------------------------------------------
-- 11. Transfer / Money Requests (supports full, partial approval & remaining)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.transfer_requests (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    family_id               UUID NOT NULL REFERENCES public.families(id) ON DELETE RESTRICT,
    requester_user_id       UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    payer_user_id           UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    target_wallet_id        UUID REFERENCES public.accounts(id) ON DELETE RESTRICT,
    requested_amount_poysha BIGINT NOT NULL CHECK (requested_amount_poysha > 0),
    approved_amount_poysha  BIGINT NOT NULL DEFAULT 0 CHECK (approved_amount_poysha >= 0),
    remaining_amount_poysha BIGINT NOT NULL CHECK (remaining_amount_poysha >= 0),
    note                    TEXT NOT NULL DEFAULT '',
    status                  TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'PARTIALLY_APPROVED', 'APPROVED', 'REJECTED')),
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at             TIMESTAMPTZ,
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (approved_amount_poysha + remaining_amount_poysha = requested_amount_poysha)
);

CREATE INDEX IF NOT EXISTS idx_transfer_requests_family ON public.transfer_requests(family_id, status);

-- -----------------------------------------------------------------------------
-- 12. Immutable Audit Logs (permission changes, membership, sync revocations)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.audit_logs (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    family_id       UUID REFERENCES public.families(id) ON DELETE RESTRICT,
    actor_user_id   UUID NOT NULL REFERENCES public.profiles(id) ON DELETE RESTRICT,
    action          TEXT NOT NULL,
    target_type     TEXT NOT NULL,
    target_id       UUID,
    summary         TEXT NOT NULL DEFAULT '',
    metadata_json   JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_audit_logs_family ON public.audit_logs(family_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_audit_logs_actor ON public.audit_logs(actor_user_id, created_at DESC);

-- Prevent modification/deletion of audit logs (immutable append-only)
CREATE OR REPLACE FUNCTION public.prevent_audit_mutation()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'audit_logs is append-only and cannot be modified or deleted';
END;
$$;

DROP TRIGGER IF EXISTS trg_audit_logs_immutable ON public.audit_logs;
CREATE TRIGGER trg_audit_logs_immutable
    BEFORE UPDATE OR DELETE ON public.audit_logs
    FOR EACH ROW EXECUTE FUNCTION public.prevent_audit_mutation();

-- -----------------------------------------------------------------------------
-- 13. Sync Outbox Idempotency Receipts
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.sync_outbox_receipts (
    operation_id    TEXT PRIMARY KEY,
    user_id         UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    device_id       TEXT NOT NULL,
    entity_type     TEXT NOT NULL,
    entity_id       TEXT NOT NULL,
    result_status   TEXT NOT NULL CHECK (result_status IN ('SYNCED', 'CONFLICT', 'REJECTED')),
    server_version  BIGINT,
    processed_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- -----------------------------------------------------------------------------
-- 14. Per-User/Device Delta Sync Cursors
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.sync_cursors (
    user_id         UUID NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    device_id       TEXT NOT NULL,
    resource_name   TEXT NOT NULL,
    cursor_ts       TIMESTAMPTZ NOT NULL DEFAULT '1970-01-01T00:00:00Z',
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, device_id, resource_name)
);

-- -----------------------------------------------------------------------------
-- Realtime publications (used ONLY as lightweight invalidation hints;
-- Room remains the offline source of truth)
-- -----------------------------------------------------------------------------
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_publication WHERE pubname = 'supabase_realtime') THEN
        ALTER PUBLICATION supabase_realtime ADD TABLE public.family_members;
        ALTER PUBLICATION supabase_realtime ADD TABLE public.wallet_permissions;
        ALTER PUBLICATION supabase_realtime ADD TABLE public.allowance_requests;
        ALTER PUBLICATION supabase_realtime ADD TABLE public.transfer_requests;
        ALTER PUBLICATION supabase_realtime ADD TABLE public.transactions;
    END IF;
EXCEPTION
    WHEN duplicate_object THEN NULL;
END;
$$;
