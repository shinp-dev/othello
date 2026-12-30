// The optional preview database is injected only when hosting.json enables D1.
declare namespace Cloudflare {
  interface Env {
    DB?: D1Database;
  }
}
