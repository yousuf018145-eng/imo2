-- Cloudflare D1 SQL Schema for imo2 Messaging and calling backend platform

-- 1. Users Table
CREATE TABLE IF NOT EXISTS users (
    id TEXT PRIMARY KEY,
    phone_number TEXT UNIQUE,
    email TEXT UNIQUE,
    name TEXT NOT NULL,
    username TEXT UNIQUE NOT NULL,
    profile_picture_url TEXT,
    about TEXT DEFAULT 'Hey there! I am using imo2.',
    online_status TEXT DEFAULT 'Offline',
    last_seen INTEGER NOT NULL,
    created_at INTEGER DEFAULT (strftime('%s', 'now') * 1000)
);

CREATE INDEX IF NOT EXISTS idx_users_phone ON users(phone_number);
CREATE INDEX IF NOT EXISTS idx_users_username ON users(username);

-- 2. Contacts Table
CREATE TABLE IF NOT EXISTS contacts (
    user_id TEXT NOT NULL,
    contact_id TEXT NOT NULL,
    nickname TEXT,
    is_favorite INTEGER DEFAULT 0,
    is_blocked INTEGER DEFAULT 0,
    created_at INTEGER DEFAULT (strftime('%s', 'now') * 1000),
    PRIMARY KEY (user_id, contact_id),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (contact_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_contacts_user ON contacts(user_id);

-- 3. Chats Table (Representing conversational meta)
CREATE TABLE IF NOT EXISTS chats (
    chat_id TEXT PRIMARY KEY, -- Group ID or unique combined hash for 1-to-1 chats
    is_group INTEGER DEFAULT 0,
    chat_name TEXT,
    chat_picture_url TEXT,
    last_message_text TEXT,
    last_message_timestamp INTEGER DEFAULT 0,
    created_at INTEGER DEFAULT (strftime('%s', 'now') * 1000)
);

-- 4. Messages Table
CREATE TABLE IF NOT EXISTS messages (
    message_id TEXT PRIMARY KEY,
    chat_id TEXT NOT NULL,
    sender_id TEXT NOT NULL,
    sender_name TEXT NOT NULL,
    content TEXT NOT NULL,
    message_type TEXT NOT NULL, -- TEXT, IMAGE, VIDEO, VOICE, FILE, LOCATION
    timestamp INTEGER NOT NULL,
    is_read INTEGER DEFAULT 0,
    reply_to_message_id TEXT,
    reply_to_message_text TEXT,
    media_url TEXT,
    latitude REAL,
    longitude REAL,
    file_name TEXT,
    file_size TEXT,
    duration INTEGER, -- Voice note or call duration
    FOREIGN KEY (chat_id) REFERENCES chats(chat_id) ON DELETE CASCADE,
    FOREIGN KEY (sender_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_messages_chat_timestamp ON messages(chat_id, timestamp);

-- 5. Groups Table (Sub-groups & Members metadata)
CREATE TABLE IF NOT EXISTS groups (
    group_id TEXT PRIMARY KEY,
    group_name TEXT NOT NULL,
    description TEXT,
    created_by TEXT NOT NULL,
    created_timestamp INTEGER DEFAULT (strftime('%s', 'now') * 1000),
    group_picture_url TEXT,
    FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE CASCADE
);

-- Group Members Junction Table
CREATE TABLE IF NOT EXISTS group_members (
    group_id TEXT NOT NULL,
    user_id TEXT NOT NULL,
    role TEXT DEFAULT 'MEMBER', -- ADMIN, MEMBER
    joined_at INTEGER DEFAULT (strftime('%s', 'now') * 1000),
    PRIMARY KEY (group_id, user_id),
    FOREIGN KEY (group_id) REFERENCES groups(group_id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 6. Calls Table (Session logs)
CREATE TABLE IF NOT EXISTS calls (
    call_id TEXT PRIMARY KEY,
    caller_id TEXT NOT NULL,
    receiver_id TEXT NOT NULL,
    call_type TEXT NOT NULL, -- VOICE, VIDEO
    was_connected INTEGER DEFAULT 1,
    duration_seconds INTEGER DEFAULT 0,
    timestamp INTEGER NOT NULL,
    FOREIGN KEY (caller_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (receiver_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_calls_users ON calls(caller_id, receiver_id);

-- 7. Notifications Log Table
CREATE TABLE IF NOT EXISTS notifications (
    notification_id TEXT PRIMARY KEY,
    user_id TEXT NOT NULL,
    title TEXT NOT NULL,
    body TEXT NOT NULL,
    status TEXT DEFAULT 'PENDING', -- PENDING, SENT, FAILED
    created_at INTEGER DEFAULT (strftime('%s', 'now') * 1000),
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 8. App Settings Table
CREATE TABLE IF NOT EXISTS settings (
    user_id TEXT PRIMARY KEY,
    is_dark_mode INTEGER DEFAULT 1,
    selected_language TEXT DEFAULT 'en',
    notifications_enabled INTEGER DEFAULT 1,
    data_saver_enabled INTEGER DEFAULT 0,
    low_bandwidth_mode INTEGER DEFAULT 0,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
