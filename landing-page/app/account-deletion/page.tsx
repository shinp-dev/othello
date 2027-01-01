/* eslint-disable @next/next/no-html-link-for-pages -- vinext Link prefetch throws in the production legal pages. */
import AccountDeletionForm from "./AccountDeletionForm";

export const metadata = {
  title: "アカウント削除 | ちゃんりば",
  description: "ちゃんりば（CHANRIVA）のアカウント削除案内。",
};

export default function AccountDeletionPage() {
  return (
    <main className="policy-page">
      <div className="policy-page-inner">
        <a className="policy-back" href="/">← ちゃんりばトップへ</a>
        <p className="section-kicker">CHANRIVA / ACCOUNT DELETION</p>
        <h1>旧アカウントの削除</h1>
        <p>旧版で登録した「ちゃんりば」のアカウントを削除できます。アプリの更新やアンインストールだけでは削除されません。</p>
        <p>本人確認後、認証情報とレートを削除し、棋譜・同意履歴とアカウントの紐付けを外します。端末内の棋譜は消えません。</p>
        <AccountDeletionForm />
        <h2>削除後に残る情報</h2>
        <p>対局相手が保存した元の棋譜、本人との紐付けを外した研究参加の同意履歴、処理の確認に必要な削除依頼の記録は残る場合があります。研究用に複製した棋譜と集計結果は削除済みです。</p>
        <p><a href="/privacy#account-deletion">旧アカウントの保管期間と自動削除</a></p>
        <p>お問い合わせは <a href="mailto:shinpstudio@gmail.com">shinpstudio@gmail.com</a> へ。パスワードや確認リンクは送らないでください。</p>
        <div className="policy-footer"><a href="/privacy">プライバシーポリシーへ</a> · <a href="/">ちゃんりばトップへ</a></div>
      </div>
    </main>
  );
}
