-- Read-only demonstration. Pass synthetic demo_email_a / demo_email_b using psql -v.
-- Does not select password hashes, invitation tokens, message bodies, or other users' data.
\set ON_ERROR_STOP on
BEGIN ISOLATION LEVEL REPEATABLE READ READ ONLY;
SET LOCAL statement_timeout = '5s';

SELECT nickname, id
FROM users
WHERE email IN (:'demo_email_a', :'demo_email_b') AND deleted_at IS NULL
ORDER BY nickname;

SELECT u.nickname, p.status,
       (SELECT count(*) FROM user_artists a WHERE a.user_id=u.id) AS artist_count,
       (SELECT count(*) FROM user_tracks t WHERE t.user_id=u.id) AS track_count,
       (SELECT count(*) FROM user_taste_tags t WHERE t.user_id=u.id) AS tag_count
FROM users u JOIN taste_profiles p ON p.user_id=u.id
WHERE u.email IN (:'demo_email_a', :'demo_email_b')
ORDER BY u.nickname;

SELECT sender.nickname AS sender, recipient.nickname AS recipient,
       r.status, r.resolved_at,
       EXISTS(SELECT 1 FROM connections c WHERE c.accepted_request_id=r.id) AS currently_connected
FROM interest_requests r
JOIN users sender ON sender.id=r.sender_id
JOIN users recipient ON recipient.id=r.recipient_id
WHERE sender.email IN (:'demo_email_a', :'demo_email_b')
  AND recipient.email IN (:'demo_email_a', :'demo_email_b')
ORDER BY r.created_at DESC, r.id DESC
LIMIT 5;

SELECT count(*) AS retained_messages
FROM messages m JOIN chat_rooms room ON room.id=m.room_id
WHERE room.user_a_id IN (SELECT id FROM users WHERE email IN (:'demo_email_a', :'demo_email_b'))
  AND room.user_b_id IN (SELECT id FROM users WHERE email IN (:'demo_email_a', :'demo_email_b'));

ROLLBACK;
