-- User-approved TUNIT-owned initial tags, 2026-12-07.
-- Stable IDs across fresh environments; preserve existing IDs, active flags and preferences.
-- No inferred artist_genres / track_genres relationships.
INSERT INTO taste_tags (id, name, type, is_active) VALUES
    ('2212b51a-6d13-507a-abda-9dce6f31d65c', 'Indie', 'GENRE', TRUE),
    ('00f5ea09-faf4-5cdf-b23e-772dac513f06', 'R&B', 'GENRE', TRUE),
    ('8e99a646-c624-538b-9127-7d65b20b8845', 'Pop', 'GENRE', TRUE),
    ('78955992-66c6-5ce6-ae19-2be6d916c57f', 'Rock', 'GENRE', TRUE),
    ('98034650-6508-528c-8eac-c6f0d3986a31', 'Jazz', 'GENRE', TRUE),
    ('1fed724e-53be-537f-ad7d-357290cba618', 'Hip-hop', 'GENRE', TRUE),
    ('cc6c24a6-eb67-555a-a032-1b9b5795807e', 'Electronic', 'GENRE', TRUE),
    ('4941f3bd-67e0-54d0-9284-61673302da97', 'Soul', 'GENRE', TRUE),
    ('e6e231ec-c5ed-5a61-af5f-c522c9a33e58', '몽환적인', 'MOOD', TRUE),
    ('85596e2e-44fb-50ec-9aa0-ddbee8f11d1e', '그루비한', 'MOOD', TRUE),
    ('aa5b5388-13ed-53f7-8a62-ca8dbe99b68d', '따뜻한', 'MOOD', TRUE),
    ('bbc0972f-53da-5150-803a-41355146cf91', '차분한', 'MOOD', TRUE),
    ('d38ff7b3-24da-5d06-9dc2-7b9fcb35bf9d', '에너지 넘치는', 'MOOD', TRUE),
    ('cf5aa6a7-c496-5324-9f55-e2509ac35291', '쓸쓸한', 'MOOD', TRUE),
    ('f37f4b64-9213-5a09-954e-101c737040b4', '청량한', 'MOOD', TRUE),
    ('0537048d-be6c-5038-aa17-db7be4141359', '로맨틱한', 'MOOD', TRUE)
ON CONFLICT (type, name) DO NOTHING;
