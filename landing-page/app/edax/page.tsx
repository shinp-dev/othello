/* eslint-disable @next/next/no-html-link-for-pages -- vinext Link prefetch throws in the production legal pages. */
import type { Metadata } from "next";


export const metadata: Metadata = {
  title: "Edax評価データの設定 | ちゃんりば",
  description: "ちゃんりばで使用するEdax評価データの取得・設定方法。",
  alternates: { canonical: "https://chanriva.shinp-studio.com/edax" },
};

export default function EdaxPage() {
  return (
    <main className="policy-page">
      <div className="policy-page-inner">
        <a className="policy-back" href="/">← ちゃんりばトップへ</a>
        <p className="section-kicker">CHANRIVA / EDAX</p>
        <h1>Edax評価データの設定</h1>
        <p className="policy-notice">
          アカウント不要版では、初回起動時に標準の評価データを自動で準備します。ご自分でファイルを用意する必要はありません。
        </p>
        <p>旧版で「解析設定」が表示される場合は、そこから評価データを設定してください。以下はアカウント不要版の手順です。</p>

        <h2>最初の準備</h2>
        <p>
          インターネットに接続してアプリを開いてください。ちゃんりばは、対戦相手やイベント情報と一緒に、Edax公式の<code>eval.7z</code>を取得し、端末内で<code>eval.dat</code>を展開・検証します。
        </p>
        <p>
          「更新してください」と表示されたら、接続を確認して「更新」を押してください。準備が済んだ標準データは、次の起動時にもそのまま使えます。
        </p>

        <h2>検討用のデータを切り替える</h2>
        <p>
          「深く楽しむ → 共通設定」で、手元のEdax互換の<code>eval.dat</code>を複数保存し、標準データと切り替えられます。選択中の追加データを削除しても、標準データは残ります。
        </p>
        <p>
          選んだ評価データと任意の定石ファイルは、「深く楽しむ」の棋譜レビュー、任意盤面からの検討、理論探求に使います。どうぶつとの対局と、結果画面の「この対局を振り返る」では、常に標準データを使います。追加したデータで同じ対局を見直すには、「深く楽しむ → 棋譜」から開いてください。
        </p>

        <h2>使用するEdax</h2>
        <p>解析エンジンはEdax 4.6、標準の評価データはEdax公式のv4.4を使用しています。</p>
        <p>
          <a href="https://github.com/abulmo/edax-reversi/releases/tag/v4.4" rel="noreferrer">Edax公式v4.4リリースを見る</a>
          <br />
          <a href="https://github.com/abulmo/edax-reversi" rel="noreferrer">Edax公式プロジェクトを見る</a>
        </p>

        <h2>配布について</h2>
        <p>
          評価データはCHANRIVAのAPK/AABにも、Shinp Studioのサイトにも配布・同梱していません。ちゃんりばはEdax公式・公認アプリではありません。
        </p>
        <div className="policy-footer">
          <a className="policy-back" href="/">← トップへ戻る</a>
        </div>
      </div>
    </main>
  );
}
