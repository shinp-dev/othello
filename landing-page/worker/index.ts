/** Cloudflare Worker entry point for the vinext-starter template. */
import { handleImageOptimization, DEFAULT_DEVICE_SIZES, DEFAULT_IMAGE_SIZES } from "vinext/server/image-optimization";
import handler from "vinext/server/app-router-entry";

interface Env {
  ASSETS: Fetcher;
  DB: D1Database;
  SUPABASE_URL: string;
  SUPABASE_ANON_KEY: string;
  ANDROID_MIN_VERSION_CODE: string;
  IMAGES: {
    input(stream: ReadableStream): {
      transform(options: Record<string, unknown>): {
        output(options: { format: string; quality: number }): Promise<{ response(): Response }>;
      };
    };
  };
}

interface ExecutionContext {
  waitUntil(promise: Promise<unknown>): void;
  passThroughOnException(): void;
}

const ACCOUNT_DELETION_PATH = "/api/account-deletion/start";
const APP_CONFIG_PATH = "/api/app-config";
const ACCOUNT_DELETION_EMAIL_START_PATH = "/api/account-deletion/email/start";
const ACCOUNT_DELETION_EMAIL_CONFIRM_PATH = "/api/account-deletion/email/confirm";
const PUBLIC_ORIGIN = "https://chanriva.shinp-studio.com";
const ACCOUNT_DELETION_EMAIL_REDIRECT_URL = `${PUBLIC_ORIGIN}/account-deletion/confirm`;
const MAX_ACCOUNT_DELETION_BODY_BYTES = 2_048;
const MAX_REQUESTS_PER_WINDOW = 5;
const RATE_LIMIT_WINDOW_MS = 10 * 60 * 1_000;
const deletionRateLimits = new Map<string, { count: number; resetAt: number }>();
const emailDeletionRateLimits = new Map<string, { count: number; resetAt: number }>();
const passwordResetRateLimits = new Map<string, { count: number; resetAt: number }>();

const appConfigHeaders = {
  "cache-control": "no-store",
  "content-type": "application/json; charset=utf-8",
  "referrer-policy": "no-referrer",
  "x-content-type-options": "nosniff",
};

function appConfig(request: Request, env: Env): Response {
  if (request.method !== "GET") {
    return new Response(JSON.stringify({ error: "method not allowed" }), {
      status: 405,
      headers: { ...appConfigHeaders, allow: "GET" },
    });
  }

  const configuredValue = env.ANDROID_MIN_VERSION_CODE;
  if (typeof configuredValue !== "string" || !/^[1-9]\d*$/.test(configuredValue)) {
    return new Response(JSON.stringify({ error: "service unavailable" }), {
      status: 503,
      headers: appConfigHeaders,
    });
  }
  const minimumVersionCode = Number(configuredValue);
  if (!Number.isSafeInteger(minimumVersionCode)) {
    return new Response(JSON.stringify({ error: "service unavailable" }), {
      status: 503,
      headers: appConfigHeaders,
    });
  }

  return new Response(JSON.stringify({ android_min_version_code: minimumVersionCode }), {
    status: 200,
    headers: appConfigHeaders,
  });
}

const genericDeletionResponse = () => new Response(JSON.stringify({
  message: "本人確認に成功すると削除依頼が始まります。確認できない場合はメールでも手続きできます。",
}), {
  status: 200,
  headers: {
    "cache-control": "no-store",
    "content-type": "application/json; charset=utf-8",
    "referrer-policy": "no-referrer",
    "x-content-type-options": "nosniff",
  },
});

const genericEmailDeletionResponse = () => new Response(JSON.stringify({
  message: "登録済みのメールアドレスに届く確認リンクを開くと、削除依頼が始まります。",
}), {
  status: 200,
  headers: {
    "cache-control": "no-store",
    "content-type": "application/json; charset=utf-8",
    "referrer-policy": "no-referrer",
    "x-content-type-options": "nosniff",
  },
});

