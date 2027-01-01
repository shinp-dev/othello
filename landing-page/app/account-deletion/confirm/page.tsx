/* eslint-disable @next/next/no-html-link-for-pages -- vinext Link prefetch throws in the production legal pages. */
"use client";

import { useEffect, useState } from "react";

export default function AccountDeletionConfirmPage() {
  const [status, setStatus] = useState("確認リンクを確認しています…");

  useEffect(() => {
    const hash = new URLSearchParams(window.location.hash.slice(1));
    const accessToken = hash.get("access_token");
    window.history.replaceState({}, document.title, window.location.pathname);
    if (!accessToken) {
      queueMicrotask(() => setStatus("確認リンクが無効か期限切れです。削除ページから確認メールを再送してください。"));
      return;
    }

    void fetch("/api/account-deletion/email/confirm", {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify({ access_token: accessToken }),
    })
      .then(async (response) => {
        const body = await response.json().catch(() => ({})) as { message?: string; error?: string };
        if (!response.ok) throw new Error(body.error ?? "削除リクエストを開始できませんでした。");
        setStatus(body.message ?? "削除依頼を受け付けました。このページを閉じてください。");
      })
      .catch((error: unknown) => {
        setStatus(error instanceof Error ? error.message : "削除リクエストを開始できませんでした。");
      });
  }, []);

  return (
    <main className="policy-page">
      <div className="policy-page-inner">
        <a className="policy-back" href="/account-deletion">← アカウント削除へ戻る</a>
        <p className="section-kicker">CHANRIVA / ACCOUNT DELETION</p>
        <h1>削除リクエストの確認</h1>
        <p>メール内の確認リンクで本人確認ができると、削除依頼が始まります。</p>
        <p aria-live="polite">{status}</p>
        <p className="policy-footer"><a href="/privacy">プライバシーポリシー</a> · <a href="/">ちゃんりばトップへ</a></p>
      </div>
    </main>
  );
}
