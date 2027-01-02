/** Cloudflare Worker entry point for the vinext-starter template. */
import { handleImageOptimization, DEFAULT_DEVICE_SIZES, DEFAULT_IMAGE_SIZES } from "vinext/server/image-optimization";
import handler from "vinext/server/app-router-entry";

interface Env {
  ASSETS: Fetcher;
  DB: D1Database;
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

const APP_CONFIG_PATH = "/api/app-config";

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

const worker = {
  async fetch(request: Request, env: Env, ctx: ExecutionContext): Promise<Response> {
    const url = new URL(request.url);

    if (url.pathname === APP_CONFIG_PATH) {
      return appConfig(request, env);
    }

    // Discard legacy confirmation codes and fragments without forwarding them.
    const path = url.pathname.replace(/\/+$/, "");
    if (["/account-deletion/confirm", "/signup-complete", "/reset-password"].includes(path)) {
      return new Response(null, {
        status: 303,
        headers: {
          location: "/account-deletion#closed",
          "cache-control": "no-store",
          "referrer-policy": "no-referrer",
        },
      });
    }
    if (path.startsWith("/api/account-deletion/") || path === "/api/password-reset/complete") {
      return new Response(null, { status: 410, headers: { "cache-control": "no-store" } });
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
