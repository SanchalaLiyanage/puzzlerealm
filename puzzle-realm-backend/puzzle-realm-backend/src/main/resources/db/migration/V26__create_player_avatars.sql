-- Profile pictures. The image bytes live in their own table so that loading a profile, the leaderboard or any
-- other player query never drags up to 2 MiB of binary data along; a profile only carries the cheap
-- avatar_updated_at marker (NULL = no uploaded picture, fall back to the built-in avatar_key avatar).
CREATE TABLE player_avatars (
    player_id UUID PRIMARY KEY REFERENCES player_profiles(id) ON DELETE CASCADE,
    content_type VARCHAR(32) NOT NULL CHECK (content_type IN ('image/jpeg','image/png','image/webp')),
    size_bytes INTEGER NOT NULL CHECK (size_bytes > 0 AND size_bytes <= 2097152),
    sha256 VARCHAR(64) NOT NULL,
    data BYTEA NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

ALTER TABLE player_profiles ADD COLUMN avatar_updated_at TIMESTAMP WITH TIME ZONE;
