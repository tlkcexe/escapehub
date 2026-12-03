CREATE UNIQUE INDEX uk_active_session_per_team_mission
    ON mission_sessions (team_id, mission_id)
    WHERE status = 'IN_PROGRESS';