import assert from "node:assert/strict";
import { readFile, readdir } from "node:fs/promises";
import test from "node:test";
import {
  resolveSignupConfirmationState,
  SIGNUP_CONFIRMATION_MESSAGE,
  SIGNUP_CONFIRMATION_STATE,
} from "../app/signup-complete/confirmation-state.js";

const templateRoot = new URL("../", import.meta.url);

async function render(path = "/") {
  const workerUrl = new URL("../dist/server/index.js", import.meta.url);
  workerUrl.searchParams.set("test", `${process.pid}-${Date.now()}`);
  const { default: worker } = await import(workerUrl.href);

  return worker.fetch(
    new Request(`http://localhost${path}`, { headers: { accept: "text/html" } }),
    { ASSETS: { fetch: async () => new Response("Not found", { status: 404 }) } },
    { waitUntil() {}, passThroughOnException() {} },
  );
}

async function loadWorker(testName) {
  const workerUrl = new URL("../dist/server/index.js", import.meta.url);
  workerUrl.searchParams.set(testName, `${process.pid}-${Date.now()}`);
  return (await import(workerUrl.href)).default;
}

const testContext = { waitUntil() {}, passThroughOnException() {} };
const testAssets = { fetch: async () => new Response("Not found", { status: 404 }) };

test("serves the public Android app config with a strict no-store JSON contract", async () => {
  const worker = await loadWorker("app-config-test");
  const response = await worker.fetch(
    new Request("http://localhost/api/app-config"),
    { ASSETS: testAssets, ANDROID_MIN_VERSION_CODE: "1" },
    testContext,
  );

  assert.equal(response.status, 200);
  assert.deepEqual(await response.json(), { android_min_version_code: 1 });
  assert.match(response.headers.get("content-type") ?? "", /^application\/json\b/i);
  assert.equal(response.headers.get("cache-control"), "no-store");
  assert.equal(response.headers.get("referrer-policy"), "no-referrer");
  assert.equal(response.headers.get("x-content-type-options"), "nosniff");
});

test("rejects invalid app config and non-GET methods", async () => {
  const worker = await loadWorker("invalid-app-config-test");
  for (const configuredValue of [undefined, "", "0", "-1", "1.5", "not-a-number", "9007199254740992"]) {
    const response = await worker.fetch(
      new Request("http://localhost/api/app-config"),
      { ASSETS: testAssets, ANDROID_MIN_VERSION_CODE: configuredValue },
      testContext,
    );
    assert.equal(response.status, 503);
    assert.deepEqual(await response.json(), { error: "service unavailable" });
    assert.equal(response.headers.get("cache-control"), "no-store");
  }

  const postResponse = await worker.fetch(
    new Request("http://localhost/api/app-config", { method: "POST" }),
    { ASSETS: testAssets, ANDROID_MIN_VERSION_CODE: "1" },
    testContext,
  );
  assert.equal(postResponse.status, 405);
  assert.equal(postResponse.headers.get("allow"), "GET");
  assert.match(postResponse.headers.get("content-type") ?? "", /^application\/json\b/i);
});

