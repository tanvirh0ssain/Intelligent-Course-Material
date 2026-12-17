-- Day 6 Change Request migration
-- Use this script only for a database created before the change request,
-- i.e. before documents had tags and download_count.
-- Fresh installs already get these columns from database/init.sql.
USE course_qa;

ALTER TABLE documents
  ADD COLUMN tags VARCHAR(255) NULL AFTER description,
  ADD COLUMN download_count INT NOT NULL DEFAULT 0 AFTER chunk_count;

UPDATE documents SET tags = 'operating systems,processes,threads,scheduling', download_count = 42 WHERE id = 1;
UPDATE documents SET tags = 'discrete math,sets,logic', download_count = 27 WHERE id = 2;
UPDATE documents SET tags = 'academic writing,citation,thesis', download_count = 18 WHERE id = 3;
UPDATE documents SET tags = 'data structures,complexity,hashing', download_count = 35 WHERE id = 4;