function jsonError(message: string, status: number): Response {
  return new Response(JSON.stringify({ error: message }), {
    status,
    headers: {
      "cache-control": "no-store",
      "content-type": "application/json; charset=utf-8",
      "x-content-type-options": "nosniff",
    },
  });
}

function isRateLimited(request: Request, limits: Map<string, { count: number; resetAt: number }>): boolean {
  const key = request.headers.get("CF-Connecting-IP") ?? "unknown-client";
  const now = Date.now();
  const current = limits.get(key);
  if (!current || current.resetAt <= now) {
    limits.set(key, { count: 1, resetAt: now + RATE_LIMIT_WINDOW_MS });
    if (limits.size > 5_000) limits.clear();
    return false;
  }
  current.count += 1;
  return current.count > MAX_REQUESTS_PER_WINDOW;
}

async function startAccountDeletion(request: Request, env: Env): Promise<Response> {
  if (request.method !== "POST") return jsonError("method not allowed", 405);
  if (request.headers.get("Origin") !== PUBLIC_ORIGIN) return jsonError("origin not allowed", 403);
  if (isRateLimited(request, deletionRateLimits)) return jsonError("too many requests", 429);
  if (!env.SUPABASE_URL || !env.SUPABASE_ANON_KEY) return jsonError("service unavailable", 503);

  const contentLength = Number(request.headers.get("Content-Length") ?? "0");
  if (contentLength > MAX_ACCOUNT_DELETION_BODY_BYTES) return jsonError("request too large", 413);
  const body = await request.text();
  if (new TextEncoder().encode(body).byteLength > MAX_ACCOUNT_DELETION_BODY_BYTES) return jsonError("request too large", 413);

  let input: unknown;
  try {
    input = JSON.parse(body);
  } catch {
    return jsonError("invalid request", 400);
  }
  if (!input || typeof input !== "object") return jsonError("invalid request", 400);
  const { email, password } = input as { email?: unknown; password?: unknown };
  if (typeof email !== "string" || typeof password !== "string" || email.length < 3 || email.length > 254 || password.length === 0 || password.length > 256) {
    return jsonError("invalid request", 400);
  }

  // Use the existing Email/Password Auth provider only to establish the user's
  // identity. The password and access token are never logged, persisted, or
  // returned to the browser.
  try {
    const authResponse = await fetch(`${env.SUPABASE_URL}/auth/v1/token?grant_type=password`, {
      method: "POST",
      headers: { apikey: env.SUPABASE_ANON_KEY, "content-type": "application/json" },
      body: JSON.stringify({ email, password }),
    });
    if (authResponse.status >= 500) return jsonError("service unavailable", 503);
    if (!authResponse.ok) return genericDeletionResponse();

    const authBody = await authResponse.json() as { access_token?: unknown };
    if (typeof authBody.access_token !== "string" || authBody.access_token.length === 0) return genericDeletionResponse();

    // Only the admin Worker unlinks Research and deletes the Auth account.
    const deletion = await fetch(`${env.SUPABASE_URL}/rest/v1/rpc/request_account_deletion`, {
      method: "POST",
      headers: {
        apikey: env.SUPABASE_ANON_KEY,
        Authorization: `Bearer ${authBody.access_token}`,
        "content-type": "application/json",
      },
      body: "{}",
    });
    if (deletion.status >= 500) return jsonError("service unavailable", 503);
    // Keep credential errors indistinguishable from a successful request.
    return genericDeletionResponse();
  } catch {
    return jsonError("service unavailable", 503);
  }
}

