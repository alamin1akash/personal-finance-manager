// Supabase Edge Function: otp-rate-guard
// Protects Phone OTP requests from SMS pumping & brute-force abuse.
// Deploy with: supabase functions deploy otp-rate-guard
// Requires env vars configured in Supabase Edge Function Secrets (NEVER in APK):
//   SUPABASE_URL, SUPABASE_ANON_KEY

import { serve } from "https://deno.land/std@0.224.0/http/server.ts";

const WINDOW_MS = 10 * 60 * 1000; // 10 minutes
const MAX_REQUESTS_PER_PHONE = 3;
const MAX_REQUESTS_PER_IP = 10;

// Note: For multi-region production traffic, back these counters with Redis/KV or Postgres.
const phoneHits = new Map<string, number[]>();
const ipHits = new Map<string, number[]>();

function isRateLimited(store: Map<string, number[]>, key: string, max: number): boolean {
  const now = Date.now();
  const recent = (store.get(key) ?? []).filter((ts) => now - ts < WINDOW_MS);
  if (recent.length >= max) {
    store.set(key, recent);
    return true;
  }
  recent.push(now);
  store.set(key, recent);
  return false;
}

function isValidE164(phone: string): boolean {
  return /^\+[1-9]\d{7,14}$/.test(phone);
}

serve(async (req: Request) => {
  if (req.method !== "POST") {
    return new Response(JSON.stringify({ error: "Method not allowed" }), {
      status: 405,
      headers: { "Content-Type": "application/json" },
    });
  }

  try {
    const body = await req.json();
    const phone = String(body?.phone ?? "").trim();

    if (!isValidE164(phone)) {
      return new Response(JSON.stringify({ error: "Invalid phone number format (E.164 required)" }), {
        status: 400,
        headers: { "Content-Type": "application/json" },
      });
    }

    const clientIp = req.headers.get("x-forwarded-for")?.split(",")[0]?.trim() ?? "unknown";
    if (
      isRateLimited(phoneHits, phone, MAX_REQUESTS_PER_PHONE) ||
      isRateLimited(ipHits, clientIp, MAX_REQUESTS_PER_IP)
    ) {
      return new Response(JSON.stringify({ error: "Too many OTP requests. Please wait 10 minutes." }), {
        status: 429,
        headers: { "Content-Type": "application/json" },
      });
    }

    const supabaseUrl = Deno.env.get("SUPABASE_URL");
    const anonKey = Deno.env.get("SUPABASE_ANON_KEY");
    if (!supabaseUrl || !anonKey) {
      return new Response(JSON.stringify({ error: "Server auth configuration missing" }), {
        status: 500,
        headers: { "Content-Type": "application/json" },
      });
    }

    const otpResponse = await fetch(`${supabaseUrl}/auth/v1/otp`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        apikey: anonKey,
      },
      body: JSON.stringify({ phone }),
    });

    if (!otpResponse.ok) {
      // Never log phone numbers or raw OTP responses
      return new Response(JSON.stringify({ error: "Unable to dispatch OTP at this time." }), {
        status: otpResponse.status,
        headers: { "Content-Type": "application/json" },
      });
    }

    return new Response(JSON.stringify({ sent: true }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  } catch {
    return new Response(JSON.stringify({ error: "Invalid request payload" }), {
      status: 400,
      headers: { "Content-Type": "application/json" },
    });
  }
});