test("renders the external account deletion request flow without app redirect", async () => {
  const response = await render("/account-deletion");
  assert.equal(response.status, 200);
  const html = await response.text();
  assert.match(html, /旧アカウントの削除/);
  assert.match(html, /削除リクエストを開始/);
  assert.match(html, /登録メールアドレス/);
  assert.match(html, /type="email"/);
  assert.match(html, /type="password"/);
  assert.match(html, /メールで削除を続ける/);
  assert.match(html, /確認リンクを開くと削除依頼が始まります/);
  assert.match(html, /端末内の棋譜は消えません/);
  assert.match(html, /href="\/privacy#account-deletion"/);
  assert.doesNotMatch(html, /公開前ステータス|Web削除リクエスト受付は未実装/);
  assert.doesNotMatch(html, /intent:|android-app:|market:\/\//i);
});

test("renders privacy policy with the same deletion URL", async () => {
  const response = await render("/privacy");
  assert.equal(response.status, 200);
  const html = await response.text();
  assert.match(html, /href="\/account-deletion"/);
  assert.match(html, /id="account-deletion"/);
  for (const page of [html, await (await render("/account-deletion")).text()]) {
    assert.match(page, /2027年1月2日.*365日の経過を待たず.*レート.*旧オンライン対戦の棋譜を削除します/);
    assert.match(page, /端末内の棋譜や検討データは消えません/);
  }
  assert.match(html, /Shinp Studio/);
  assert.match(html, /13歳以上の利用者を対象/);
  assert.match(html, /shinpstudio@gmail\.com/);
  assert.doesNotMatch(html, /ブラウザ単独の削除リクエスト受付は現在準備中/);
});

test("renders the email confirmation completion page without an app redirect", async () => {
  const response = await render("/signup-complete");
  assert.equal(response.status, 200);
  const html = await response.text();
  assert.match(html, /CHANRIVA \/ SIGN-UP/);
  assert.match(html, /メールアドレスの確認結果を確認しています/);
  assert.doesNotMatch(html, /intent:|android-app:|market:\/\//i);
});

test("distinguishes successful, expired, and failed email confirmation redirects", () => {
  assert.equal(resolveSignupConfirmationState(), SIGNUP_CONFIRMATION_STATE.FAILURE);
  assert.equal(resolveSignupConfirmationState("#type=magiclink&access_token=example"), SIGNUP_CONFIRMATION_STATE.FAILURE);
  assert.equal(resolveSignupConfirmationState("#type=signup&access_token=example"), SIGNUP_CONFIRMATION_STATE.SUCCESS);
  assert.equal(
    resolveSignupConfirmationState("#error=access_denied&error_code=otp_expired&error_description=Email+link+has+expired"),
    SIGNUP_CONFIRMATION_STATE.EXPIRED,
  );
  assert.equal(
    resolveSignupConfirmationState("", "?error=access_denied&error_code=validation_failed"),
    SIGNUP_CONFIRMATION_STATE.FAILURE,
  );
  assert.equal(SIGNUP_CONFIRMATION_MESSAGE.success.title, "登録完了");
  assert.match(SIGNUP_CONFIRMATION_MESSAGE.success.action, /登録やログインなし/);
  assert.match(SIGNUP_CONFIRMATION_MESSAGE.expired.action, /アカウント不要版.*登録せずに/);
  assert.match(SIGNUP_CONFIRMATION_MESSAGE.failure.title, /確認できませんでした/);
});

test("renders the web deletion email confirmation page without an app redirect", async () => {
  const response = await render("/account-deletion/confirm");
  assert.equal(response.status, 200);
  const html = await response.text();
  assert.match(html, /削除リクエストの確認/);
  assert.match(html, /メール内の確認リンク/);
  assert.doesNotMatch(html, /intent:|android-app:|market:\/\//i);
});

test("renders the password reset page without asking for the old password", async () => {
  const response = await render("/reset-password");
  assert.equal(response.status, 200);
  const html = await response.text();
  assert.match(html, /パスワード再設定/);
  assert.match(html, /以前のパスワードを表示・復元することはありません/);
  assert.match(html, /新しいパスワード/);
  assert.doesNotMatch(html, /旧パスワード.*入力|現在のパスワード.*入力/);
  assert.doesNotMatch(html, /intent:|android-app:|market:\/\//i);
});

test("keeps the deletion API same-origin and fail-closed without its runtime secret", async () => {
  const workerUrl = new URL("../dist/server/index.js", import.meta.url);
  workerUrl.searchParams.set("api-test", `${process.pid}-${Date.now()}`);
  const { default: worker } = await import(workerUrl.href);
  const env = { ASSETS: { fetch: async () => new Response("Not found", { status: 404 }) } };
  const ctx = { waitUntil() {}, passThroughOnException() {} };

  const getResponse = await worker.fetch(new Request("http://localhost/api/account-deletion/start"), env, ctx);
  assert.equal(getResponse.status, 405);

  const crossOriginResponse = await worker.fetch(new Request("http://localhost/api/account-deletion/start", {
    method: "POST",
    headers: { "content-type": "application/json", Origin: "https://attacker.example" },
    body: JSON.stringify({ email: "someone@example.com", password: "not-a-real-password" }),
  }), env, ctx);
  assert.equal(crossOriginResponse.status, 403);

  const missingSecretResponse = await worker.fetch(new Request("http://localhost/api/account-deletion/start", {
    method: "POST",
    headers: { "content-type": "application/json", Origin: "https://chanriva.shinp-studio.com" },
    body: JSON.stringify({ email: "someone@example.com", password: "not-a-real-password" }),
  }), env, ctx);
  assert.equal(missingSecretResponse.status, 503);

  const emailStartResponse = await worker.fetch(new Request("http://localhost/api/account-deletion/email/start", {
    method: "POST",
    headers: { "content-type": "application/json", Origin: "https://chanriva.shinp-studio.com" },
    body: JSON.stringify({ email: "someone@example.com" }),
  }), env, ctx);
  assert.equal(emailStartResponse.status, 503);

  const emailConfirmResponse = await worker.fetch(new Request("http://localhost/api/account-deletion/email/confirm", {
    method: "POST",
    headers: { "content-type": "application/json", Origin: "https://chanriva.shinp-studio.com" },
    body: JSON.stringify({ access_token: "not-a-real-token" }),
  }), env, ctx);
  assert.equal(emailConfirmResponse.status, 503);
});

test("keeps the password reset API same-origin and fail-closed without its runtime secret", async () => {
  const workerUrl = new URL("../dist/server/index.js", import.meta.url);
  workerUrl.searchParams.set("password-api-test", `${process.pid}-${Date.now()}`);
  const { default: worker } = await import(workerUrl.href);
  const env = { ASSETS: { fetch: async () => new Response("Not found", { status: 404 }) } };
  const ctx = { waitUntil() {}, passThroughOnException() {} };

  const getResponse = await worker.fetch(new Request("http://localhost/api/password-reset/complete"), env, ctx);
  assert.equal(getResponse.status, 405);

  const crossOriginResponse = await worker.fetch(new Request("http://localhost/api/password-reset/complete", {
    method: "POST",
    headers: { "content-type": "application/json", Origin: "https://attacker.example" },
    body: JSON.stringify({ access_token: "not-a-real-token", password: "not-a-real-password" }),
  }), env, ctx);
  assert.equal(crossOriginResponse.status, 403);

  const missingSecretResponse = await worker.fetch(new Request("http://localhost/api/password-reset/complete", {
    method: "POST",
    headers: { "content-type": "application/json", Origin: "https://chanriva.shinp-studio.com" },
    body: JSON.stringify({ access_token: "not-a-real-token", password: "not-a-real-password" }),
  }), env, ctx);
  assert.equal(missingSecretResponse.status, 503);
});

test("sends the fixed deletion callback and never creates a user or discloses registration", async t => {
  const worker = await loadWorker("email-deletion-test");
  const env = { ASSETS: testAssets, SUPABASE_URL: "https://example.supabase.co", SUPABASE_ANON_KEY: "test-anon-key" };
  const origin = "https://chanriva.shinp-studio.com";
  const calls = [];
  let status = 400;
  t.mock.method(globalThis, "fetch", async (url, init) => {
    calls.push({ url: new URL(url), ...init });
    return Response.json({}, { status });
  });
  const post = (path, body) => worker.fetch(new Request(origin + "/api/account-deletion/email/" + path, {
    method: "POST",
    headers: { "content-type": "application/json", Origin: origin },
    body: JSON.stringify(body),
  }), env, testContext);
  const start = await post("start", { email: "unknown@example.com", redirect_to: "https://example.invalid" });
  assert.equal(start.status, 200);
  const notice = await start.text();
  assert.match(notice, /確認リンク/);
  const otp = calls[0];
  assert.equal(otp.url.origin + otp.url.pathname, env.SUPABASE_URL + "/auth/v1/otp");
  assert.deepEqual([...otp.url.searchParams], [["redirect_to", origin + "/account-deletion/confirm"]]);
  assert.deepEqual(JSON.parse(otp.body), { email: "unknown@example.com", create_user: false });
  status = 200;
  assert.equal(await (await post("start", { email: "known@example.com" })).text(), notice);
  status = 503;
  assert.equal((await post("start", { email: "known@example.com" })).status, 503);

  const token = "a".repeat(32);
  status = 400;
  const failed = await post("confirm", { access_token: token });
  assert.equal(failed.status, 400);
  assert.doesNotMatch(await failed.text(), /進行中の対局|a{32}/);
  status = 200;
  const confirm = await post("confirm", { access_token: token });
  assert.equal(confirm.status, 200);
  assert.doesNotMatch(await confirm.text(), /a{32}/);
  const rpc = calls.at(-1);
  assert.equal(rpc.url.href, env.SUPABASE_URL + "/rest/v1/rpc/request_account_deletion");
  assert.equal(rpc.headers.Authorization, "Bearer " + token);
  assert.equal(rpc.body, "{}");
});

test("keeps password deletion private and handles an unavailable backend", async t => {
  const worker = await loadWorker("password-deletion-test");
  const env = { ASSETS: testAssets, SUPABASE_URL: "https://example.supabase.co", SUPABASE_ANON_KEY: "test-anon-key" };
  const origin = "https://chanriva.shinp-studio.com";
  let authStatus = 400;
  let rpcStatus = 200;
  const mock = t.mock.method(globalThis, "fetch", async url => String(url).includes("/auth/v1/token")
    ? Response.json({ access_token: "private-token" }, { status: authStatus })
    : Response.json({}, { status: rpcStatus }));
  const submit = () => worker.fetch(new Request(origin + "/api/account-deletion/start", {
    method: "POST",
    headers: { "content-type": "application/json", Origin: origin },
    body: JSON.stringify({ email: "user@example.com", password: "private-password" }),
  }), env, testContext);
  const unknown = await submit();
  assert.equal(unknown.status, 200);
  assert.equal(mock.mock.callCount(), 1);
  authStatus = 200;
  const success = await submit();
  assert.equal(success.status, 200);
  const notice = await success.text();
  assert.equal(notice, await unknown.text());
  assert.doesNotMatch(notice, /private-token|private-password|進行中の対局/);
  const [url, init] = mock.mock.calls.at(-1).arguments;
  assert.equal(url, env.SUPABASE_URL + "/rest/v1/rpc/request_account_deletion");
  assert.equal(init.headers.Authorization, "Bearer private-token");
  rpcStatus = 503;
  assert.equal((await submit()).status, 503);
  authStatus = 503;
  assert.equal((await submit()).status, 503);
});

test("serves the three product features and offline boundaries in the initial HTML", async () => {
  const response = await render();
  assert.equal(response.status, 200);
  assert.match(response.headers.get("content-type") ?? "", /^text\/html\b/i);
  const html = await response.text();
  assert.match(html, /<title>ちゃんりば \| CHANRIVA/);
  for (const phrase of [
    "どうぶつ対局", "ひよこ", "うさぎ", "コアラ", "ぞう", "ふたり対局", "1台のスマホ",
    "リアルイベント", "外部リンク", "主催者", "アプリ内での参加受付はありません",
    "棋譜の検討", "Edax", "候補手", "正方形", "端末内", "配置と手番", "変化を試せます",
    "登録もログインも不要", "2027年1月2日のサーバーデータ削除", "初回起動時", "ダウンロード", "オフライン", "通信が必要",
  ]) assert.ok(html.includes(phrase), phrase);
  assert.doesNotMatch(html, /オンライン対局|ガチャ|コレクション|研究参加|ランキング|COMING SOON|screen-|hero-key-visual/);
  for (const href of [
    "/privacy", "/account-deletion", "/edax",
    "https://play.google.com/store/apps/details?id=com.shinpstudio.chanriva",
  ]) assert.ok(html.includes(`href="${href}"`), href);
  for (const [, hash] of html.matchAll(/href="#([^"]+)"/g)) assert.ok(html.includes(`id="${hash}"`), hash);
});

test("publishes the animal images and a dedicated wide social preview", async () => {
  const html = await (await render()).text();
  assert.match(html, /rel="canonical" href="https:\/\/chanriva\.shinp-studio\.com\/?"/);
  assert.match(html, /property="og:image" content="https:\/\/chanriva\.shinp-studio\.com\/images\/ogp.png"/);
  assert.match(html, /name="twitter:image" content="https:\/\/chanriva\.shinp-studio\.com\/images\/ogp.png"/);
  const files = await readdir(new URL("public/images", templateRoot));
  for (const file of ["brand.png", "forest-game.webp", "chick.webp", "rabbit.webp", "koala.webp", "elephant.webp", "photobook.webp", "human.webp", "review.webp"]) {
    assert.ok(files.includes(file), file);
    assert.ok(html.includes(`src="/images/${file}"`), file);
  }
  for (const [file, width, height] of [["app-icon.png", 512, 512], ["ogp.png", 1200, 630]]) {
    const png = await readFile(new URL(`public/images/${file}`, templateRoot));
    assert.equal(png.readUInt32BE(16), width);
    assert.equal(png.readUInt32BE(20), height);
  }
});

test("keeps offline setup and legacy support accessible without an app login", async () => {
  const privacy = await (await render("/privacy")).text();
  assert.match(privacy, /登録やログインなし/);
  assert.match(privacy, /起動時.*対戦相手とイベント情報/);
  assert.match(privacy, /画像・棋譜.*外部に送りません/);
  assert.match(privacy, /棋譜収集と集計も停止/);
  assert.match(privacy, /旧版と公式サイト/);
  assert.match(privacy, /旧アカウントとデータの削除/);
  const deletion = await (await render("/account-deletion")).text();
  for (const html of [privacy, deletion]) {
    assert.match(html, /研究用に複製した棋譜.*集計結果は削除/);
    assert.match(html, /同意履歴/);
    assert.doesNotMatch(html, /研究の再集計|進行中の対局/);
  }
  assert.match(deletion, /旧版で登録した/);
  assert.doesNotMatch(deletion, /ちゃんりばへログインする/);
  const setup = await (await render("/edax")).text();
  assert.match(setup, /Edax評価データの設定/);
  assert.match(setup, /初回起動時/);
  assert.match(setup, /旧版で「解析設定」/);
  assert.match(setup, /更新してください/);
  assert.match(setup, /この対局を振り返る.*常に標準データ/);
  assert.match(setup, /複数保存/);
  assert.match(setup, /深く楽しむ → 棋譜/);
  assert.doesNotMatch(setup, /初回対局で|公式の評価データを自動設定/);
  assert.match(setup, /深く楽しむ → 共通設定/);
  assert.match(setup, /github\.com\/abulmo\/edax-reversi\/releases\/tag\/v4\.4/);
});
