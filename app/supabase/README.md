# Finance Manager — Supabase Backend Setup & Privacy Guide (Phase 4)

## 1. Architecture
```
Android App (Jetpack Compose)
   └── Room Local Database (`personal_finance_manager.db`, source of truth)
          └── Sync Outbox (idempotent `operationId`, conflict states)
                 └── WorkManager (network-aware, exponential backoff)
                        └── Supabase (Auth + PostgreSQL + RLS + RPC + Realtime)
```
Room remains the primary offline database. Supabase Realtime is used **only** as an invalidation hint to trigger a delta pull—never as the sole source of financial truth.

## 2. Create & Configure a Supabase Project
1. Create a new project in [Supabase](https://supabase.com/dashboard).
2. Run the version-controlled SQL migrations in order:
   - `supabase/migrations/20261229000001_phase4_family_and_sync.sql`
   - `supabase/migrations/20261229000002_phase4_rls_and_rpcs.sql`
3. Enable **Phone Auth** in **Authentication → Providers → Phone** and connect an SMS provider (e.g., Twilio, MessageBird, Vonage). Set default country code guidance to `+880`.
4. (Optional but recommended) Deploy the OTP rate-limit Edge Function:
   ```bash
   supabase functions deploy otp-rate-guard
   ```
5. Enable **Realtime** replication on `family_members`, `wallet_permissions`, `allowance_requests`, `transfer_requests`, and `transactions` (included at the bottom of migration 001).

## 3. Configure Android Credentials (AI Studio Secrets Panel)
Open the **Secrets panel in AI Studio** and add:
- `SUPABASE_URL` — e.g. `https://YOUR_PROJECT_REF.supabase.co`
- `SUPABASE_ANON_KEY` — the **public anon key** from Supabase Project Settings → API.

**SECURITY RULES:**
- **NEVER** put `service_role` key in the Android app, `.env`, or `.env.example`.
- **NEVER** commit real credentials to git or `local.properties`.
- Until valid `SUPABASE_URL` and `SUPABASE_ANON_KEY` are supplied, Finance Manager runs honestly in **Offline-Safe / Backend Not Configured** mode with zero fake logins or fake cloud syncs.

## 4. Local-Only vs Cloud-Synced Data Matrix

| Data | Storage | Uploaded to Cloud? |
|---|---|---|
| Raw bank/MFS notifications & SMS snippets (`pending_transactions`) | Device-only Room DB | **NEVER** (blocked on client AND server RPC) |
| App PIN hash, biometric config, keystore master key | Android Keystore / local prefs | **NEVER** |
| OTP codes | Never stored or logged | **NEVER** |
| Full bank/card account numbers | Not stored; masked last 4 digits only | **NEVER** |
| Encrypted local backup (`.fmbak`) | User-chosen local file | **NEVER** |
| Supabase Auth tokens (`access_token`, `refresh_token`) | Encrypted via Android Keystore AES-256-GCM | Auth endpoint only (HTTPS) |
| Family groups, members, invitations, permissions | Room + Supabase (RLS) | Only when user signs in & enables sync |
| Shared/Family wallets & posted ledger transactions | Room + Supabase (RLS) | Only per explicit wallet ownership & 8-flag perms |
| Private wallets | Room (owner-only if synced) | Isolated even from Family Owner/Admin |

## 5. Run Two-User RLS Verification
Run `supabase/tests/rls_security_verification.sql` in the Supabase SQL Editor or via `psql` against a **staging** project. It runs inside `BEGIN ... ROLLBACK` and verifies:
- Single-use invite acceptance & replay block
- Private wallet isolation across independent sessions
- Unauthorized member removal block
- Raw notification upload rejection
- Revoked device sync block

## 6. Known Limitations Before Production
- SMS OTP delivery requires a paid SMS provider configured in Supabase Auth.
- Full end-to-end encrypted (E2EE) payload blobs are **not** claimed in Phase 4; transport uses HTTPS/TLS and data access is enforced via PostgreSQL RLS + Android Keystore local token encryption.
- Full entity-level conflict auto-merge runs via explicit user review (`CONFLICT` status — never silent overwrite).
