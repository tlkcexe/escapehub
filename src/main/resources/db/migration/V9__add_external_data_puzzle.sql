DO $$
DECLARE
mid BIGINT;
    rid BIGINT;
    sid BIGINT;
    pid BIGINT;
    snapid BIGINT;
BEGIN
INSERT INTO missions (title, description, created_at)
VALUES (
           'Το μυστήριο της Villa Diodati',
           'Αποστολή μυστηρίου του 1816',
           CURRENT_TIMESTAMP
       )
    RETURNING id INTO mid;

INSERT INTO routes (mission_id, title, description)
VALUES (
           mid,
           'Το πορτρέτο',
           'Αναζήτηση ιστορικού προσώπου'
       )
    RETURNING id INTO rid;

INSERT INTO stages (mission_id, route_id, title, description)
VALUES (
           mid,
           rid,
           'Η ταυτότητα του προσώπου',
           'Αναγνώριση του πορτρέτου'
       )
    RETURNING id INTO sid;

INSERT INTO puzzles (stage_id, title, question, type, configuration)
VALUES (
           sid,
           'Το πορτρέτο',
           'Ποιο ιστορικό πρόσωπο απεικονίζει το πορτρέτο;',
           'EXTERNAL_DATA',
           '{"entityId":"Q47152","clue":"Η συγγραφέας του Frankenstein"}'::jsonb
       )
    RETURNING id INTO pid;

INSERT INTO data_snapshot
(puzzle_id, source, source_reference, payload)
VALUES (
           pid,
           'WIKIDATA',
           'getEntity|Q47152',
           '{"entities":{"Q47152":{"labels":{"en":{"language":"en","value":"Mary Shelley"}}}}}'::jsonb
       )
    RETURNING id INTO snapid;

UPDATE puzzles
SET configuration = configuration ||
                    jsonb_build_object('snapshotId', snapid)
WHERE id = pid;
END $$;