async function startEmailAccountDeletion(request: Request, env: Env): Promise<Response> {
  if (request.method !== "POST") return jsonError("method not allowed", 405);
  if (request.headers.get("Origin") !== PUBLIC_ORIGIN) return jsonError("origin not allowed", 403);
  if (isRateLimited(request, emailDeletionRateLimits)) return jsonError("too many requests", 429);
  if (!env.SUPABASE_URL || !env.SUPABASE_ANON_KEY) return jsonError("service unavailable", 503);

  const contentLength = Number(request.headers.get("Content-Length") ?? "0");
  if (contentLength > MAX_ACCOUNT_DELETION_BODY_BYTES) return jsonError("request too large", 413);
  const body = await request.text();
  if (new TextEncoder().encode(body).byteLength > MAX_ACCOUNT_DELETION_BODY_BYTES) return jsonError("request too large", 413);

  let input: unknown;
  try {
    input = JSON.parse(body);
  } catch {
    return jsonError("invalid request", 400);
  }
  if (!input || typeof input !== "object") return jsonError("invalid request", 400);
  const { email } = input as { email?: unknown };
  if (typeof email !== "string" || email.length < 3 || email.length > 254) return jsonError("invalid request", 400);

  // Supabase Auth performs the email ownership check. create_user=false is
  // important here: a deletion request must never create an account.
  try {
    // Supabase Auth reads redirect_to from the query, outside the JSON body.
    const otpUrl = new URL("/auth/v1/otp", env.SUPABASE_URL);
    otpUrl.searchParams.set("redirect_to", ACCOUNT_DELETION_EMAIL_REDIRECT_URL);
    const response = await fetch(otpUrl, {
      method: "POST",
      headers: { apikey: env.SUPABASE_ANON_KEY, "content-type": "application/json" },
      body: JSON.stringify({ email, create_user: false }),
    });
    if (response.status >= 500) return jsonError("service unavailable", 503);
    // Do not reveal whether the account exists or whether Auth accepted the
    // request. The browser receives the same response for both cases.
    return genericEmailDeletionResponse();
  } catch {
    return jsonError("service unavailable", 503);
  }
}

async function confirmEmailAccountDeletion(request: Request, env: Env): Promise<Response> {
  if (request.method !== "POST") return jsonError("method not allowed", 405);
  if (request.headers.get("Origin") !== PUBLIC_ORIGIN) return jsonError("origin not allowed", 403);
  if (isRateLimited(request, emailDeletionRateLimits)) return jsonError("too many requests", 429);
  if (!env.SUPABASE_URL || !env.SUPABASE_ANON_KEY) return jsonError("service unavailable", 503);

  const contentLength = Number(request.headers.get("Content-Length") ?? "0");
  if (contentLength > MAX_ACCOUNT_DELETION_BODY_BYTES) return jsonError("request too large", 413);
  const body = await request.text();
  if (new TextEncoder().encode(body).byteLength > MAX_ACCOUNT_DELETION_BODY_BYTES) return jsonError("request too large", 413);

  let input: unknown;
  try {
    input = JSON.parse(body);
  } catch {
    return jsonError("invalid request", 400);
  }
  if (!input || typeof input !== "object") return jsonError("invalid request", 400);
  const { access_token: accessToken } = input as { access_token?: unknown };
  if (typeof accessToken !== "string" || accessToken.length < 20 || accessToken.length > 16_384) {
    return jsonError("invalid request", 400);
  }

  // The access token is used once for the authenticated, user-scoped RPC and
  // is never logged, persisted, or returned to the browser.
  try {
    const response = await fetch(`${env.SUPABASE_URL}/rest/v1/rpc/request_account_deletion`, {
      method: "POST",
      headers: {
        apikey: env.SUPABASE_ANON_KEY,
        Authorization: `Bearer ${accessToken}`,
        "content-type": "application/json",
      },
      body: "{}",
    });
    if (!response.ok) return jsonError("削除依頼を開始できませんでした。削除ページから確認メールを再送してください。", 400);
    return new Response(JSON.stringify({
      message: "削除依頼を受け付けました。このページを閉じてください。",
    }), {
      status: 200,
      headers: {
        "cache-control": "no-store",
        "content-type": "application/json; charset=utf-8",
        "referrer-policy": "no-referrer",
        "x-content-type-options": "nosniff",
      },
    });
  } catch {
    return jsonError("service unavailable", 503);
  }
}

