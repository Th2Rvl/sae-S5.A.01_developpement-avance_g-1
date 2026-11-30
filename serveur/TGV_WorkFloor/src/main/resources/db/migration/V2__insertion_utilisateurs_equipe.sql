-- V2__insertion_utilisateurs_equipe.sql
INSERT INTO UTILISATEUR (login, mot_de_passe, nom, prenom, role) VALUES
    ('tderouville', '$2a$10$jHrQgv4r/OIQn.o0pQB.zexNVRjLA2Wf85VpXcrN6Nc05ODY1aQha', 'de Rouville', 'Théophane', 'OPERATEUR'),
    ('jbompa',      '$2a$10$2CEaoGN.iJPEuN/4JruE.egRupEYt02gPMo8Kkr3frCaqlfjSAhEy', 'Bompa',       'Julien',    'OPERATEUR'),
    ('tkilling',    '$2a$10$GSbGXXlwtJGcrWX4BzY7GuC6v7jvFmTC1lzSzX/1GhnfHjHDjAnkG', 'Killing',     'Tom',       'OPERATEUR'),
    ('bbarre',    '$2a$10$1YBcIPn2Dp.hoBgZ4efh9uET.sVq.dUto1NAMB6urk6C6B8nCv7d2', 'Barre',     'Baptiste',       'OPERATEUR'),
    ('cdavid',    '$2a$10$ynwsUDnBtoyWd35eSSez7.NmFfxpD4BvUsuChbvCNBKc9jBsmEejm', 'David',     'Corentin',       'OPERATEUR');