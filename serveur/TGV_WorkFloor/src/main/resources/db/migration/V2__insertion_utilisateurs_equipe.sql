-- V2__insertion_utilisateurs_equipe.sql
INSERT INTO UTILISATEUR (login, mot_de_passe, nom, prenom, role) VALUES
    ('tderouville', '$2a$10$<hash-bcrypt>', 'de Rouville', 'Théophane', 'OPERATEUR'),
    ('jbompa',      '$2a$10$<hash-bcrypt>', 'Bompa',       'Julien',    'OPERATEUR'),
    ('tkilling',    '$2a$10$<hash-bcrypt>', 'Killing',     'Tom',       'OPERATEUR'),
    ('bbarre',    '$2a$10$<hash-bcrypt>', 'Barre',     'Baptiste',       'OPERATEUR'),
    ('cdavid',    '$2a$10$<hash-bcrypt>', 'David',     'Corentin',       'OPERATEUR');