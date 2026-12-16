-- Approved 2026-12-08: public follows/feed, connection-scoped collaboration.
-- connection_key intentionally has no FK: unlink deletes current connections but retains history.
CREATE TABLE follows (
 id uuid PRIMARY KEY, follower_id uuid NOT NULL REFERENCES users(id), followed_id uuid NOT NULL REFERENCES users(id),
 created_at timestamptz NOT NULL, UNIQUE(follower_id,followed_id), CHECK(follower_id<>followed_id));
CREATE INDEX follows_owner ON follows(follower_id,created_at DESC,id DESC);
CREATE TABLE chat_rooms (id uuid PRIMARY KEY, connection_key uuid NOT NULL UNIQUE, user_a_id uuid NOT NULL REFERENCES users(id), user_b_id uuid NOT NULL REFERENCES users(id), CHECK(user_a_id<user_b_id), created_at timestamptz NOT NULL);
CREATE TABLE messages (id uuid PRIMARY KEY, room_id uuid NOT NULL REFERENCES chat_rooms(id), sender_id uuid NOT NULL REFERENCES users(id),
 client_message_id uuid NOT NULL, body varchar(2000) NOT NULL CHECK(length(btrim(body))>0), created_at timestamptz NOT NULL,
 UNIQUE(room_id,sender_id,client_message_id));
CREATE INDEX messages_room ON messages(room_id,created_at DESC,id DESC);
CREATE TABLE playlists (id uuid PRIMARY KEY, connection_key uuid NOT NULL UNIQUE, user_a_id uuid NOT NULL REFERENCES users(id), user_b_id uuid NOT NULL REFERENCES users(id), CHECK(user_a_id<user_b_id), title varchar(100) NOT NULL CHECK(length(btrim(title))>0),
 created_at timestamptz NOT NULL, updated_at timestamptz NOT NULL);
CREATE TABLE playlist_tracks (id uuid PRIMARY KEY, playlist_id uuid NOT NULL REFERENCES playlists(id), track_id uuid NOT NULL REFERENCES tracks(id),
 added_by uuid NOT NULL REFERENCES users(id), created_at timestamptz NOT NULL, UNIQUE(playlist_id,track_id));
CREATE INDEX playlist_tracks_list ON playlist_tracks(playlist_id,created_at,id);
CREATE TABLE posts (id uuid PRIMARY KEY, author_id uuid NOT NULL REFERENCES users(id), body varchar(1000) NOT NULL CHECK(length(btrim(body))>0),
 track_id uuid REFERENCES tracks(id), created_at timestamptz NOT NULL, updated_at timestamptz NOT NULL);
CREATE INDEX posts_feed ON posts(created_at DESC,id DESC);
CREATE TABLE post_likes (id uuid PRIMARY KEY, post_id uuid NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
 user_id uuid NOT NULL REFERENCES users(id), created_at timestamptz NOT NULL, UNIQUE(post_id,user_id));
CREATE TABLE post_comments (id uuid PRIMARY KEY, post_id uuid NOT NULL REFERENCES posts(id) ON DELETE CASCADE,
 author_id uuid NOT NULL REFERENCES users(id), body varchar(500) NOT NULL CHECK(length(btrim(body))>0), created_at timestamptz NOT NULL, updated_at timestamptz NOT NULL);
CREATE INDEX post_comments_list ON post_comments(post_id,created_at,id);
