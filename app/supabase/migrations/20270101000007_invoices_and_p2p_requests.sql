-- ==============================================================================
-- Migration 007: Persistent Invoices and P2P Payment Requests with Balance Verification
-- Guarantees that invoices, transaction vouchers, and UID/QR money requests are
-- persisted in Supabase PostgreSQL alongside on-device Room SQLite.
-- ==============================================================================

CREATE TABLE IF NOT EXISTS public.invoices (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    invoice_number TEXT NOT NULL UNIQUE,
    transaction_id BIGINT,
    user_id UUID REFERENCES auth.users(id) ON DELETE SET NULL,
    type TEXT NOT NULL, -- INCOME, EXPENSE, TRANSFER
    amount_poysha BIGINT NOT NULL,
    date BIGINT NOT NULL,
    category_name TEXT NOT NULL DEFAULT '',
    account_name TEXT NOT NULL DEFAULT '',
    to_account_name TEXT NOT NULL DEFAULT '',
    note TEXT NOT NULL DEFAULT '',
    pdf_file_path TEXT,
    status TEXT NOT NULL DEFAULT 'SETTLED', -- SETTLED, CANCELLED
    created_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now()),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now())
);

CREATE INDEX IF NOT EXISTS idx_invoices_user_id ON public.invoices(user_id);
CREATE INDEX IF NOT EXISTS idx_invoices_invoice_number ON public.invoices(invoice_number);
CREATE INDEX IF NOT EXISTS idx_invoices_date ON public.invoices(date DESC);

ALTER TABLE public.invoices ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Users can read own invoices" ON public.invoices;
CREATE POLICY "Users can read own invoices"
    ON public.invoices FOR SELECT
    TO authenticated
    USING (
        user_id = auth.uid() OR
        EXISTS (
            SELECT 1 FROM public.app_roles r
            WHERE r.user_id = auth.uid() AND r.role = 'SUPER_ADMIN' AND r.is_restricted = FALSE
        )
    );

DROP POLICY IF EXISTS "Users can insert own invoices" ON public.invoices;
CREATE POLICY "Users can insert own invoices"
    ON public.invoices FOR INSERT
    TO authenticated
    WITH CHECK (user_id = auth.uid());

DROP POLICY IF EXISTS "Users can update own invoices" ON public.invoices;
CREATE POLICY "Users can update own invoices"
    ON public.invoices FOR UPDATE
    TO authenticated
    USING (user_id = auth.uid())
    WITH CHECK (user_id = auth.uid());

-- ------------------------------------------------------------------------------
-- P2P Payment Requests
-- ------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.p2p_payment_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    request_id TEXT NOT NULL UNIQUE,
    requester_user_id TEXT NOT NULL,
    requester_name TEXT NOT NULL,
    payer_user_id TEXT NOT NULL,
    payer_name TEXT NOT NULL DEFAULT '',
    amount_poysha BIGINT NOT NULL,
    note TEXT NOT NULL DEFAULT '',
    qr_payload TEXT NOT NULL DEFAULT '',
    status TEXT NOT NULL DEFAULT 'PENDING', -- PENDING, ACCEPTED, DECLINED, CANCELLED
    requester_account_id BIGINT,
    payer_account_id BIGINT,
    settled_transaction_id BIGINT,
    invoice_number TEXT,
    failure_reason TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT timezone('utc'::text, now()),
    resolved_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_p2p_requests_payer ON public.p2p_payment_requests(payer_user_id);
CREATE INDEX IF NOT EXISTS idx_p2p_requests_requester ON public.p2p_payment_requests(requester_user_id);
CREATE INDEX IF NOT EXISTS idx_p2p_requests_status ON public.p2p_payment_requests(status);

ALTER TABLE public.p2p_payment_requests ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Users can view p2p requests involving them" ON public.p2p_payment_requests;
CREATE POLICY "Users can view p2p requests involving them"
    ON public.p2p_payment_requests FOR SELECT
    TO authenticated
    USING (
        payer_user_id = auth.uid()::text OR 
        requester_user_id = auth.uid()::text OR 
        payer_user_id = '' OR
        EXISTS (
            SELECT 1 FROM public.app_roles r 
            WHERE r.user_id = auth.uid() AND r.role = 'SUPER_ADMIN' AND r.is_restricted = FALSE
        )
    );

DROP POLICY IF EXISTS "Users can create p2p requests" ON public.p2p_payment_requests;
CREATE POLICY "Users can create p2p requests"
    ON public.p2p_payment_requests FOR INSERT
    TO authenticated
    WITH CHECK (
        requester_user_id = auth.uid()::text OR
        EXISTS (
            SELECT 1 FROM public.app_roles r 
            WHERE r.user_id = auth.uid() AND r.role = 'SUPER_ADMIN' AND r.is_restricted = FALSE
        )
    );

DROP POLICY IF EXISTS "Involved users can update p2p requests" ON public.p2p_payment_requests;
CREATE POLICY "Involved users can update p2p requests"
    ON public.p2p_payment_requests FOR UPDATE
    TO authenticated
    USING (
        payer_user_id = auth.uid()::text OR 
        requester_user_id = auth.uid()::text OR 
        payer_user_id = '' OR
        EXISTS (
            SELECT 1 FROM public.app_roles r 
            WHERE r.user_id = auth.uid() AND r.role = 'SUPER_ADMIN' AND r.is_restricted = FALSE
        )
    );
