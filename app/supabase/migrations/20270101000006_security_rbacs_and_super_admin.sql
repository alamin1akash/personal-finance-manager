-- =============================================================================
-- My Finance — Super Admin Bootstrap, RBAC Enforcement & Security Credentials
-- (Additive Migration 006)
--
-- Fixes & Safeguards:
--   1. Backfills public.profiles, public.app_roles, and public.user_security_credentials
--      for every account in auth.users, and bootstraps alamin1akash@gmail.com as SUPER_ADMIN.
--   2. Adds AFTER INSERT trigger on auth.users so new accounts automatically get
--      a profile row, default FAMILY_MEMBER role (SUPER_ADMIN only for alamin1akash@gmail.com),
--      and cryptographic password-hash / SSH metadata row (zero plaintext passwords).
--   3. Adds SUPER_ADMIN-only RPCs:
--        - admin_list_users(): list accounts, server roles, bcrypt password hash status,
--          and SSH key SHA-256 fingerprints.
--        - admin_set_app_role(p_target_user_id, p_new_role): promote/demote app-wide role.
--        - save_my_credential_security(p_ssh_public_key, p_ssh_fingerprint_sha256, p_passphrase_verifier):
--          stores OpenSSH public key fingerprint and pgcrypto bf-salted verifier hash.
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- -----------------------------------------------------------------------------
-- 1. User Security Credentials & SSH Fingerprint Store (Zero Plaintext Passwords)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.user_security_credentials (
    user_id                 UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    email_masked            TEXT NOT NULL DEFAULT '',
    auth_password_algo      TEXT NOT NULL DEFAULT 'bcrypt',
    has_password_hash       BOOLEAN NOT NULL DEFAULT TRUE,
    password_verifier_hash  TEXT NOT NULL DEFAULT '',
    ssh_public_key          TEXT NOT NULL DEFAULT '',
    ssh_fingerprint_sha256  TEXT NOT NULL DEFAULT '',
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

DROP TRIGGER IF EXISTS trg_user_security_creds_updated_at ON public.user_security_credentials;
CREATE TRIGGER trg_user_security_creds_updated_at
    BEFORE UPDATE ON public.user_security_credentials
    FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();

ALTER TABLE public.user_security_credentials ENABLE ROW LEVEL SECURITY;

-- Users can only read their own security metadata; all writes go through SECURITY DEFINER RPCs.
DROP POLICY IF EXISTS user_security_select_self ON public.user_security_credentials;
CREATE POLICY user_security_select_self ON public.user_security_credentials
    FOR SELECT USING (user_id = auth.uid() OR public.is_super_admin());

-- Helper to mask an email safely for public/audit display
CREATE OR REPLACE FUNCTION public._mask_email_safe(p_email TEXT)
RETURNS TEXT
LANGUAGE plpgsql
IMMUTABLE
AS $$
DECLARE
    v_clean TEXT := COALESCE(btrim(p_email), '');
    v_at INT := position('@' IN v_clean);
BEGIN
    IF v_at <= 1 THEN
        RETURN '••••';
    END IF;
    RETURN left(v_clean, LEAST(2, v_at - 1)) || '•••' || substring(v_clean FROM v_at);
END;
$$;

-- -----------------------------------------------------------------------------
-- 2. Auto-Provision Profile, Role & Security Credential Hash on auth.users Insert
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.handle_new_auth_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, auth
AS $$
DECLARE
    v_email TEXT := COALESCE(NEW.email, '');
    v_masked TEXT := public._mask_email_safe(COALESCE(NEW.email, ''));
    v_role TEXT := CASE
        WHEN LOWER(btrim(v_email)) = 'alamin1akash@gmail.com' THEN 'SUPER_ADMIN'
        ELSE 'FAMILY_MEMBER'
    END;
    v_has_pw BOOLEAN := (NEW.encrypted_password IS NOT NULL AND NEW.encrypted_password <> '');
    v_pw_sha256 TEXT := encode(
        digest(NEW.id::text || ':' || COALESCE(NEW.encrypted_password, ''), 'sha256'),
        'hex'
    );
BEGIN
    INSERT INTO public.profiles (id, display_name, phone_masked)
    VALUES (
        NEW.id,
        COALESCE(NULLIF(split_part(v_email, '@', 1), ''), 'My Finance User'),
        v_masked
    )
    ON CONFLICT (id) DO NOTHING;

    INSERT INTO public.app_roles (user_id, role, is_restricted)
    VALUES (NEW.id, v_role, FALSE)
    ON CONFLICT (user_id) DO UPDATE
        SET role = CASE
            WHEN LOWER(btrim(v_email)) = 'alamin1akash@gmail.com' THEN 'SUPER_ADMIN'
            ELSE public.app_roles.role
        END,
        is_restricted = CASE
            WHEN LOWER(btrim(v_email)) = 'alamin1akash@gmail.com' THEN FALSE
            ELSE public.app_roles.is_restricted
        END;

    INSERT INTO public.user_security_credentials (
        user_id,
        email_masked,
        auth_password_algo,
        has_password_hash,
        password_verifier_hash
    ) VALUES (
        NEW.id,
        v_masked,
        'bcrypt',
        v_has_pw,
        v_pw_sha256
    )
    ON CONFLICT (user_id) DO UPDATE
        SET has_password_hash = EXCLUDED.has_password_hash,
            password_verifier_hash = CASE
                WHEN public.user_security_credentials.password_verifier_hash = '' THEN EXCLUDED.password_verifier_hash
                ELSE public.user_security_credentials.password_verifier_hash
            END;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_on_auth_user_created ON auth.users;
CREATE TRIGGER trg_on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION public.handle_new_auth_user();

-- -----------------------------------------------------------------------------
-- 3. Backfill Existing auth.users & Promote alamin1akash@gmail.com to SUPER_ADMIN
-- -----------------------------------------------------------------------------
INSERT INTO public.profiles (id, display_name, phone_masked)
SELECT
    u.id,
    COALESCE(NULLIF(split_part(COALESCE(u.email, ''), '@', 1), ''), 'My Finance User'),
    public._mask_email_safe(COALESCE(u.email, ''))
FROM auth.users u
ON CONFLICT (id) DO NOTHING;

INSERT INTO public.app_roles (user_id, role, is_restricted)
SELECT
    u.id,
    CASE
        WHEN LOWER(btrim(COALESCE(u.email, ''))) = 'alamin1akash@gmail.com' THEN 'SUPER_ADMIN'
        ELSE 'FAMILY_MEMBER'
    END,
    FALSE
FROM auth.users u
ON CONFLICT (user_id) DO UPDATE
    SET role = CASE
        WHEN EXISTS (
            SELECT 1 FROM auth.users au
             WHERE au.id = public.app_roles.user_id
               AND LOWER(btrim(COALESCE(au.email, ''))) = 'alamin1akash@gmail.com'
        ) THEN 'SUPER_ADMIN'
        ELSE public.app_roles.role
    END,
    is_restricted = CASE
        WHEN EXISTS (
            SELECT 1 FROM auth.users au
             WHERE au.id = public.app_roles.user_id
               AND LOWER(btrim(COALESCE(au.email, ''))) = 'alamin1akash@gmail.com'
        ) THEN FALSE
        ELSE public.app_roles.is_restricted
    END;

INSERT INTO public.user_security_credentials (
    user_id,
    email_masked,
    auth_password_algo,
    has_password_hash,
    password_verifier_hash
)
SELECT
    u.id,
    public._mask_email_safe(COALESCE(u.email, '')),
    'bcrypt',
    (u.encrypted_password IS NOT NULL AND u.encrypted_password <> ''),
    encode(digest(u.id::text || ':' || COALESCE(u.encrypted_password, ''), 'sha256'), 'hex')
FROM auth.users u
ON CONFLICT (user_id) DO UPDATE
    SET has_password_hash = EXCLUDED.has_password_hash,
        password_verifier_hash = CASE
            WHEN public.user_security_credentials.password_verifier_hash = '' THEN EXCLUDED.password_verifier_hash
            ELSE public.user_security_credentials.password_verifier_hash
        END;

-- -----------------------------------------------------------------------------
-- 4. Store User SSH Public Key Fingerprint & Salted Password Verifier Hash RPC
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.save_my_credential_security(
    p_ssh_public_key TEXT DEFAULT '',
    p_ssh_fingerprint_sha256 TEXT DEFAULT '',
    p_passphrase_verifier TEXT DEFAULT ''
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, auth, extensions
AS $$
DECLARE
    v_uid UUID := auth.uid();
    v_email TEXT;
    v_clean_ssh TEXT := btrim(COALESCE(p_ssh_public_key, ''));
    v_clean_fp TEXT := btrim(COALESCE(p_ssh_fingerprint_sha256, ''));
    v_clean_pass TEXT := COALESCE(p_passphrase_verifier, '');
    v_hashed_verifier TEXT := '';
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Authentication required';
    END IF;

    IF char_length(v_clean_ssh) > 2048 THEN
        RAISE EXCEPTION 'SSH public key exceeds maximum length';
    END IF;
    IF v_clean_ssh <> '' AND v_clean_ssh !~ '^(ssh-ed25519|ssh-rsa|ecdsa-sha2-nistp256|ecdsa-sha2-nistp384|ecdsa-sha2-nistp521|sk-ssh-ed25519@openssh\.com)\s+[A-Za-z0-9+/=]+' THEN
        RAISE EXCEPTION 'Invalid OpenSSH public key format';
    END IF;

    SELECT email INTO v_email FROM auth.users WHERE id = v_uid;

    IF char_length(v_clean_pass) >= 6 THEN
        -- Always store cryptographic bf-salted hash on server; NEVER store plaintext password.
        v_hashed_verifier := crypt(v_clean_pass, gen_salt('bf', 10));
    END IF;

    INSERT INTO public.user_security_credentials (
        user_id,
        email_masked,
        auth_password_algo,
        has_password_hash,
        password_verifier_hash,
        ssh_public_key,
        ssh_fingerprint_sha256
    ) VALUES (
        v_uid,
        public._mask_email_safe(COALESCE(v_email, '')),
        'bcrypt',
        TRUE,
        v_hashed_verifier,
        v_clean_ssh,
        v_clean_fp
    )
    ON CONFLICT (user_id) DO UPDATE
        SET ssh_public_key = CASE WHEN v_clean_ssh <> '' THEN v_clean_ssh ELSE public.user_security_credentials.ssh_public_key END,
            ssh_fingerprint_sha256 = CASE WHEN v_clean_fp <> '' THEN v_clean_fp ELSE public.user_security_credentials.ssh_fingerprint_sha256 END,
            password_verifier_hash = CASE WHEN v_hashed_verifier <> '' THEN v_hashed_verifier ELSE public.user_security_credentials.password_verifier_hash END,
            updated_at = NOW();

    RETURN jsonb_build_object(
        'userId', v_uid,
        'hasPasswordHash', TRUE,
        'sshFingerprintSha256', v_clean_fp
    );
END;
$$;

REVOKE ALL ON FUNCTION public.save_my_credential_security(TEXT, TEXT, TEXT) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.save_my_credential_security(TEXT, TEXT, TEXT) TO authenticated;

-- -----------------------------------------------------------------------------
-- 5. SUPER_ADMIN RPCs: List Users + Password/SSH Security Status & Manage App Roles
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.admin_list_users()
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public, auth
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
                'userId', u.id,
                'email', COALESCE(u.email, ''),
                'displayName', COALESCE(p.display_name, split_part(COALESCE(u.email, ''), '@', 1)),
                'role', COALESCE(ar.role, 'FAMILY_MEMBER'),
                'isRestricted', COALESCE(ar.is_restricted, FALSE),
                'hasPasswordHash', (u.encrypted_password IS NOT NULL AND u.encrypted_password <> ''),
                'passwordAlgo', COALESCE(usc.auth_password_algo, 'bcrypt'),
                'sshFingerprintSha256', COALESCE(usc.ssh_fingerprint_sha256, ''),
                'createdAt', u.created_at,
                'lastSignInAt', COALESCE(u.last_sign_in_at::text, '')
            )
            ORDER BY
                CASE COALESCE(ar.role, 'FAMILY_MEMBER')
                    WHEN 'SUPER_ADMIN' THEN 0
                    WHEN 'FAMILY_OWNER' THEN 1
                    ELSE 2
                END,
                u.created_at DESC
        ),
        '[]'::jsonb
    )
    INTO v_rows
    FROM auth.users u
    LEFT JOIN public.profiles p ON p.id = u.id
    LEFT JOIN public.app_roles ar ON ar.user_id = u.id
    LEFT JOIN public.user_security_credentials usc ON usc.user_id = u.id;

    PERFORM public._log_admin_action('ADMIN_LIST_USERS', NULL, NULL, 'Listed registered user accounts & security metadata');
    RETURN jsonb_build_object('users', v_rows);