async function completePasswordReset(request: Request, env: Env): Promise<Response> {
  if (request.method !== "POST") return jsonError("method not allowed", 405);
  if (request.headers.get("Origin") !== PUBLIC_ORIGIN) return jsonError("origin not allowed", 403);
  if (isRateLimited(request, passwordResetRateLimits)) return jsonError("too many requests", 429);
  if (!env.SUPABASE_URL || !env.SUPABASE_ANON_KEY) return jsonError("service unavailable", 503);

  const contentLength = Number(request.headers.get("Content-Length") ?? "0");
  if (contentLength > MAX_ACCOUNT_DELETION_BODY_BYTES) return jsonError("request too large", 413);
  const body = await request.text();
  if (new TextEncoder().encode(body).byteLength > MAX_ACCOUNT_DELETION_BODY_BYTES) return jsonError("request too large", 413);

  let input: unknown;
  try {
    input = JSON.parse(body);
  } catch {
    return jsonError("invalid request", 400);
  }
  if (!input || typeof input !== "object") return jsonError("invalid request", 400);
  const { access_token: accessToken, password } = input as { access_token?: unknown; password?: unknown };
  if (
    typeof accessToken !== "string" || accessToken.length < 20 || accessToken.length > 16_384 ||
    typeof password !== "string" || password.length < 8 || password.length > 256
  ) return jsonError("invalid request", 400);

  // The recovery access token is used only for this authenticated Supabase
  // Auth update. It is never logged, persisted, or returned to the browser.
  try {
    const authResponse = await fetch(`${env.SUPABASE_URL}/auth/v1/user`, {
      method: "PUT",
      headers: {
        apikey: env.SUPABASE_ANON_KEY,
        Authorization: `Bearer ${accessToken}`,
        "content-type": "application/json",
      },
      body: JSON.stringify({ password }),
    });
    if (!authResponse.ok) return jsonError("password reset failed", 400);
    return new Response(JSON.stringify({ message: "password updated" }), {
      status: 200,
      headers: {
        "cache-control": "no-store",
        "content-type": "application/json; charset=utf-8",
        "referrer-policy": "no-referrer",
        "x-content-type-options": "nosniff",
      },
    });
  } catch {
    return jsonError("service unavailable", 503);
  }
}

// Image security config. SVG sources with .svg extension auto-skip the
// optimization endpoint on the client side (served directly, no proxy).
// To route SVGs through the optimizer (with security headers), set
// dangerouslyAllowSVG: true in next.config.js and uncomment below:
// const imageConfig: ImageConfig = { dangerouslyAllowSVG: true };

const worker = {
  async fetch(request: Request, env: Env, ctx: ExecutionContext): Promise<Response> {
    const url = new URL(request.url);

    if (url.pathname === APP_CONFIG_PATH) {
      return appConfig(request, env);
    }

    if (url.pathname === ACCOUNT_DELETION_PATH) {
      return startAccountDeletion(request, env);
    }

    if (url.pathname === ACCOUNT_DELETION_EMAIL_START_PATH) {
      return startEmailAccountDeletion(request, env);
    }

    if (url.pathname === ACCOUNT_DELETION_EMAIL_CONFIRM_PATH) {
      return confirmEmailAccountDeletion(request, env);
    }

    if (url.pathname === "/api/password-reset/complete") {
      return completePasswordReset(request, env);
    }

    if (url.pathname === "/_vinext/image") {
      const allowedWidths = [...DEFAULT_DEVICE_SIZES, ...DEFAULT_IMAGE_SIZES];
      return handleImageOptimization(request, {
        fetchAsset: (path) => env.ASSETS.fetch(new Request(new URL(path, request.url))),
        transformImage: async (body, { width, format, quality }) => {
          const result = await env.IMAGES.input(body).transform(width > 0 ? { width } : {}).output({ format, quality });
          return result.response();
        },
      }, allowedWidths);
    }

    return handler.fetch(request, env, ctx);
  },
};

export default worker;
