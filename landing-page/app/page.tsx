/* eslint-disable @next/next/no-img-element -- Static, locally optimized assets served directly by the Worker. */
const opponents = [
  ["chick", "ひよこ"], ["rabbit", "うさぎ"], ["koala", "コアラ"], ["elephant", "ぞう"],
];

function Download() {
  return (
    <a className="download" href="https://play.google.com/store/apps/details?id=com.shinpstudio.chanriva">
      Google Play で入手
      <svg aria-hidden="true" width="19" height="19" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
        <path d="M4 16 16 4M5 4h11v11" />
      </svg>
    </a>
  );
}

export default function Home() {
  return (
    <>
      <header className="wrap site-header" id="top">
        <a className="brand" href="#top" aria-label="ちゃんりば トップへ">
          <img src="/images/brand.png" alt="" width="48" height="48" />
          <span>ちゃんりば<small>CHANRIVA</small></span>
        </a>
        <nav aria-label="メインナビゲーション">
          <a href="#play">どうぶつ対局</a>
          <a href="#events">リアルイベント</a>
          <a href="#review">棋譜の検討</a>
          <a className="nav-start" href="#start">はじめ方</a>
        </nav>
      </header>

      <main>
        <aside className="wrap policy-notice">
          <a className="guide" href="/account-deletion">旧アカウントをお持ちの方へ（2027年1月2日のサーバーデータ削除について）</a>
        </aside>
        <section className="hero" aria-labelledby="headline">
          <div className="wrap hero-layout">
            <div className="intro">
              <p className="eyebrow">Android 向けリバーシアプリ</p>
              <h1 id="headline">どうぶつと、<br /><span>リバーシ。</span></h1>
            </div>
            <img className="hero-art" src="/images/forest-game.webp" alt="緑のリバーシ盤を挟んで向き合うひよこと、うさぎ" width="680" height="540" fetchPriority="high" />
            <div className="hero-body">
              <p>ひよこと腕試し。友だちとは1台で。<br />迷った一手は、あとでじっくり検討。</p>
              <Download />
              <small>現行版は登録もログインも不要です。旧版をお使いの方は、アプリを削除せずに更新してください。</small>
            </div>
          </div>
        </section>

        <section className="wrap play" id="play" aria-labelledby="play-title">
          <div>
            <p className="eyebrow">どうぶつ対局</p>
            <h2 id="play-title">今日は、だれと打つ？</h2>
            <p>まずはひよこと一局。慣れてきたら、強さや打ち方の違う相手にも挑戦してみましょう。</p>
            <p>ふたり対局では、1台のスマホを交互に使います。</p>
          </div>
          <ul className="portraits" aria-label="対戦相手の例">
            {opponents.map(([id, name]) => (
              <li key={id}>
                <img src={`/images/${id}.webp`} alt="" width="380" height="508" loading="lazy" />
                {name}
              </li>
            ))}
          </ul>
        </section>

        <div className="wrap more">
          <section id="events" aria-labelledby="events-title">
            <svg className="symbol" aria-hidden="true" viewBox="0 0 48 48">
              <rect x="4" y="9" width="33" height="31" rx="5" />
              <path d="M4 18h33M12 5v8M28 5v8M12 25h4M12 32h4" />
              <path d="M34 44s10-10 10-16a10 10 0 1 0-20 0c0 6 10 16 10 16Z" fill="#ffcc67" />
              <circle cx="34" cy="28" r="3.5" fill="white" />
            </svg>
            <p className="eyebrow">リアルイベント</p>
            <h2 id="events-title">近くの対局を探す</h2>
            <p>地域の大会や体験会を一覧でチェック。開催日や会場から気になるイベントを見つけたら、外部リンクから主催者の案内へ。</p>
            <p>最新の開催情報と申し込み方法は、リンク先でご確認ください。アプリ内での参加受付はありません。</p>
          </section>

          <section id="review" aria-labelledby="review-title">
            <svg className="symbol" aria-hidden="true" viewBox="0 0 48 48">
              <rect x="4" y="4" width="34" height="34" rx="5" />
              <path d="M4 21h34M21 4v34" />
              <circle cx="12.5" cy="12.5" r="5" fill="#243b30" />
              <circle cx="29.5" cy="12.5" r="5" fill="white" />
              <circle cx="12.5" cy="29.5" r="5" fill="white" />
              <path d="M36 36l8 8" strokeWidth="5" />
              <circle cx="30" cy="30" r="10" fill="#c2ead1" />
              <circle cx="30" cy="30" r="6" fill="#243b30" />
            </svg>
            <p className="eyebrow">棋譜の検討</p>
            <h2 id="review-title">あの手を変えたら？</h2>
            <p>動物との対局を終えたら「この対局を振り返る」へ。Edaxの評価値で候補手を比較し、実戦と違う手を打って、その先の変化を試せます。</p>
            <p>盤面だけを正方形に切り抜いた画像からも、端末内で石の配置を読み取れます。配置と手番を確認し、必要な箇所を直してから検討へ。</p>
          </section>
        </div>

        <section className="wrap app-gallery" aria-labelledby="gallery-title">
          <p className="eyebrow">アプリの画面</p>
          <h2 id="gallery-title">一局のあとも、楽しめる。</h2>
          <div className="shots">
            <figure>
              <img src="/images/photobook.webp" width="540" height="1140" loading="lazy" alt="フォトブックでひよこを選んだ画面" />
              <figcaption>動物を選んで対局</figcaption>
            </figure>
            <figure>
              <img src="/images/human.webp" width="540" height="1140" loading="lazy" alt="ふたりで対局する盤面と黒の着手候補" />
              <figcaption>1台でふたり対局</figcaption>
            </figure>
            <figure>
              <img src="/images/review.webp" width="540" height="1140" loading="lazy" alt="うさぎとの対局を振り返り、候補手の評価値を比べる画面" />
              <figcaption>気になる一手を検討</figcaption>
            </figure>
          </div>
        </section>

        <section className="start" id="start" aria-labelledby="start-title">
          <div className="wrap start-layout">
            <div>
              <h2 id="start-title">最初の一局の前に</h2>
              <p>初回起動時に、対戦相手とイベント情報、対局や解析に使う標準の評価データをまとめて準備します。準備が済めばオフラインでも対局や検討を楽しめます。初回のダウンロードや情報の更新、外部サイトの閲覧には通信が必要です。</p>
              <a className="guide" href="/edax">解析用データの設定方法を見る →</a>
            </div>
            <Download />
          </div>
        </section>
      </main>
      <footer className="wrap site-footer">
        <a href="#top">ちゃんりば</a>
        <a href="/privacy">プライバシーポリシー</a>
        <a href="/account-deletion">旧アカウントの削除</a>
        <a href="mailto:shinpstudio@gmail.com">お問い合わせ</a>
        <span>© Shinp Studio</span>
      </footer>
    </>
  );
}