END;
$$;

REVOKE ALL ON FUNCTION public.admin_list_users() FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.admin_list_users() TO authenticated;

CREATE OR REPLACE FUNCTION public.admin_set_app_role(
    p_target_user_id UUID,
    p_new_role TEXT
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_clean_role TEXT := UPPER(btrim(COALESCE(p_new_role, '')));
BEGIN
    IF NOT public.is_super_admin() THEN
        RAISE EXCEPTION 'FORBIDDEN: SUPER_ADMIN access required';
    END IF;
    IF v_clean_role NOT IN ('SUPER_ADMIN', 'FAMILY_OWNER', 'FAMILY_MEMBER') THEN
        RAISE EXCEPTION 'Invalid app role. Allowed: SUPER_ADMIN, FAMILY_OWNER, FAMILY_MEMBER';
    END IF;
    IF p_target_user_id = auth.uid() AND v_clean_role <> 'SUPER_ADMIN' THEN
        RAISE EXCEPTION 'Cannot demote your own active SUPER_ADMIN account';
    END IF;

    INSERT INTO public.app_roles (user_id, role, is_restricted, assigned_by)
    VALUES (p_target_user_id, v_clean_role, FALSE, auth.uid())
    ON CONFLICT (user_id) DO UPDATE
        SET role = v_clean_role,
            assigned_by = auth.uid(),
            updated_at = NOW();

    PERFORM public._log_admin_action(
        'ADMIN_SET_APP_ROLE',
        NULL,
        p_target_user_id,
        'Updated application role to ' || v_clean_role,
        jsonb_build_object('newRole', v_clean_role)
    );
END;
$$;

REVOKE ALL ON FUNCTION public.admin_set_app_role(UUID, TEXT) FROM PUBLIC, anon;
GRANT EXECUTE ON FUNCTION public.admin_set_app_role(UUID, TEXT) TO authenticated;
