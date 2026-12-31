# 旧版のオンライン対局

旧クライアントの障害調査やサーバーの引継ぎ用の記録。現行版の「ふたりで対局」は1台の端末で遊ぶ。[現行画面と実装](../README.md) と [外部サービスの管理](../operations.md#外部サービスを縮小する順番) を参照。

- 旧版の P2P 接続を調べるときは [通常接続設計](通常接続設計.md) と [再接続設計](再接続設計.md) を使う。
- Durable Objects と WebSocket の [設計案](新ふたり対戦_DO_WebSocket設計.md)・[軽量版](新ふたり対戦_DO_WebSocket_軽量採用設計.md) は当時の検討記録。現在の Worker の実装は [cloudflare-people-play](../../cloudflare-people-play/) で確認する。
- 旧版の検証記録は [旧アプリ資料](../09_履歴/旧アプリ資料/README.md)、現行アプリの確認手順は [実機確認表](../stabilization.md#配信前に実機で確認すること) を使う。
