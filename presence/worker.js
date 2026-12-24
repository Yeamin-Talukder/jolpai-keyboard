// Counts the people on the Jolpai website right now. It holds one open WebSocket for each
// visiting browser and answers with how many there are. It stores nothing, reads no cookie
// and gives nobody an id. The page's side is website/presence.js.

// Pages from other sites are turned away, so their visitors are never counted here.
const SITES = ['https://yeamin-talukder.github.io'];
// A page pings every 30 s; one silent for this long is gone (lost network, sleeping phone).
const STALE_MS = 80_000;

export default {
  fetch(request, env) {
    if (request.headers.get('Upgrade') !== 'websocket') {
      return new Response('Expected a WebSocket', { status: 426 });
    }
    if (!SITES.includes(request.headers.get('Origin'))) {
      return new Response('Not allowed', { status: 403 });
    }
    return env.ROOM.get(env.ROOM.idFromName('site')).fetch(request);
  },
};

// One Durable Object holds every connection. It uses WebSocket hibernation, so it can sleep
// between messages; what it knows about a socket is only when it last spoke.
export class Room {
  constructor(ctx) {
    this.ctx = ctx;
  }

  fetch() {
    const [client, server] = Object.values(new WebSocketPair());
    this.ctx.acceptWebSocket(server);
    server.serializeAttachment({ seen: Date.now() });
    this.tellEveryone();
    return new Response(null, { status: 101, webSocket: client });
  }

  webSocketMessage(ws) {
    ws.serializeAttachment({ seen: Date.now() });
    const { live, dropped } = this.sweep();
    // Only the sender needs an answer, unless the number has just gone down.
    for (const socket of dropped ? live : [ws]) send(socket, live.length);
  }

  webSocketClose(ws) {
    close(ws);
    this.tellEveryone(ws);
  }

  webSocketError(ws) {
    this.webSocketClose(ws);
  }

  tellEveryone(gone) {
    const { live } = this.sweep(gone);
    for (const socket of live) send(socket, live.length);
  }

  // The sockets that are still there, closing the silent ones.
  sweep(gone) {
    const now = Date.now();
    const live = [];
    let dropped = false;
    for (const ws of this.ctx.getWebSockets()) {
      if (ws === gone) continue;
      if (now - ws.deserializeAttachment().seen > STALE_MS) {
        close(ws);
        dropped = true;
      } else {
        live.push(ws);
      }
    }
    return { live, dropped };
  }
}

// A socket can close under our feet; that must not stop the others from hearing.
function send(ws, n) {
  try { ws.send(JSON.stringify({ n })); } catch {}
}

function close(ws) {
  try { ws.close(1000); } catch {}
}
