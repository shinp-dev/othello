/* eslint-disable @next/next/no-html-link-for-pages -- vinext Link prefetch throws in the production legal pages. */
export const metadata = {
  title: "プライバシーポリシー | ちゃんりば",
  description: "ちゃんりば（CHANRIVA）のプライバシーポリシー。",
};

export default function PrivacyPage() {
  return (
    <main className="policy-page">
      <div className="policy-page-inner">
        <a className="policy-back" href="/">← ちゃんりばトップへ</a>
        <p className="section-kicker">CHANRIVA / PRIVACY</p>
        <h1>プライバシーポリシー</h1>
        <p className="policy-updated">Shinp Studio ｜ 2027年1月2日更新</p>
        <p>「ちゃんりば」は13歳以上の利用者を対象としています。現在のアプリは登録やログインなしで遊べます。</p>

        <h2>端末に保存する情報</h2>
        <p>棋譜、検討した局面や変化、攻略状況、設定は端末に保存します。盤面画像の読み取りと解析も端末内で行い、画像・棋譜・追加した評価データや定石を外部に送りません。</p>
        <p>端末内のデータは、Androidの設定で「ちゃんりば」のストレージを消去するとすべて消えます。元に戻せません。</p>

        <h2>通信する場合</h2>
        <p>起動時や手動更新時に、対戦相手とイベント情報を確認し、必要に応じて標準の解析データを取得します。GitHubなどの配信先はIPアドレスなどの接続情報を扱う場合があります。イベントの外部サイトでは各運営者の方針が適用されます。</p>

        <h2>旧版と公式サイト</h2>
        <p>オンライン対戦は終了しました。研究用の棋譜収集と集計も停止し、研究用に複製した棋譜・局面・集計結果は削除しました。旧対戦の元棋譜やレート、研究参加の同意履歴は別に管理しています。</p>
        <p>旧アカウントの本人確認・管理・削除にはメールアドレスと利用者IDを使います。公式サイトの運営と認証・データ保存にはCloudflareとSupabaseを利用し、通信はHTTPSで保護します。各社は不正利用対策や障害対応のため接続ログを扱う場合があります。</p>

        <h2 id="account-deletion">旧アカウントとデータの削除</h2>
        <p><a href="/account-deletion">アカウント削除ページ</a>から申請できます。認証情報やレートを削除し、棋譜・同意履歴と本人のアカウントとの紐付けを外します。対局相手の記録や、処理の確認に必要な削除依頼の記録は残る場合があります。</p>
        <p>メール未確認の場合は登録から7日、確認済みの場合は旧版の最終利用から365日を過ぎると、予告なく削除の対象になります。現行版の利用でこの期限は延びません。</p>
        <p>お問い合わせは <a href="mailto:shinpstudio@gmail.com">shinpstudio@gmail.com</a> へ。</p>
        <div className="policy-footer"><a href="/">ちゃんりばトップへ</a></div>
      </div>
    </main>
  );
}
