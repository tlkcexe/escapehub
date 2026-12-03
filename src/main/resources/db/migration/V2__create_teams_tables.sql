CREATE TABLE teams (
                       id BIGSERIAL PRIMARY KEY,
                       name VARCHAR(100) NOT NULL UNIQUE,
                       invite_code VARCHAR(16) NOT NULL UNIQUE,
                       created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE team_memberships (
                                  user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                                  team_id BIGINT NOT NULL REFERENCES teams(id) ON DELETE CASCADE,
                                  role VARCHAR(20) NOT NULL,
                                  joined_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                                  PRIMARY KEY (user_id, team_id)
);

CREATE INDEX idx_team_memberships_team_id ON team_memberships(team_id);