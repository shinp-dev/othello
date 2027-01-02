import assert from "node:assert/strict";
import { readFile, readdir } from "node:fs/promises";
import test from "node:test";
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

test("keeps the deletion URL and privacy notice available without collecting credentials", async () => {
  for (const path of ["/account-deletion", "/privacy"]) {
    const response = await render(path);
    assert.equal(response.status, 200);
    const html = await response.text();
    assert.match(html, /旧アカウントをすべて削除しました/);
    assert.match(html, /端末内の棋譜や検討データ/);
    assert.match(html, /href="mailto:shinpstudio@gmail\.com"/);
    assert.doesNotMatch(html, /<form|<input|リクエストを開始|365日|削除します。/i);
    if (path === "/privacy") {
      assert.match(html, /id="account-deletion"/);
      assert.match(html, /href="\/account-deletion"/);
      assert.match(html, /Shinp Studio/);
      assert.match(html, /13歳以上の利用者を対象/);
      assert.match(html, /紐付けを外した研究参加の同意履歴/);
      assert.match(html, /結果判定に使った着手列/);
    } else {
      assert.match(html, /href="\/privacy#account-deletion"/);
      assert.match(html, /id="closed"/);
    }
  }
});

test("discards old email tokens and retires the credential endpoints without external calls", async t => {
  const worker = await loadWorker("retired-accounts");
  const external = t.mock.method(globalThis, "fetch", async () => { throw new Error("unexpected network"); });
  const send = (path, init) => worker.fetch(new Request("https://chanriva.shinp-studio.com" + path, init), { ASSETS: testAssets }, testContext);
  for (const path of ["/account-deletion/confirm", "/signup-complete", "/reset-password/"]) {
    const response = await send(path + "?code=sample");
    assert.equal(response.status, 303);
    assert.equal(response.headers.get("location"), "/account-deletion#closed");
    assert.equal(response.headers.get("referrer-policy"), "no-referrer");
    assert.equal(response.headers.get("cache-control"), "no-store");
  }
  for (const path of ["/api/account-deletion/start", "/api/account-deletion/email/start",
    "/api/account-deletion/email/confirm", "/api/password-reset/complete"]) {
    const response = await send(path, { method: "POST", body: "{}" });
    assert.equal(response.status, 410);
    assert.equal(await response.text(), "");
  }
  assert.equal(external.mock.callCount(), 0);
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
    "登録もログインも不要", "旧アカウントの削除完了", "初回起動時", "ダウンロード", "オフライン", "通信が必要",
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
  assert.match(privacy, /研究用に複製した棋譜.*集計結果は削除済み/);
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
