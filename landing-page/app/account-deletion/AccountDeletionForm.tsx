"use client";

import { type FormEvent, useState } from "react";

export default function AccountDeletionForm() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [status, setStatus] = useState<string | null>(null);
  const [emailLinkStatus, setEmailLinkStatus] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [emailLinkSending, setEmailLinkSending] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSubmitting(true);
    setStatus(null);
    try {
      const response = await fetch("/api/account-deletion/start", {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify({ email, password }),
      });
      const body = await response.json().catch(() => ({})) as { message?: string; error?: string };
      if (!response.ok) {
        setStatus(response.status === 429 || response.status >= 500
          ? "しばらく時間をおいてから、もう一度お試しください。"
          : "入力内容を確認して、もう一度お試しください。");
        return;
      }
      setStatus(body.message ?? "確認処理を受け付けました。");
      setPassword("");
    } catch {
      setStatus("通信に失敗しました。HTTPS接続を確認してから、もう一度お試しください。");
    } finally {
      setSubmitting(false);
    }
  }

  async function sendEmailLink() {
    setEmailLinkSending(true);
    setEmailLinkStatus(null);
    try {
      const response = await fetch("/api/account-deletion/email/start", {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify({ email: email.trim() }),
      });
      const body = await response.json().catch(() => ({})) as { message?: string; error?: string };
      if (!response.ok) {
        setEmailLinkStatus(response.status === 429 || response.status >= 500
          ? "しばらく時間をおいてから、もう一度お試しください。"
          : "入力内容を確認して、もう一度お試しください。");
        return;
      }
      setEmailLinkStatus(body.message ?? "登録済みのメールアドレスに届く確認リンクを開くと、削除依頼が始まります。");
    } catch {
      setEmailLinkStatus("通信に失敗しました。HTTPS接続を確認してから、もう一度お試しください。");
    } finally {
      setEmailLinkSending(false);
    }
  }

  return (
    <form className="deletion-form" onSubmit={submit}>
      <h2>本人確認</h2>
      <label>
        登録メールアドレス
        <input type="email" value={email} onChange={(event) => setEmail(event.target.value)} autoComplete="username" required />
      </label>
      <label>
        パスワード
        <input type="password" value={password} onChange={(event) => setPassword(event.target.value)} autoComplete="current-password" required />
      </label>
      <button type="submit" disabled={submitting}>{submitting ? "確認中…" : "削除リクエストを開始"}</button>
      <p className="deletion-form-note">このサイトにパスワードは保存されません。</p>
      {status ? <p className="deletion-form-status" aria-live="polite">{status}</p> : null}
      <div className="deletion-form-divider">
        <h3>パスワードを使えない場合</h3>
        <p>メールアドレスだけ入力してください。届いた確認リンクを開くと削除依頼が始まります。</p>
        <button type="button" onClick={sendEmailLink} disabled={emailLinkSending || email.trim() === ""}>
          {emailLinkSending ? "送信中…" : "メールで削除を続ける"}
        </button>
        {emailLinkStatus ? <p className="deletion-form-status" aria-live="polite">{emailLinkStatus}</p> : null}
      </div>
    </form>
  );
}
