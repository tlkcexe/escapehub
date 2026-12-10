INSERT INTO missions (title, description, created_at)
SELECT
    'Το μυστήριο της Villa Diodati',
    'Μια αποστολή μυστηρίου που διαδραματίζεται το 1816 στη Villa Diodati, κοντά στη Γενεύη.',
    NOW()
    WHERE NOT EXISTS (
    SELECT 1 FROM missions
    WHERE title = 'Το μυστήριο της Villa Diodati'
);

INSERT INTO routes (mission_id, title, description)
SELECT m.id, r.title, r.description
FROM missions m
         CROSS JOIN (
    VALUES
        ('Η επιστολή',
         'Οι παίκτες εξετάζουν μια παλιά επιστολή με αναφορές στη συνάντηση λογοτεχνών το 1816.'),
        ('Το πορτρέτο',
         'Οι παίκτες εξετάζουν ένα πορτρέτο και αναζητούν στοιχεία για την ταυτότητα της Mary Shelley.'),
        ('Το βιβλίο',
         'Οι παίκτες ανακαλύπτουν το βιβλίο Frankenstein και ερευνούν τον συγγραφέα και το έτος πρώτης έκδοσης.')
) AS r(title, description)
WHERE m.title = 'Το μυστήριο της Villa Diodati'
  AND NOT EXISTS (
    SELECT 1 FROM routes existing
    WHERE existing.mission_id = m.id
      AND existing.title = r.title
);

INSERT INTO stages
(mission_id, route_id, is_final, title, description)
SELECT m.id, r.id, FALSE, s.title, s.description
FROM missions m
         JOIN routes r ON r.mission_id = m.id
         JOIN (
    VALUES
        ('Η επιστολή',
         'Η μυστηριώδης συνάντηση',
         'Μια επιστολή αναφέρεται σε μια συνάντηση λογοτεχνών το 1816.'),
        ('Το πορτρέτο',
         'Η ταυτότητα του προσώπου',
         'Οι παίκτες εξετάζουν ένα πορτρέτο και αναζητούν την ταυτότητα του προσώπου.'),
        ('Το βιβλίο',
         'Η πρώτη έκδοση',
         'Οι παίκτες ερευνούν το βιβλίο Frankenstein και την ιστορία της έκδοσής του.')
) AS s(route_title, title, description)
              ON r.title = s.route_title
WHERE m.title = 'Το μυστήριο της Villa Diodati'
  AND NOT EXISTS (
    SELECT 1 FROM stages existing
    WHERE existing.route_id = r.id
      AND existing.title = s.title
);

INSERT INTO stages
(mission_id, route_id, is_final, title, description)
SELECT
    m.id,
    NULL,
    TRUE,
    'Η σύνδεση των τριών αντικειμένων',
    'Οι παίκτες συνδυάζουν τα στοιχεία της επιστολής, του πορτρέτου και του βιβλίου.'
FROM missions m
WHERE m.title = 'Το μυστήριο της Villa Diodati'
  AND NOT EXISTS (
    SELECT 1 FROM stages s
    WHERE s.mission_id = m.id
      AND s.is_final = TRUE
);