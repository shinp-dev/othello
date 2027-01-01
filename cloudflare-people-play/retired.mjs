// Keep the three existing Durable Object namespaces. No request opens a room,
// reads storage, forwards a token or accepts a WebSocket.
function retired() {
  return Response.json({ error: "ONLINE_PLAY_RETIRED" }, { status: 410 });
}

export default { fetch: retired };

export class Room {
  fetch() { return retired(); }
}
export class RoomRegistry extends Room {}
export class PeopleSocialRegistry extends Room {}
