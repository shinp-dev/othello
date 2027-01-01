# 旧版のオンライン対局

**オンライン対戦は2027年1月1日に恒久停止。** 以下は旧クライアントの調査用の記録。現行版の「ふたりで対局」は1台の端末で遊ぶ。[現行画面と実装](../README.md) と [外部サービスの管理](../operations.md#外部サービスの管理) を参照。

- 旧版の P2P 接続を調べるときは [通常接続設計](通常接続設計.md) と [再接続設計](再接続設計.md) を使う。
- Durable Objects と WebSocket の [設計案](新ふたり対戦_DO_WebSocket設計.md)・[軽量版](新ふたり対戦_DO_WebSocket_軽量採用設計.md) は当時の検討記録。[停止前の実装](https://github.com/shinp-dev/othello/tree/0b5cefde5020bb199b3e6b2473bd9b1d44a3940d/cloudflare-people-play) は Git 履歴で確認する。現行の [Worker 設定](../../cloudflare-people-play/wrangler.jsonc) は公開を無効にし、保存領域の識別子を維持している。
- 旧版の検証記録は [旧アプリ資料](../09_履歴/旧アプリ資料/README.md)、現行アプリの確認手順は [実機確認表](../stabilization.md#配信前に実機で確認すること) を使う。
