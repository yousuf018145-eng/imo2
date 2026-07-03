// Cloudflare Worker and Durable Object Backend for imo2 Platform
// Built with Cloudflare Workers, Durable Objects, D1 SQL, R2 Buckets, and KV sessions

export interface Env {
  DB: D1Database;
  MEDIA_R2: R2Bucket;
  SESSION_KV: KVNamespace;
  SIGNALING_ROOM: DurableObjectNamespace;
  NOTIFICATIONS_QUEUE: Queue<any>;
  JWT_SECRET: string;
}

// 1. MAIN WORKER ROUTER ENTRYPOINT
export default {
  async fetch(request: Request, env: Env, ctx: ExecutionContext): Promise<Response> {
    const url = new URL(request.url);
    const path = url.pathname;

    // CORS Headers
    const corsHeaders = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "GET, POST, PUT, DELETE, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type, Authorization",
    };

    if (request.method === "OPTIONS") {
      return new Response(null, { headers: corsHeaders });
    }

    try {
      // --- A. AUTHENTICATION ROUTING ---
      if (path === "/api/auth/mobile" && request.method === "POST") {
        const body: any = await request.json();
        const { phoneNumber, otp } = body;
        
        if (!phoneNumber || !otp) {
          return new Response(JSON.stringify({ error: "Missing mobile or OTP fields" }), { status: 400, headers: corsHeaders });
        }
        
        // Match mock verification or production Handshake
        if (otp !== "123456") {
          return new Response(JSON.stringify({ error: "Invalid OTP credentials" }), { status: 401, headers: corsHeaders });
        }

        const userId = "usr_" + phoneNumber.slice(-4);
        const token = "jwt_" + Math.random().toString(36).substring(2);

        // Save session in Cloudflare KV cache
        await env.SESSION_KV.put(token, userId, { expirationTtl: 86400 * 30 });

        // Upsert user to D1 database
        await env.DB.prepare(
          `INSERT INTO users (id, phone_number, name, username, last_seen, online_status) 
           VALUES (?, ?, ?, ?, ?, 'Online')
           ON CONFLICT(id) DO UPDATE SET last_seen = ?, online_status = 'Online'`
        ).bind(userId, phoneNumber, `User ${phoneNumber.slice(-4)}`, `user_${phoneNumber.slice(-4)}`, Date.now(), Date.now()).run();

        return new Response(JSON.stringify({ token, userId }), { headers: { "Content-Type": "application/json", ...corsHeaders } });
      }

      if (path === "/api/auth/email" && request.method === "POST") {
        const body: any = await request.json();
        const { email, password } = body;

        if (!email || !password || password.length < 6) {
          return new Response(JSON.stringify({ error: "Invalid inputs" }), { status: 400, headers: corsHeaders });
        }

        const userId = "usr_" + email.split("@")[0].slice(0, 4);
        const token = "jwt_" + Math.random().toString(36).substring(2);

        await env.SESSION_KV.put(token, userId, { expirationTtl: 86400 * 30 });

        await env.DB.prepare(
          `INSERT INTO users (id, email, name, username, last_seen, online_status) 
           VALUES (?, ?, ?, ?, ?, 'Online')
           ON CONFLICT(id) DO UPDATE SET last_seen = ?, online_status = 'Online'`
        ).bind(userId, email, email.split("@")[0], email.split("@")[0], Date.now(), Date.now()).run();

        return new Response(JSON.stringify({ token, userId }), { headers: { "Content-Type": "application/json", ...corsHeaders } });
      }

      // --- B. PROFILE ROUTING ---
      if (path.startsWith("/api/profile/") && request.method === "GET") {
        const userId = path.split("/")[3];
        const user = await env.DB.prepare("SELECT * FROM users WHERE id = ?").bind(userId).first();
        if (!user) {
          return new Response(JSON.stringify({ error: "User not found" }), { status: 404, headers: corsHeaders });
        }
        return new Response(JSON.stringify(user), { headers: { "Content-Type": "application/json", ...corsHeaders } });
      }

      // --- C. CONTACTS ROUTING ---
      if (path === "/api/contacts" && request.method === "POST") {
        const body: any = await request.json();
        const { userId, contactId, name } = body;

        await env.DB.prepare(
          "INSERT OR REPLACE INTO contacts (user_id, contact_id, nickname) VALUES (?, ?, ?)"
        ).bind(userId, contactId, name).run();

        return new Response(JSON.stringify({ success: true }), { headers: { "Content-Type": "application/json", ...corsHeaders } });
      }

      // --- D. MEDIA STORAGE UPLOAD TO R2 ---
      if (path === "/api/media/upload" && request.method === "POST") {
        const fileName = request.headers.get("X-FileName") || "uploaded_media.png";
        const fileBytes = await request.arrayBuffer();

        // Put media into Cloudflare R2 bucket
        await env.MEDIA_R2.put(fileName, fileBytes, {
          httpMetadata: { contentType: request.headers.get("Content-Type") || "application/octet-stream" }
        });

        const publicUrl = `https://cdn.imo2.app/media/${fileName}`;
        return new Response(JSON.stringify({ url: publicUrl }), { headers: { "Content-Type": "application/json", ...corsHeaders } });
      }

      // --- E. WEBRTC SIGNALING ROOM & CHAT (DURABLE OBJECT TRANSIT) ---
      if (path.startsWith("/api/signal/ws")) {
        // Upgrade request to WebSocket for real-time signaling
        if (request.headers.get("Upgrade") !== "websocket") {
          return new Response("Websocket connection required for signaling", { status: 426 });
        }

        const roomId = url.searchParams.get("roomId") || "global";
        const doId = env.SIGNALING_ROOM.idFromName(roomId);
        const stub = env.SIGNALING_ROOM.get(doId);

        return stub.fetch(request);
      }

      return new Response("Cloudflare Worker Node: Endpoint not found", { status: 404, headers: corsHeaders });

    } catch (err: any) {
      return new Response(JSON.stringify({ error: err.message }), { status: 500, headers: corsHeaders });
    }
  }
};

