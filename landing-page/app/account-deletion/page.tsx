/* eslint-disable @next/next/no-html-link-for-pages -- vinext Link prefetch throws in the production legal pages. */
export const metadata = {
  title: "旧アカウントの削除完了 | ちゃんりば",
  description: "ちゃんりばの旧アカウントはすべて削除しました。お手続きは不要です。",
};

export default function AccountDeletionPage() {
  return (
    <main className="policy-page">
      <div className="policy-page-inner">
        <a className="policy-back" href="/">← ちゃんりばトップへ</a>
        <p className="section-kicker">CHANRIVA / ACCOUNT DELETION</p>
        <h1 id="closed">旧アカウントの削除が完了しました</h1>
        <p>ちゃんりばは2027年1月1日にオンライン対戦を終了し、1月2日に旧アカウントをすべて削除しました。</p>
        <p className="policy-notice">お手続きは不要です。端末内の棋譜や検討データはそのままお使いいただけます。</p>
        <p><a href="/privacy#account-deletion">削除した情報と残る記録</a></p>
        <p>お問い合わせは <a href="mailto:shinpstudio@gmail.com">shinpstudio@gmail.com</a> へ。</p>
        <div className="policy-footer"><a href="/privacy">プライバシーポリシーへ</a> · <a href="/">ちゃんりばトップへ</a></div>
      </div>
    </main>
  );
}
