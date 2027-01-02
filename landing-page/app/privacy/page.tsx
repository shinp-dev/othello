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
        <p>オンライン対戦は終了し、研究用の棋譜収集と集計も停止しました。公式サイトの配信にはCloudflareを利用します。接続ログが不正利用対策や障害対応のために扱われる場合があります。</p>

        <h2 id="account-deletion">旧アカウントとデータの削除</h2>
        <p>2027年1月2日、保管方針を変更し、最終利用日を問わず<a href="/account-deletion">旧アカウントをすべて削除しました</a>。認証情報、利用者ごとのレートとその履歴、旧オンライン対戦の棋譜一覧と元棋譜、研究用に複製した棋譜・局面・集計結果は削除済みです。</p>
        <p>Supabaseには、旧対戦の結果判定に使った着手列、対戦開始時のレートなどの処理記録、旧アカウントとの紐付けを外した研究参加の同意履歴、削除処理の確認用記録が残ります。端末内の棋譜や検討データは変わりません。</p>
        <p>お問い合わせは <a href="mailto:shinpstudio@gmail.com">shinpstudio@gmail.com</a> へ。</p>
        <div className="policy-footer"><a href="/">ちゃんりばトップへ</a></div>
      </div>
    </main>
  );
}