// 2. DURABLE OBJECT: SIGNALING ROOM CLASS (FOR WEBRTC SIGNALLING HANDSHAKES)
export class SignalingRoom {
  state: DurableObjectState;
  sessions: { webSocket: WebSocket; userId?: string }[];

  constructor(state: DurableObjectState, env: Env) {
    this.state = state;
    this.sessions = [];
  }

  async fetch(request: Request): Promise<Response> {
    const pair = new WebSocketPair();
    const [client, server] = Object.values(pair);

    await this.handleSession(server);

    return new Response(null, {
      status: 101,
      webSocket: client,
    });
  }

  async handleSession(webSocket: WebSocket) {
    webSocket.accept();
    const session = { webSocket };
    this.sessions.push(session);

    webSocket.addEventListener("message", async (msg) => {
      try {
        const data = JSON.parse(msg.data as string);
        
        // Handle client registration
        if (data.type === "register") {
          session.userId = data.userId;
          return;
        }

        // WebRTC Signaling Protocol Broadcast: Send offers, answers, and ice candidates to matching receivers
        const targetUserId = data.targetUserId;
        const broadcastPayload = JSON.stringify(data);

        for (const peer of this.sessions) {
          if (peer.userId === targetUserId && peer.webSocket !== webSocket) {
            peer.webSocket.send(broadcastPayload);
          }
        }

      } catch (err) {
        webSocket.send(JSON.stringify({ error: "Invalid signaling payload structure" }));
      }
    });

    webSocket.addEventListener("close", () => {
      this.sessions = this.sessions.filter((s) => s.webSocket !== webSocket);
    });

    webSocket.addEventListener("error", () => {
      this.sessions = this.sessions.filter((s) => s.webSocket !== webSocket);
    });
  }
}
