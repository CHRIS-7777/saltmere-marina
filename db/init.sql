SET NAMES utf8mb4;
SET time_zone = '+00:00';
USE saltmere;
CREATE TABLE members (
  id INT PRIMARY KEY AUTO_INCREMENT, member_no VARCHAR(12) UNIQUE, email VARCHAR(120) UNIQUE NOT NULL,
  password_digest CHAR(64) NOT NULL, first_name VARCHAR(60) NOT NULL, last_name VARCHAR(60) NOT NULL,
  phone VARCHAR(30) NOT NULL DEFAULT '', town VARCHAR(60) NOT NULL DEFAULT '', role VARCHAR(16) NOT NULL DEFAULT 'member',
  status VARCHAR(12) NOT NULL DEFAULT 'active', created_at DATETIME NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE boats (
  id INT PRIMARY KEY AUTO_INCREMENT, member_id INT NOT NULL UNIQUE, name VARCHAR(60) NOT NULL, kind VARCHAR(30) NOT NULL,
  length_m DOUBLE NOT NULL, beam_m DOUBLE NOT NULL, draught_m DOUBLE NOT NULL, sail_no VARCHAR(20) NOT NULL DEFAULT '',
  insurance VARCHAR(16) NOT NULL DEFAULT 'pending', tariff VARCHAR(16) NOT NULL DEFAULT 'visitor') ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE berths (
  id INT PRIMARY KEY AUTO_INCREMENT, code VARCHAR(6) UNIQUE NOT NULL, pontoon CHAR(1) NOT NULL, slot INT NOT NULL,
  length_m DOUBLE NOT NULL, beam_m DOUBLE NOT NULL, depth_m DOUBLE NOT NULL, power VARCHAR(12) NOT NULL,
  nightly DECIMAL(8,2) NOT NULL, occupied TINYINT NOT NULL DEFAULT 0) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE bookings (
  id INT PRIMARY KEY AUTO_INCREMENT, ref VARCHAR(12) UNIQUE, member_id INT NOT NULL, berth_id INT NOT NULL, arrive DATE NOT NULL,
  depart DATE NOT NULL, total DECIMAL(9,2) NOT NULL, status VARCHAR(12) NOT NULL DEFAULT 'requested', note VARCHAR(300) NOT NULL DEFAULT '',
  created_at DATETIME NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE messages (
  id INT PRIMARY KEY AUTO_INCREMENT, member_id INT NOT NULL, subject VARCHAR(140) NOT NULL, body TEXT NOT NULL,
  is_read INT NOT NULL DEFAULT 0, created_at DATETIME NOT NULL, KEY(member_id)) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE passes (
  id INT PRIMARY KEY AUTO_INCREMENT, ref VARCHAR(12) UNIQUE, member_id INT NOT NULL, guest VARCHAR(80) NOT NULL, vehicle VARCHAR(20) NOT NULL DEFAULT '',
  gate_code VARCHAR(8) NOT NULL, valid_on DATE NOT NULL, note VARCHAR(160) NOT NULL DEFAULT '', created_at DATETIME NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE crew_invites (
  id INT PRIMARY KEY AUTO_INCREMENT, member_id INT NOT NULL, name VARCHAR(80) NOT NULL, email VARCHAR(120) NOT NULL, role VARCHAR(16) NOT NULL,
  token CHAR(32) UNIQUE NOT NULL, used INT NOT NULL DEFAULT 0, created_at DATETIME NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE incidents (
  id INT PRIMARY KEY AUTO_INCREMENT, happened_at DATETIME NOT NULL, method VARCHAR(10) NOT NULL, path VARCHAR(180) NOT NULL, address VARCHAR(60) NOT NULL,
  member_no VARCHAR(12), summary VARCHAR(180) NOT NULL, detail VARCHAR(1600) NOT NULL DEFAULT '') ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE signins (
  id INT PRIMARY KEY AUTO_INCREMENT, email VARCHAR(120) NOT NULL, address VARCHAR(60) NOT NULL, agent VARCHAR(160) NOT NULL,
  ok INT NOT NULL DEFAULT 0, at DATETIME NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE enquiries (
  id INT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(80) NOT NULL, email VARCHAR(120) NOT NULL, topic VARCHAR(40) NOT NULL, message TEXT NOT NULL,
  handled INT NOT NULL DEFAULT 0, created_at DATETIME NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE events (
  id INT PRIMARY KEY AUTO_INCREMENT, title VARCHAR(100) NOT NULL, starts_on DATE NOT NULL, starts_at VARCHAR(5) NOT NULL, tag VARCHAR(20) NOT NULL,
  place VARCHAR(80) NOT NULL, body VARCHAR(500) NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE USER IF NOT EXISTS 'saltmere_app'@'%' IDENTIFIED BY 'Halyard-Cleat-7731';
GRANT SELECT, INSERT, UPDATE, DELETE ON saltmere.* TO 'saltmere_app'@'%';

INSERT INTO members VALUES (1,'SM-2101','demo.skipper@mail.example',SHA2('Dinghy#2026',256),'Tamsin','Hale','01632 960117','Ludham','member','active',NOW() - INTERVAL 859 DAY);
INSERT INTO members VALUES (2,'SM-2102','margaret.thorne@saltmere.example',SHA2('Spinnaker-Thorne-62',256),'Margaret','Thorne','01632 960124','Saltmere','master','active',NOW() - INTERVAL 818 DAY);
INSERT INTO members VALUES (3,'SM-2103','dev.rowan@saltmere.example',SHA2('sailaway1',256),'Dev','Rowan','01632 960131','Saltmere','office','active',NOW() - INTERVAL 777 DAY);
INSERT INTO members VALUES (4,'SM-2104','lobby@saltmere.example',SHA2('Foyer-Screen-3',256),'Lobby','Screen','01632 960138','Saltmere','display','active',NOW() - INTERVAL 736 DAY);
INSERT INTO members VALUES (5,'SM-2105','callum.pryce@mail.example',SHA2('sunshine1',256),'Callum','Pryce','01632 960145','Harrow Point','member','active',NOW() - INTERVAL 695 DAY);
INSERT INTO members VALUES (6,'SM-2106','ines.moreau@mail.example',SHA2('tR7!quay-Ines',256),'Ines','Moreau','01632 960152','Eastry','member','active',NOW() - INTERVAL 654 DAY);
INSERT INTO members VALUES (7,'SM-2107','gwen.abbot@mail.example',SHA2('Pelican.Row.41',256),'Gwen','Abbot','01632 960159','Saltmere','member','active',NOW() - INTERVAL 613 DAY);
INSERT INTO members VALUES (8,'SM-2108','joost.dekker@mail.example',SHA2('zeil_boot_8812',256),'Joost','Dekker','01632 960166','Vlissingen','member','active',NOW() - INTERVAL 572 DAY);
INSERT INTO members VALUES (9,'SM-2109','priya.nair@mail.example',SHA2('Monsoon-Tiller-5',256),'Priya','Nair','01632 960173','Norwich','member','active',NOW() - INTERVAL 531 DAY);
INSERT INTO members VALUES (10,'SM-2110','owen.bracken@mail.example',SHA2('B0wsprit&Oats',256),'Owen','Bracken','01632 960180','Wells','member','active',NOW() - INTERVAL 490 DAY);
INSERT INTO members VALUES (11,'SM-2111','hattie.lowe@mail.example',SHA2('curlew-lane-19',256),'Hattie','Lowe','01632 960187','Saltmere','member','active',NOW() - INTERVAL 449 DAY);
INSERT INTO members VALUES (12,'SM-2112','samir.aziz@mail.example',SHA2('Kestrel_Drift_77',256),'Samir','Aziz','01632 960194','Cambridge','member','active',NOW() - INTERVAL 408 DAY);
INSERT INTO members VALUES (13,'SM-2113','ruth.calder@mail.example',SHA2('Marram!grass3',256),'Ruth','Calder','01632 960201','Eastry','member','active',NOW() - INTERVAL 367 DAY);
INSERT INTO members VALUES (14,'SM-2114','nils.berg@mail.example',SHA2('fjord.Lykke.90',256),'Nils','Berg','01632 960208','Bergen','member','suspended',NOW() - INTERVAL 326 DAY);
INSERT INTO members VALUES (15,'SM-2115','bea.winslow@saltmere.example',SHA2('Tarpaulin/West/8',256),'Bea','Winslow','01632 960215','Saltmere','office','active',NOW() - INTERVAL 285 DAY);
INSERT INTO boats (member_id,name,kind,length_m,beam_m,draught_m,sail_no,insurance,tariff) VALUES (1,'Marsh Harrier','Sailing yacht',9.4,3.1,1.5,'GBR 4417','pending','visitor');
INSERT INTO boats (member_id,name,kind,length_m,beam_m,draught_m,sail_no,insurance,tariff) VALUES (5,'Second Wind','Sailing yacht',8.2,2.8,1.2,'GBR 2206','verified','resident');
INSERT INTO boats (member_id,name,kind,length_m,beam_m,draught_m,sail_no,insurance,tariff) VALUES (6,'Petit Large','Sailing yacht',11.6,3.8,1.9,'FRA 38110','verified','visitor');
INSERT INTO boats (member_id,name,kind,length_m,beam_m,draught_m,sail_no,insurance,tariff) VALUES (7,'Tern & Tide','Motor cruiser',10.1,3.5,1.0,'','verified','resident');
INSERT INTO boats (member_id,name,kind,length_m,beam_m,draught_m,sail_no,insurance,tariff) VALUES (8,'Zilvermeeuw','Dutch barge',14.8,4.3,1.1,'','verified','visitor');
INSERT INTO boats (member_id,name,kind,length_m,beam_m,draught_m,sail_no,insurance,tariff) VALUES (9,'Kittiwake','Day boat',6.3,2.3,0.7,'GBR 918','verified','resident');
INSERT INTO boats (member_id,name,kind,length_m,beam_m,draught_m,sail_no,insurance,tariff) VALUES (10,'Bracken''s Folly','Motor cruiser',12.2,4.0,1.2,'','lapsed','resident');
INSERT INTO boats (member_id,name,kind,length_m,beam_m,draught_m,sail_no,insurance,tariff) VALUES (11,'Little Auk','Day boat',5.8,2.1,0.6,'GBR 77','verified','resident');
INSERT INTO boats (member_id,name,kind,length_m,beam_m,draught_m,sail_no,insurance,tariff) VALUES (12,'Meridian Blue','Sailing yacht',10.9,3.6,1.8,'GBR 5530','verified','visitor');
INSERT INTO boats (member_id,name,kind,length_m,beam_m,draught_m,sail_no,insurance,tariff) VALUES (13,'Samphire','Sailing yacht',7.9,2.7,1.1,'GBR 1984','pending','resident');
INSERT INTO berths VALUES (1,'A01','A',1,8,3.0,1.6,'16A',24.00,0);
INSERT INTO berths VALUES (2,'A02','A',2,8,3.0,1.6,'16A',24.00,1);
INSERT INTO berths VALUES (3,'A03','A',3,8,3.0,1.6,'16A',24.00,0);
INSERT INTO berths VALUES (4,'A04','A',4,8,3.0,1.6,'16A',24.00,0);
INSERT INTO berths VALUES (5,'A05','A',5,8,3.0,1.6,'16A',24.00,0);
INSERT INTO berths VALUES (6,'A06','A',6,8,3.0,1.6,'16A',24.00,0);
INSERT INTO berths VALUES (7,'A07','A',7,8,3.0,1.6,'16A',24.00,0);
INSERT INTO berths VALUES (8,'A08','A',8,8,3.0,1.6,'16A',24.00,0);
INSERT INTO berths VALUES (9,'A09','A',9,8,3.0,1.6,'16A',24.00,1);
INSERT INTO berths VALUES (10,'A10','A',10,8,3.0,1.6,'16A',24.00,0);
INSERT INTO berths VALUES (11,'A11','A',11,8,3.0,1.6,'16A',24.00,1);
INSERT INTO berths VALUES (12,'A12','A',12,8,3.0,1.6,'16A',24.00,1);
INSERT INTO berths VALUES (13,'A13','A',13,8,3.0,1.6,'16A',24.00,1);
INSERT INTO berths VALUES (14,'A14','A',14,8,3.0,1.6,'16A',24.00,0);
INSERT INTO berths VALUES (15,'B01','B',1,10,3.6,2.0,'16A',31.00,1);
INSERT INTO berths VALUES (16,'B02','B',2,10,3.6,2.0,'16A',31.00,1);
INSERT INTO berths VALUES (17,'B03','B',3,10,3.6,2.0,'16A',31.00,0);
INSERT INTO berths VALUES (18,'B04','B',4,10,3.6,2.0,'16A',31.00,1);
INSERT INTO berths VALUES (19,'B05','B',5,10,3.6,2.0,'16A',31.00,1);
INSERT INTO berths VALUES (20,'B06','B',6,10,3.6,2.0,'16A',31.00,1);
INSERT INTO berths VALUES (21,'B07','B',7,10,3.6,2.0,'16A',31.00,0);
INSERT INTO berths VALUES (22,'B08','B',8,10,3.6,2.0,'16A',31.00,1);
INSERT INTO berths VALUES (23,'B09','B',9,10,3.6,2.0,'16A',31.00,1);
INSERT INTO berths VALUES (24,'B10','B',10,10,3.6,2.0,'16A',31.00,1);
INSERT INTO berths VALUES (25,'B11','B',11,10,3.6,2.0,'16A',31.00,1);
INSERT INTO berths VALUES (26,'B12','B',12,10,3.6,2.0,'16A',31.00,0);
INSERT INTO berths VALUES (27,'C01','C',1,13,4.4,2.6,'32A',42.00,1);
INSERT INTO berths VALUES (28,'C02','C',2,13,4.4,2.6,'32A',42.00,1);
INSERT INTO berths VALUES (29,'C03','C',3,13,4.4,2.6,'32A',42.00,0);
INSERT INTO berths VALUES (30,'C04','C',4,13,4.4,2.6,'32A',42.00,0);
INSERT INTO berths VALUES (31,'C05','C',5,13,4.4,2.6,'32A',42.00,0);
INSERT INTO berths VALUES (32,'C06','C',6,13,4.4,2.6,'32A',42.00,0);
INSERT INTO berths VALUES (33,'C07','C',7,13,4.4,2.6,'32A',42.00,0);
INSERT INTO berths VALUES (34,'C08','C',8,13,4.4,2.6,'32A',42.00,1);
INSERT INTO berths VALUES (35,'C09','C',9,13,4.4,2.6,'32A',42.00,1);
INSERT INTO berths VALUES (36,'C10','C',10,13,4.4,2.6,'32A',42.00,1);
INSERT INTO berths VALUES (37,'D01','D',1,18,5.6,3.2,'63A',68.00,0);
INSERT INTO berths VALUES (38,'D02','D',2,18,5.6,3.2,'63A',68.00,1);
INSERT INTO berths VALUES (39,'D03','D',3,18,5.6,3.2,'63A',68.00,0);
INSERT INTO berths VALUES (40,'D04','D',4,18,5.6,3.2,'63A',68.00,0);
INSERT INTO berths VALUES (41,'D05','D',5,18,5.6,3.2,'63A',68.00,1);
INSERT INTO berths VALUES (42,'D06','D',6,18,5.6,3.2,'63A',68.00,0);
INSERT INTO bookings VALUES (1,'BK-3301',1,18,CURDATE() + INTERVAL -64 DAY,CURDATE() + INTERVAL -61 DAY,93,'completed','Arriving on the evening tide.',NOW() - INTERVAL 68 DAY);
INSERT INTO bookings VALUES (2,'BK-3302',1,7,CURDATE() + INTERVAL 12 DAY,CURDATE() + INTERVAL 15 DAY,72,'confirmed','',NOW() - INTERVAL 1 DAY);
INSERT INTO bookings VALUES (3,'BK-3303',5,3,CURDATE() + INTERVAL -2 DAY,CURDATE() + INTERVAL 5 DAY,126,'confirmed','',NOW() - INTERVAL 6 DAY);
INSERT INTO bookings VALUES (4,'BK-3304',6,28,CURDATE() + INTERVAL 0 DAY,CURDATE() + INTERVAL 3 DAY,126,'confirmed','Two crew, late arrival.',NOW() - INTERVAL 4 DAY);
INSERT INTO bookings VALUES (5,'BK-3305',7,23,CURDATE() + INTERVAL 0 DAY,CURDATE() + INTERVAL 2 DAY,46.5,'confirmed','',NOW() - INTERVAL 4 DAY);
INSERT INTO bookings VALUES (6,'BK-3306',8,37,CURDATE() + INTERVAL 1 DAY,CURDATE() + INTERVAL 8 DAY,476,'confirmed','Need 63A shore power.',NOW() - INTERVAL 3 DAY);
INSERT INTO bookings VALUES (7,'BK-3307',9,11,CURDATE() + INTERVAL 2 DAY,CURDATE() + INTERVAL 4 DAY,36,'requested','',NOW() - INTERVAL 2 DAY);
INSERT INTO bookings VALUES (8,'BK-3308',10,32,CURDATE() + INTERVAL 3 DAY,CURDATE() + INTERVAL 6 DAY,94.5,'requested','Insurance renewal is in the post.',NOW() - INTERVAL 1 DAY);
INSERT INTO bookings VALUES (9,'BK-3309',12,30,CURDATE() + INTERVAL 1 DAY,CURDATE() + INTERVAL 2 DAY,42,'confirmed','',NOW() - INTERVAL 3 DAY);
INSERT INTO bookings VALUES (10,'BK-3310',13,2,CURDATE() + INTERVAL 5 DAY,CURDATE() + INTERVAL 9 DAY,72,'requested','',NOW() - INTERVAL 1 DAY);
INSERT INTO messages (member_id,subject,body,is_read,created_at) VALUES (1,'Welcome to the new berth holder portal','Hello Tamsin,\n\nYou can now look after your berth, boat details and guest passes online. The harbour office is open 08:00 to 18:00 if you would rather talk to somebody.\n\nMargaret Thorne\nHarbour Master',1,NOW() - INTERVAL 40 DAY);
INSERT INTO messages (member_id,subject,body,is_read,created_at) VALUES (1,'Insurance certificate received','Thank you. We have your certificate for Marsh Harrier and will check it this week. Your boat page shows the result once it is done.',1,NOW() - INTERVAL 9 DAY);
INSERT INTO messages (member_id,subject,body,is_read,created_at) VALUES (1,'Pontoon A water supply','The fresh water supply on pontoon A will be off between 09:00 and 11:00 on Thursday while we replace a valve.',0,NOW() - INTERVAL 4 DAY);
INSERT INTO messages (member_id,subject,body,is_read,created_at) VALUES (1,'Your booking BK-3302 is confirmed','Berth A07 is held for you. Please call on VHF channel 80 when you pass the fairway buoy.',0,NOW() - INTERVAL 2 DAY);
INSERT INTO messages (member_id,subject,body,is_read,created_at) VALUES (5,'Winter storage','Your cradle is booked for the second week of the month.',0,NOW() - INTERVAL 5 DAY);
INSERT INTO messages (member_id,subject,body,is_read,created_at) VALUES (6,'Your booking BK-3304 is confirmed','Berth C02 is held for you.',0,NOW() - INTERVAL 1 DAY);
INSERT INTO messages (member_id,subject,body,is_read,created_at) VALUES (7,'Gate fob','Your replacement fob is ready at the office.',1,NOW() - INTERVAL 12 DAY);
INSERT INTO messages (member_id,subject,body,is_read,created_at) VALUES (8,'Shore power','A 63A adaptor will be left on the pontoon for you.',0,NOW() - INTERVAL 2 DAY);
INSERT INTO messages (member_id,subject,body,is_read,created_at) VALUES (10,'Insurance has lapsed','Please send us your renewal before your arrival.',0,NOW() - INTERVAL 3 DAY);
INSERT INTO messages (member_id,subject,body,is_read,created_at) VALUES (3,'Rota','You are on the early shift this weekend.',0,NOW() - INTERVAL 3 DAY);
INSERT INTO messages (member_id,subject,body,is_read,created_at) VALUES (2,'Council inspection','The inspector is due on Tuesday at 10:00.',0,NOW() - INTERVAL 2 DAY);
INSERT INTO passes VALUES (1,'GP-1041',7,'Marcus Abbot','KV19 HRT','4471',CURDATE() + INTERVAL 1 DAY,'Collecting outboard',NOW() - INTERVAL 2 DAY);
INSERT INTO passes VALUES (2,'GP-1042',5,'Elsie Pryce','','8036',CURDATE() + INTERVAL 0 DAY,'',NOW() - INTERVAL 2 DAY);
INSERT INTO passes VALUES (3,'GP-1043',8,'Annelies Dekker','NL-88-TZB','2915',CURDATE() + INTERVAL 1 DAY,'Staying aboard two nights',NOW() - INTERVAL 2 DAY);
INSERT INTO passes VALUES (4,'GP-1044',10,'Fenland Marine Electrics','AO68 FME','6620',CURDATE() + INTERVAL 2 DAY,'Contractor. Leave the engine bay key under the port locker.',NOW() - INTERVAL 2 DAY);
INSERT INTO passes VALUES (5,'GP-1045',6,'Luc Moreau','','1389',CURDATE() + INTERVAL 3 DAY,'',NOW() - INTERVAL 2 DAY);
INSERT INTO passes VALUES (6,'GP-1046',1,'Peter Hale','LM21 OAK','7154',CURDATE() + INTERVAL 3 DAY,'Helping with the sails',NOW() - INTERVAL 2 DAY);
INSERT INTO passes VALUES (7,'GP-1047',12,'Farah Aziz','','9502',CURDATE() + INTERVAL 4 DAY,'',NOW() - INTERVAL 2 DAY);
INSERT INTO passes VALUES (8,'GP-1048',9,'Dr S. Nair','BD70 PNR','3348',CURDATE() + INTERVAL 5 DAY,'Needs step-free access',NOW() - INTERVAL 2 DAY);
INSERT INTO crew_invites VALUES (1,1,'Peter Hale','peter.hale@mail.example','crew','5b0e61c7f2a94d0f8c3e7719ad20b6e4',0,NOW() - INTERVAL 3 DAY);
INSERT INTO incidents (happened_at,method,path,address,member_no,summary,detail) VALUES (NOW() - INTERVAL 207 HOUR,'GET','/cameras/frame','10.20.4.18',NULL,'Camera timed out: cam-gate','No picture after 3 seconds');
INSERT INTO incidents (happened_at,method,path,address,member_no,summary,detail) VALUES (NOW() - INTERVAL 161 HOUR,'POST','/my/boat','10.20.4.31','SM-2110','Unexpected error: DataIntegrityViolationException','name=Bracken''s Folly&kind=Motor cruiser&length_m=12.2&beam_m=4.0&draught_m=1.2');
INSERT INTO incidents (happened_at,method,path,address,member_no,summary,detail) VALUES (NOW() - INTERVAL 115 HOUR,'POST','/login','10.20.4.7',NULL,'Unexpected error: DataIntegrityViolationException','email=margaret.thorne@saltmere.example&password=Spinnaker-Thorne-62&next=/office');
INSERT INTO incidents (happened_at,method,path,address,member_no,summary,detail) VALUES (NOW() - INTERVAL 69 HOUR,'GET','/events','10.20.4.52','SM-2108','Unexpected error: DateTimeParseException','month=dec');
INSERT INTO incidents (happened_at,method,path,address,member_no,summary,detail) VALUES (NOW() - INTERVAL 23 HOUR,'GET','/cameras/frame','10.20.4.18',NULL,'Camera timed out: cam-gate','No picture after 3 seconds');
INSERT INTO enquiries (name,email,topic,message,handled,created_at) VALUES ('Alastair Finch','a.finch@mail.example','Annual berth','We are moving a 9 metre sloop from the south coast in spring. Is there a waiting list for pontoon B?',0,NOW() - INTERVAL 1 DAY);
INSERT INTO enquiries (name,email,topic,message,handled,created_at) VALUES ('Moira Sands','moira.sands@mail.example','Slipway','Can the slipway take a trailer with a 2.3 metre axle?',0,NOW() - INTERVAL 2 DAY);
INSERT INTO enquiries (name,email,topic,message,handled,created_at) VALUES ('Eastry Scouts','leader@eastryscouts.example','Group visit','We would like to bring twelve scouts to see the pilot boat. Any weekday after school suits us.',1,NOW() - INTERVAL 8 DAY);
INSERT INTO events (title,starts_on,starts_at,tag,place,body) VALUES ('Winter warmer supper',CURDATE() + INTERVAL 6 DAY,'19:00','social','Boathouse Kitchen','Fish stew, fresh bread and a fire. Bring your own mug and we will fill it.');
INSERT INTO events (title,starts_on,starts_at,tag,place,body) VALUES ('Tide tables for beginners',CURDATE() + INTERVAL 10 DAY,'10:30','training','Chart room','Work through real passages into the harbour with our pilot. Tables and pencils provided.');
INSERT INTO events (title,starts_on,starts_at,tag,place,body) VALUES ('Frostbite series, race one',CURDATE() + INTERVAL 13 DAY,'11:00','racing','Outer harbour','First of four short races for boats under ten metres. Safety briefing at 10:15 on pontoon B.');
INSERT INTO events (title,starts_on,starts_at,tag,place,body) VALUES ('Engine care morning',CURDATE() + INTERVAL 19 DAY,'09:30','training','Workshop','Filters, impellers and belts with our yard team. Places for twelve.');
INSERT INTO events (title,starts_on,starts_at,tag,place,body) VALUES ('Harbour clean-up',CURDATE() + INTERVAL 26 DAY,'10:00','social','Slipway','Gloves and bags supplied. Hot drinks afterwards.');
INSERT INTO events (title,starts_on,starts_at,tag,place,body) VALUES ('Frostbite series, race two',CURDATE() + INTERVAL 27 DAY,'11:00','racing','Outer harbour','Second race of the series. Entries close at the briefing.');
INSERT INTO events (title,starts_on,starts_at,tag,place,body) VALUES ('VHF radio short range certificate',CURDATE() + INTERVAL 34 DAY,'09:00','training','Chart room','One-day course with the exam included. Bring photo ID.');
INSERT INTO events (title,starts_on,starts_at,tag,place,body) VALUES ('Spring equinox regatta',CURDATE() + INTERVAL 82 DAY,'08:30','racing','Outer harbour','Our largest event of the year, with visiting boats from both sides of the North Sea.');
INSERT INTO events (title,starts_on,starts_at,tag,place,body) VALUES ('Lifeboat open day',CURDATE() + INTERVAL 61 DAY,'10:00','social','Pilot steps','Meet the crew, see the boat and try on the kit.');
