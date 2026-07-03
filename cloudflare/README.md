# imo2 Cloudflare Edge Backend & API Guide

This directory houses the complete source code, configurations, database schemas, and documentation for the Cloudflare-powered edge backend of **imo2**.

---

## 🏗️ Architecture Overview

The backend uses a **100% serverless, zero-cold-start architecture** deployed at Cloudflare's edge network:
1. **Cloudflare Workers**: Directs REST routing and session authentications.
2. **Cloudflare Durable Objects**: Coordinates low-latency WebRTC signalling websockets for instant audio/video pairing.
3. **Cloudflare D1**: Serves as the SQLite-based relational SQL ledger for users, calls, messages, groups, and settings.
4. **Cloudflare R2**: Object storage bucket hosting voice notes, shared pictures, and media file uploads.
5. **Cloudflare KV**: Key-value cache that stores JWT session tokens with TTL decay.
6. **Cloudflare Queues**: Manages non-blocking worker notification dispatches.

---

## 🔌 API Endpoints Documentation

All requests are served over secure `HTTPS`.

### 1. Authentication
* **Mobile Number Handshake**
  * **URL**: `/api/auth/mobile`
  * **Method**: `POST`
  * **Body**:
    ```json
    {
      "phoneNumber": "+1555123456",
      "otp": "123456"
    }
    ```
  * **Response**: `{ "token": "jwt_token_...", "userId": "usr_1234" }`

* **Email & Password Login**
  * **URL**: `/api/auth/email`
  * **Method**: `POST`
  * **Body**:
    ```json
    {
      "email": "mary@imo2.app",
      "password": "secret_password"
    }
    ```
  * **Response**: `{ "token": "jwt_token_...", "userId": "usr_mary" }`

### 2. Contacts Management
* **Add Contact**
  * **URL**: `/api/contacts`
  * **Method**: `POST`
  * **Headers**: `Authorization: Bearer <token>`
  * **Body**:
    ```json
    {
      "userId": "usr_current",
      "contactId": "usr_friend",
      "name": "Friend Nickname"
    }
    ```
  * **Response**: `{ "success": true }`

### 3. Media Upload (R2 Object Storage)
* **Upload Image / Video / Audio**
  * **URL**: `/api/media/upload`
  * **Method**: `POST`
  * **Headers**:
    * `X-FileName`: `voice_note_3s.ogg`
    * `Content-Type`: `audio/ogg`
  * **Response**: `{ "url": "https://cdn.imo2.app/media/voice_note_3s.ogg" }`

### 4. Real-time WebRTC Signalling (Durable Objects WebSocket)
* **WebSocket Signal Handshake**
  * **URL**: `/api/signal/ws?roomId=<room_id>`
  * **Protocol**: `wss://`
  * **Signaling Events (JSON)**:
    * Register: `{ "type": "register", "userId": "usr_john" }`
    * Relay WebRTC candidate:
      ```json
      {
        "type": "candidate",
        "targetUserId": "usr_alex",
        "candidate": { ... }
      }
      ```
    * Relay WebRTC SDP offer:
      ```json
      {
        "type": "offer",
        "targetUserId": "usr_alex",
        "sdp": "v=0..."
      }
      ```

---

## 🚀 Deployment Guide & Setup Instructions

Follow these steps to deploy the entire backend to your Cloudflare account.

### Prerequisites
1. Install [Node.js](https://nodejs.org) (v18+).
2. Install the Wrangler CLI globally:
   ```bash
   npm install -g wrangler
   ```
3. Login to your Cloudflare dashboard via CLI:
   ```bash
   wrangler login
   ```

### Step 1: Create the Cloudflare Resources
Run the following commands to create your SQL Database, KV Namespace, Queue, and R2 Media Bucket:

1. **Create D1 Database**:
   ```bash
   wrangler d1 create imo2-d1-db
   ```
   *Note: Copy the `database_id` from the output and paste it into `/cloudflare/wrangler.toml`.*

2. **Create KV Namespace**:
   ```bash
   wrangler kv:namespace create SESSION_KV
   ```
   *Note: Copy the ID and paste it into `/cloudflare/wrangler.toml`.*

3. **Create R2 Media Bucket**:
   ```bash
   wrangler r2 bucket create imo2-chat-media
   ```

4. **Create Notification Queue**:
   ```bash
   wrangler queue create imo2-notifications-queue
   ```

### Step 2: Seed the SQL Database Schema
Execute the database migration on Cloudflare D1 using your schema file:
```bash
wrangler d1 execute imo2-d1-db --file=./schema.sql
```

To verify the tables were created successfully:
```bash
wrangler d1 execute imo2-d1-db --command="SELECT name FROM sqlite_master WHERE type='table';"
```

### Step 3: Deploy the Worker & Durable Objects
Deploy the serverless script to the edge network:
```bash
wrangler deploy
```

Once deployment completes, wrangler will output your public URL, e.g., `https://imo2-backend.<your-subdomain>.workers.dev`.

### Step 4: Configure the Android App to use your Edge URL
To point your Android app to this deployed Cloudflare instance, update `cloudflareWorkerUrl` inside `/app/src/main/java/com/example/data/network/CloudflareApi.kt`:
```kotlin
cloudflareWorkerUrl = "https://imo2-backend.<your-subdomain>.workers.dev"
useLocalMock = false // Set to false to enable real Cloudflare synchronization
```
