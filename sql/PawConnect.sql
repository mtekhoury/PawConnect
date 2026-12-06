-- PawConnect | COE 418 | MySQL 8.0.16+
-- Run on a fresh schema. No destructive DROP DATABASE is included.
-- Chapter 6: DDL, domains, entity and referential integrity.
CREATE DATABASE pawconnect;
USE pawconnect;
CREATE TABLE ADOPTER (
 adopter_ID INT, first_Name VARCHAR(80) NOT NULL, last_Name VARCHAR(80) NOT NULL,
 phone VARCHAR(30), email VARCHAR(254) NOT NULL, address VARCHAR(255),
 housing_type VARCHAR(40), has_pets INT NOT NULL DEFAULT 0,
 PRIMARY KEY (adopter_ID), CHECK (has_pets IN (0,1))
);
CREATE TABLE ANIMAL (
 animal_ID INT, name VARCHAR(80) NOT NULL, species VARCHAR(40) NOT NULL,
 breed VARCHAR(80), sex VARCHAR(20), date_of_birth DATE, estimated_age INT,
 color VARCHAR(80), arrival_date DATE NOT NULL, rescue_location VARCHAR(160),
 adoption_status VARCHAR(20) NOT NULL DEFAULT 'Available',
 good_with_dogs INT, good_with_cats INT,
 PRIMARY KEY (animal_ID), CHECK (estimated_age >= 0),
 CHECK (date_of_birth <= arrival_date),
 CHECK (adoption_status IN ('Available','On Hold','Adopted')),
 CHECK (good_with_dogs IN (0,1)), CHECK (good_with_cats IN (0,1))
);
-- estimated_age is age in months at arrival; NULL means unknown.
CREATE TABLE VOLUNTEER (
 volunteer_ID INT, first_Name VARCHAR(80) NOT NULL, last_Name VARCHAR(80) NOT NULL,
 phone VARCHAR(30), email VARCHAR(254) NOT NULL, join_date DATE NOT NULL,
 availability VARCHAR(160), PRIMARY KEY (volunteer_ID)
);
CREATE TABLE VOLUNTEER_ACTIVITY (
 activity_ID INT, activity_name VARCHAR(100) NOT NULL, activity_date DATE NOT NULL,
 activity_type VARCHAR(60) NOT NULL, PRIMARY KEY (activity_ID)
);
CREATE TABLE ADOPTION_APPLICATION (
 application_ID INT, adopter_ID INT NOT NULL, animal_ID INT NOT NULL,
 application_date DATE NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'Submitted',
 comments VARCHAR(500), adoption_date DATE, adoption_fee DECIMAL(8,2),
 return_date DATE, return_reason VARCHAR(500), PRIMARY KEY (application_ID),
 FOREIGN KEY (adopter_ID) REFERENCES ADOPTER(adopter_ID) ON DELETE NO ACTION,
 FOREIGN KEY (animal_ID) REFERENCES ANIMAL(animal_ID) ON DELETE NO ACTION,
 CHECK (status IN ('Submitted','Under Review','Approved','Declined','Withdrawn')),
 CHECK (adoption_date IS NULL OR (status='Approved' AND adoption_date>=application_date)),
 CHECK (adoption_fee IS NULL OR (adoption_date IS NOT NULL AND adoption_fee>=0)),
 CHECK (return_date IS NULL OR (adoption_date IS NOT NULL AND return_date>=adoption_date)),
 CHECK (return_reason IS NULL OR return_date IS NOT NULL)
);
CREATE TABLE MEDICAL_RECORD (
 record_ID INT, animal_ID INT NOT NULL, record_date DATE NOT NULL,
 record_type VARCHAR(60) NOT NULL, diagnosis VARCHAR(255), treatment VARCHAR(255), notes VARCHAR(500),
 PRIMARY KEY (record_ID), FOREIGN KEY (animal_ID) REFERENCES ANIMAL(animal_ID) ON DELETE NO ACTION
);
CREATE TABLE VACCINATION (
 vaccination_ID INT, animal_ID INT NOT NULL, volunteer_ID INT,
 vaccine_name VARCHAR(100) NOT NULL, date_given DATE NOT NULL, next_due_date DATE,
 PRIMARY KEY (vaccination_ID), FOREIGN KEY (animal_ID) REFERENCES ANIMAL(animal_ID) ON DELETE NO ACTION,
 FOREIGN KEY (volunteer_ID) REFERENCES VOLUNTEER(volunteer_ID) ON DELETE SET NULL,
 CHECK (next_due_date>=date_given)
);
CREATE TABLE VOLUNTEER_ASSIGNMENT (
 volunteer_ID INT, activity_ID INT, hours_worked DECIMAL(5,2) NOT NULL,
 PRIMARY KEY (volunteer_ID,activity_ID),
 FOREIGN KEY (volunteer_ID) REFERENCES VOLUNTEER(volunteer_ID) ON DELETE NO ACTION,
 FOREIGN KEY (activity_ID) REFERENCES VOLUNTEER_ACTIVITY(activity_ID) ON DELETE NO ACTION,
 CHECK (hours_worked>=0)
);
CREATE TABLE MEET_AND_GREET (
 meeting_ID INT, adopter_ID INT NOT NULL, animal_ID INT NOT NULL,
 scheduled_at DATETIME NOT NULL, meeting_type VARCHAR(60) NOT NULL, outcome VARCHAR(500),
 PRIMARY KEY (meeting_ID), FOREIGN KEY (adopter_ID) REFERENCES ADOPTER(adopter_ID) ON DELETE NO ACTION,
 FOREIGN KEY (animal_ID) REFERENCES ANIMAL(animal_ID) ON DELETE NO ACTION
);
CREATE TABLE BONDED_PAIR (
 pair_ID INT, animal_1_ID INT NOT NULL, animal_2_ID INT NOT NULL, bond_notes VARCHAR(500),
 PRIMARY KEY (pair_ID), UNIQUE (animal_1_ID), UNIQUE (animal_2_ID),
 FOREIGN KEY (animal_1_ID) REFERENCES ANIMAL(animal_ID),
 FOREIGN KEY (animal_2_ID) REFERENCES ANIMAL(animal_ID), CHECK (animal_1_ID<animal_2_ID)
);
CREATE TABLE ADOPTION_ALERT (
 alert_ID INT, adopter_ID INT NOT NULL, preferred_species VARCHAR(40), preferred_age_group VARCHAR(20),
 requires_dog_friendly INT NOT NULL DEFAULT 0, requires_cat_friendly INT NOT NULL DEFAULT 0,
 is_active INT NOT NULL DEFAULT 1, PRIMARY KEY (alert_ID),
 FOREIGN KEY (adopter_ID) REFERENCES ADOPTER(adopter_ID) ON DELETE CASCADE,
 CHECK (preferred_age_group IN ('Young','Adult','Senior')),
 CHECK (requires_dog_friendly IN (0,1)), CHECK (requires_cat_friendly IN (0,1)), CHECK (is_active IN (0,1))
);
-- Chapter 5: fictional sample data; IDs explicitly assigned to match lecture syntax.
START TRANSACTION;
INSERT INTO ADOPTER VALUES
(1,'Maya','Haddad','555-0101','maya@example.com','Beirut','Apartment',1),
(2,'Karim','Nassar','555-0102','karim@example.com','Jounieh','House',0),
(3,'Lina','Saad','555-0103','lina@example.com','Byblos','Apartment',1),
(4,'Rami','Khoury','555-0104','rami@example.com','Beirut','House',0),
(5,'Sara','Salem',NULL,'sara@example.com','Byblos','House',0),
(6,'Omar','Ali',NULL,'omar@example.com','Beirut','Apartment',1);
INSERT INTO ANIMAL VALUES
(1,'Cedar','Dog','Mixed','Male',NULL,30,'Tan','2026-08-21','Beirut','Adopted',1,NULL),
(2,'Olive','Cat','Domestic Shorthair','Female','2023-05-12',NULL,'Gray','2026-09-02','Byblos','Available',1,1),
(3,'Fig','Cat','Domestic Shorthair','Male','2023-05-12',NULL,'Black','2026-09-02','Byblos','Available',1,1),
(4,'Pepper','Dog','Mixed','Female',NULL,9,'White','2026-10-18','Jounieh','Available',1,0),
(5,'Clover','Rabbit','Mixed','Female',NULL,5,'White','2026-11-01','Beirut','Available',0,NULL),
(6,'Hazel','Rabbit','Mixed','Male',NULL,5,'Brown','2026-11-01','Beirut','Available',0,NULL),
(7,'Sunny','Bird','Canary','Male',NULL,18,'Yellow','2026-10-01','Byblos','Adopted',NULL,NULL),
(8,'Rocky','Dog','Mixed','Male',NULL,110,'Brown','2026-09-01','Beirut','On Hold',0,0),
(9,'Pearl','Cat','Mixed','Female',NULL,100,'White','2026-11-01','Jounieh','Available',0,1),
(10,'Sky','Bird','Budgie','Female',NULL,NULL,'Blue','2026-11-10','Beirut','Available',NULL,NULL);
INSERT INTO VOLUNTEER VALUES
(1,'Nour','Saleh','555-0105','nour@example.com','2026-08-15','Saturday'),
(2,'Sami','Mezher','555-0106','sami@example.com','2026-09-01','Evenings'),
(3,'Dana','Hanna',NULL,'dana@example.com','2026-10-01','Weekends'),
(4,'Jad','Azar',NULL,'jad@example.com','2026-11-01','Monday');
INSERT INTO VOLUNTEER_ACTIVITY VALUES (1,'Adoption open day','2026-10-24','Event'),(2,'Evening care','2026-11-03','Care'),(3,'Fundraiser','2026-11-15','Event'),(4,'Shelter cleaning','2026-11-20','Care');
INSERT INTO ADOPTION_APPLICATION VALUES
(1,1,1,'2026-08-25','Declined','Housing permission unavailable',NULL,NULL,NULL,NULL),
(2,2,1,'2026-09-02','Approved',NULL,'2026-09-06',40,'2026-09-28','Relocation'),
(3,3,1,'2026-10-02','Approved',NULL,'2026-10-12',40,NULL,NULL),
(4,4,4,'2026-11-05','Submitted','Requested meeting',NULL,NULL,NULL,NULL),
(5,5,7,'2026-10-05','Approved',NULL,'2026-10-10',15,NULL,NULL),
(6,6,8,'2026-11-06','Under Review',NULL,NULL,NULL,NULL,NULL),
(7,2,9,'2026-11-08','Withdrawn',NULL,NULL,NULL,NULL,NULL),
(8,1,2,'2026-11-09','Submitted',NULL,NULL,NULL,NULL,NULL),
(9,1,3,'2026-11-09','Submitted',NULL,NULL,NULL,NULL,NULL);
INSERT INTO MEDICAL_RECORD VALUES
(1,1,'2026-08-22','Intake Exam','Skin irritation','Prescribed care','Recheck completed'),
(2,2,'2026-09-03','Intake Exam',NULL,NULL,'Routine exam'),
(3,4,'2026-10-19','Checkup',NULL,NULL,'Routine exam'),
(4,8,'2026-09-02','Checkup',NULL,NULL,'Follow-up planned'),
(5,5,'2026-11-02','Intake Exam',NULL,NULL,NULL);
INSERT INTO VACCINATION VALUES (1,1,1,'Rabies','2026-08-23','2027-08-23'),(2,2,NULL,'FVRCP','2026-09-04','2027-09-04'),(3,3,NULL,'FVRCP','2026-09-04','2027-09-04'),(4,4,2,'Rabies','2026-10-20','2027-10-20');
INSERT INTO VOLUNTEER_ASSIGNMENT VALUES (1,1,4),(2,1,2.5),(2,2,1.5),(1,3,3),(3,3,5),(3,4,2);
INSERT INTO MEET_AND_GREET VALUES (1,3,1,'2026-10-08 15:00:00','Introduction','Completed'),(2,4,4,'2026-12-12 11:00:00','Shelter visit',NULL),(3,1,2,'2026-12-13 10:00:00','Shelter visit',NULL),(4,1,3,'2026-12-13 10:00:00','Shelter visit',NULL);
INSERT INTO BONDED_PAIR VALUES (1,2,3,'Siblings; place together'),(2,5,6,'Bonded companions');
INSERT INTO ADOPTION_ALERT VALUES (1,1,'Cat','Adult',1,0,1),(2,4,'Dog','Young',1,0,0),(3,5,'Rabbit','Young',0,0,1),(4,6,NULL,NULL,0,1,1),(5,2,'Bird',NULL,0,0,1);
COMMIT;
-- Chapter 6: horizontal, vertical, joined and grouped views.
CREATE VIEW ACTIVE_ADOPTIONS AS SELECT * FROM ADOPTION_APPLICATION WHERE adoption_date IS NOT NULL AND return_date IS NULL;
CREATE VIEW AVAILABLE_ANIMALS AS SELECT * FROM ANIMAL WHERE adoption_status='Available' AND animal_ID NOT IN (SELECT animal_ID FROM ACTIVE_ADOPTIONS);
CREATE VIEW AVAILABLE_CATS AS SELECT * FROM ANIMAL WHERE species='Cat' AND adoption_status='Available' WITH CHECK OPTION;
CREATE VIEW ANIMAL_PUBLIC_INFO AS SELECT animal_ID,name,species,breed,color,adoption_status FROM ANIMAL;
CREATE VIEW ADOPTION_HISTORY AS SELECT P.application_ID,A.name,D.first_Name,D.last_Name,P.adoption_date,P.adoption_fee,P.return_date FROM ANIMAL A, ADOPTER D, ADOPTION_APPLICATION P WHERE A.animal_ID=P.animal_ID AND D.adopter_ID=P.adopter_ID AND P.adoption_date IS NOT NULL;
CREATE VIEW VOLUNTEER_HOURS AS SELECT volunteer_ID,SUM(hours_worked) AS total_hours FROM VOLUNTEER_ASSIGNMENT GROUP BY volunteer_ID;
-- Chapter 5: selection, projection, predicates, sorting, grouping and joins.
SELECT name,species FROM ANIMAL WHERE adoption_status='Available' ORDER BY animal_ID;
SELECT * FROM ANIMAL WHERE species='Cat' AND good_with_dogs=1 AND adoption_status='Available';
SELECT * FROM ANIMAL WHERE species='Cat' OR adoption_status='Adopted';
SELECT DISTINCT species FROM ANIMAL;
SELECT * FROM ANIMAL WHERE name LIKE 'O%';
SELECT * FROM ADOPTION_APPLICATION WHERE application_date BETWEEN '2026-10-01' AND '2026-11-30';
SELECT * FROM ANIMAL WHERE species IN ('Cat','Dog');
SELECT * FROM ANIMAL WHERE date_of_birth IS NULL;
SELECT species,COUNT(*) AS total FROM ANIMAL GROUP BY species ORDER BY species;
SELECT SUM(adoption_fee) AS total_fees, AVG(adoption_fee) AS average_fee, MIN(adoption_fee) AS minimum_fee, MAX(adoption_fee) AS maximum_fee FROM ADOPTION_APPLICATION;
SELECT V.volunteer_ID,V.first_Name,V.last_Name,SUM(S.hours_worked) AS total_hours FROM VOLUNTEER V,VOLUNTEER_ASSIGNMENT S WHERE V.volunteer_ID=S.volunteer_ID GROUP BY V.volunteer_ID,V.first_Name,V.last_Name HAVING SUM(S.hours_worked)>=4;
SELECT * FROM ADOPTION_APPLICATION WHERE adoption_fee >= (SELECT AVG(adoption_fee) FROM ADOPTION_APPLICATION);
SELECT * FROM ANIMAL WHERE animal_ID NOT IN (SELECT animal_ID FROM ADOPTION_APPLICATION);
SELECT * FROM VOLUNTEER_ASSIGNMENT WHERE hours_worked >= ALL (SELECT hours_worked FROM VOLUNTEER_ASSIGNMENT);
SELECT * FROM VOLUNTEER_ASSIGNMENT WHERE hours_worked > ANY (SELECT hours_worked FROM VOLUNTEER_ASSIGNMENT);
SELECT activity_ID,activity_name,volunteer_ID,hours_worked FROM VOLUNTEER_ACTIVITY NATURAL JOIN VOLUNTEER_ASSIGNMENT;
SELECT A.animal_ID,A.name,M.record_type,M.diagnosis FROM ANIMAL A LEFT OUTER JOIN MEDICAL_RECORD M ON A.animal_ID=M.animal_ID;
SELECT first_Name,last_Name,email FROM ADOPTER UNION SELECT first_Name,last_Name,email FROM VOLUNTEER;
SELECT B.pair_ID,A1.name AS first_animal,A2.name AS second_animal,B.bond_notes FROM BONDED_PAIR B,ANIMAL A1,ANIMAL A2 WHERE B.animal_1_ID=A1.animal_ID AND B.animal_2_ID=A2.animal_ID;
SELECT M.scheduled_at,A.name,D.first_Name,D.last_Name,M.meeting_type,M.outcome FROM MEET_AND_GREET M,ANIMAL A,ADOPTER D WHERE M.animal_ID=A.animal_ID AND M.adopter_ID=D.adopter_ID ORDER BY M.scheduled_at;
SELECT A.name,V.vaccine_name,V.next_due_date FROM ANIMAL A,VACCINATION V WHERE A.animal_ID=V.animal_ID AND V.next_due_date BETWEEN '2026-12-06' AND '2027-12-06';
SELECT * FROM ADOPTION_HISTORY ORDER BY adoption_date;
SELECT * FROM ACTIVE_ADOPTIONS;
SELECT * FROM ADOPTION_HISTORY WHERE return_date IS NOT NULL;
-- Alert matching: age calculated by Java from DOB or estimated age at arrival.
-- This query retrieves candidates matching all non-age preferences.
SELECT L.alert_ID,L.adopter_ID,A.animal_ID,A.name,L.preferred_age_group,A.date_of_birth,A.estimated_age,A.arrival_date
FROM ADOPTION_ALERT L,AVAILABLE_ANIMALS A
WHERE L.is_active=1 AND (L.preferred_species IS NULL OR L.preferred_species=A.species)
AND (L.requires_dog_friendly=0 OR A.good_with_dogs=1)
AND (L.requires_cat_friendly=0 OR A.good_with_cats=1)
ORDER BY L.alert_ID,A.animal_ID;
-- Chapter 5: INSERT, UPDATE, DELETE, ROLLBACK (repeatable demonstration).
START TRANSACTION;
INSERT INTO VOLUNTEER_ASSIGNMENT VALUES (1,2,1.50);
SELECT * FROM VOLUNTEER_ASSIGNMENT WHERE volunteer_ID=1 AND activity_ID=2;
UPDATE VOLUNTEER_ASSIGNMENT SET hours_worked=2.25 WHERE volunteer_ID=1 AND activity_ID=2;
SELECT * FROM VOLUNTEER_ASSIGNMENT WHERE volunteer_ID=1 AND activity_ID=2;
DELETE FROM VOLUNTEER_ASSIGNMENT WHERE volunteer_ID=1 AND activity_ID=2;
ROLLBACK;
-- Adoption demonstration, single-user only. Check availability and active adoption first.
START TRANSACTION;
SELECT * FROM AVAILABLE_ANIMALS WHERE animal_ID=4;
SELECT * FROM ACTIVE_ADOPTIONS WHERE animal_ID=4;
UPDATE ADOPTION_APPLICATION SET status='Approved',adoption_date='2026-12-06',adoption_fee=50 WHERE application_ID=4 AND status='Submitted';
UPDATE ANIMAL SET adoption_status='Adopted' WHERE animal_ID=4;
SELECT * FROM ACTIVE_ADOPTIONS WHERE animal_ID=4;
ROLLBACK;
-- Return demonstration (Cedar); rollback preserves sample data.
START TRANSACTION;
UPDATE ADOPTION_APPLICATION SET return_date='2026-12-06',return_reason='Adopter relocation' WHERE application_ID=3 AND return_date IS NULL;
UPDATE ANIMAL SET adoption_status='Available' WHERE animal_ID=1;
SELECT * FROM AVAILABLE_ANIMALS WHERE animal_ID=1;
ROLLBACK;
-- Integrity audits: each should return zero rows.
SELECT animal_ID,COUNT(*) AS active_count FROM ACTIVE_ADOPTIONS GROUP BY animal_ID HAVING COUNT(*)>1;
SELECT B1.pair_ID,B2.pair_ID FROM BONDED_PAIR B1,BONDED_PAIR B2 WHERE B1.pair_ID<B2.pair_ID AND (B1.animal_1_ID=B2.animal_1_ID OR B1.animal_1_ID=B2.animal_2_ID OR B1.animal_2_ID=B2.animal_1_ID OR B1.animal_2_ID=B2.animal_2_ID);
SELECT animal_ID FROM ANIMAL WHERE (adoption_status='Adopted' AND animal_ID NOT IN (SELECT animal_ID FROM ACTIVE_ADOPTIONS)) OR (adoption_status<>'Adopted' AND animal_ID IN (SELECT animal_ID FROM ACTIVE_ADOPTIONS));
-- Chapter 6: optional access control; execute separately as administrator after creating account.
-- GRANT SELECT ON pawconnect.ANIMAL_PUBLIC_INFO TO 'paw_reader'@'localhost';
-- REVOKE SELECT ON pawconnect.ANIMAL_PUBLIC_INFO FROM 'paw_reader'@'localhost';
-- Negative tests: run individually; each must fail. Do not uncomment in batch.
-- INSERT INTO VOLUNTEER_ASSIGNMENT VALUES (1,1,3); -- duplicate PK
-- INSERT INTO VOLUNTEER_ASSIGNMENT VALUES (999,1,3); -- invalid FK
-- INSERT INTO VOLUNTEER_ASSIGNMENT VALUES (1,2,-1); -- CHECK
-- INSERT INTO BONDED_PAIR VALUES (3,4,4,'Invalid'); -- CHECK
-- UPDATE AVAILABLE_CATS SET adoption_status='Adopted' WHERE animal_ID=2; -- WITH CHECK OPTION
-- DELETE FROM ANIMAL WHERE animal_ID=1; -- referenced animal
