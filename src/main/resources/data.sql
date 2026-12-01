INSERT INTO training_type (id, training_type)
SELECT 0, 'UNKNOWN' WHERE NOT EXISTS (SELECT 1 FROM training_type WHERE id = 0);
INSERT INTO training_type (id, training_type)
SELECT 1, 'FITNESS' WHERE NOT EXISTS (SELECT 1 FROM training_type WHERE id = 1);
INSERT INTO training_type (id, training_type)
SELECT 2, 'YOGA' WHERE NOT EXISTS (SELECT 1 FROM training_type WHERE id = 2);
INSERT INTO training_type (id, training_type)
SELECT 3, 'RESISTANCE' WHERE NOT EXISTS (SELECT 1 FROM training_type WHERE id = 3);
INSERT INTO training_type (id, training_type)
SELECT 4, 'ZUMBA' WHERE NOT EXISTS (SELECT 1 FROM training_type WHERE id = 4);
INSERT INTO training_type (id, training_type)
SELECT 5, 'STRETCHING' WHERE NOT EXISTS (SELECT 1 FROM training_type WHERE id = 5);
