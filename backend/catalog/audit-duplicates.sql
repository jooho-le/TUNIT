-- Read-only preflight. Review duplicate groups manually; never delete preferences/catalog here.
SELECT 'artists' AS catalog_table, source, external_id, count(*) AS copies
FROM artists WHERE external_id IS NOT NULL GROUP BY source, external_id HAVING count(*) > 1
UNION ALL
SELECT 'tracks' AS catalog_table, source, external_id, count(*) AS copies
FROM tracks WHERE external_id IS NOT NULL GROUP BY source, external_id HAVING count(*) > 1;
