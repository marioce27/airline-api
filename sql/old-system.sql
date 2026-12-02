-- The practice database of tickets 5.1, 5.2 and 5.3: an export of the airline's OLD system.
--
-- You never need to edit this file. The command ./sql and the checks of the tickets load it
-- into a fresh database in memory every time, so nothing you do in the SQL console can damage it.
--
-- The old system had no rules about its data: the tables below are bare columns and types.
-- That is why a few rows in here are wrong. Some of the questions in the tickets find them.

CREATE TABLE airports (
    code    VARCHAR,
    name    VARCHAR,
    city    VARCHAR,
    country VARCHAR
);

CREATE TABLE flights (
    id             INTEGER,
    flight_number  VARCHAR,
    origin         VARCHAR,
    destination    VARCHAR,
    departure_time TIMESTAMP,
    total_seats    INTEGER,
    status         VARCHAR
);

CREATE TABLE passengers (
    id              INTEGER,
    first_name      VARCHAR,
    last_name       VARCHAR,
    email           VARCHAR,
    passport_number VARCHAR
);

CREATE TABLE bookings (
    id           INTEGER,
    flight_id    INTEGER,
    passenger_id INTEGER,
    seat         VARCHAR,
    price_eur    NUMERIC(8,2),
    booked_at    TIMESTAMP
);

INSERT INTO airports (code, name, city, country) VALUES
    ('ATH', 'Athens International Airport', 'Athens', 'Greece'),
    ('FCO', 'Rome Fiumicino Airport', 'Rome', 'Italy'),
    ('HEL', 'Helsinki Airport', 'Helsinki', 'Finland'),
    ('IST', 'Istanbul Airport', 'Istanbul', 'Turkey'),
    ('MUC', 'Munich Airport', 'Munich', 'Germany'),
    ('TIA', 'Tirana International Airport', 'Tirana', 'Albania'),
    ('VIE', 'Vienna International Airport', 'Vienna', 'Austria'),
    ('ZRH', 'Zurich Airport', 'Zurich', 'Switzerland');

INSERT INTO flights (id, flight_number, origin, destination, departure_time, total_seats, status) VALUES
    (1,  'AL101', 'TIA', 'VIE', '2027-03-01 08:30:00', 180, 'SCHEDULED'),
    (2,  'AL102', 'VIE', 'TIA', '2027-03-01 12:15:00', 174, 'SCHEDULED'),
    (3,  'AL205', 'TIA', 'FCO', '2027-03-01 07:05:00', 120, 'SCHEDULED'),
    (4,  'AL310', 'VIE', 'HEL', '2027-03-02 09:40:00', 150, 'SCHEDULED'),
    (5,  'AL311', 'HEL', 'VIE', '2027-03-02 14:20:00', 144, 'SCHEDULED'),
    (6,  'AL420', 'TIA', 'IST', '2027-02-28 22:50:00', 200, 'SCHEDULED'),
    (7,  'AL421', 'IST', 'TIA', '2027-03-01 06:10:00', 200, 'SCHEDULED'),
    (8,  'AL206', 'FCO', 'TIA', '2027-03-01 10:45:00', 120, 'SCHEDULED'),
    (9,  'AL530', 'TIA', 'ATH', '2027-03-02 07:30:00', 96,  'SCHEDULED'),
    (10, 'AL531', 'ATH', 'TIA', '2027-03-02 11:00:00', 96,  'CANCELLED'),
    (11, 'AL640', 'TIA', 'MUC', '2027-03-03 06:55:00', 180, 'SCHEDULED'),
    (12, 'AL641', 'MUC', 'TIA', '2027-03-03 10:30:00', 180, 'SCHEDULED'),
    (13, 'AL750', 'VIE', 'ZRH', '2027-03-03 15:10:00', 110, 'CANCELLED'),
    (14, 'AL751', 'ZRH', 'VIE', '2027-03-03 18:45:00', 110, 'SCHEDULED'),
    (15, 'AL103', 'TIA', 'VIE', '2027-03-04 08:30:00', 180, 'CANCELLED'),
    (16, 'AL104', 'VIE', 'TIA', '2027-03-04 12:15:00', 174, 'SCHEDULED'),
    (17, 'AL207', 'TIA', 'FCO', '2027-03-04 16:20:00', 150, 'SCHEDULED'),
    (18, 'AL312', 'VIE', 'HEL', '2027-03-05 09:40:00', 150, 'CANCELLED'),
    (19, 'AL101', 'TIA', 'MUC', '2027-03-05 13:00:00', 160, 'SCHEDULED'),
    (20, 'AL860', 'BER', 'TIA', '2027-03-05 17:25:00', 140, 'SCHEDULED'),
    (21, 'AL422', 'TIA', 'IST', '2027-03-06 22:50:00', 0,   'SCHEDULED'),
    (22, 'AL999', 'TIA', 'TIA', '2027-03-06 12:00:00', 60,  'SCHEDULED'),
    (23, 'AL532', 'TIA', 'ATH', '2027-03-06 07:30:00', 96,  'SCHEDULED'),
    (24, 'AL870', 'HEL', 'IST', '2027-03-07 08:05:00', 210, 'SCHEDULED'),
    (25, 'AL871', 'IST', 'HEL', '2027-03-07 13:40:00', 210, 'CANCELLED'),
    (26, 'AL208', 'FCO', 'VIE', '2027-03-07 19:15:00', 132, 'SCHEDULED');

INSERT INTO passengers (id, first_name, last_name, email, passport_number) VALUES
    (1,  'Arben',  'Hoxha',        'arben.hoxha@example.com',        'AL4471203'),
    (2,  'Elira',  'Hoxha',        'elira.hoxha@example.org',        'AL5582914'),
    (3,  'Luca',   'Rossi',        'luca.rossi@example.com',         'YA7731045'),
    (4,  'Giulia', 'Bianchi',      'giulia.bianchi@example.org',     'YB2209518'),
    (5,  'Mikko',  'Virtanen',     'mikko.virtanen@example.com',     'FP3381726'),
    (6,  'Aino',   'Korhonen',     NULL,                             'FP9014457'),
    (7,  'Anna',   'Gruber',       'anna.gruber@example.org',        'P6120394'),
    (8,  'Lukas',  'Huber',        'lukas.huber@example.com',        'P7745120'),
    (9,  'Emre',   'Yilmaz',       'emre.yilmaz@example.com',        'U15093372'),
    (10, 'Zeynep', 'Kaya',         'zeynep.kaya@example.org',        'U20418856'),
    (11, 'Nikos',  'Papadopoulos', 'nikos.papadopoulos@example.com', 'AK4093311'),
    (12, 'Eleni',  'Georgiou',     'eleni.georgiou@example.org',     'AM7718240'),
    (13, 'Jonas',  'Weber',        'jonas.weber@example.com',        'C4FK7T2M9'),
    (14, 'Lena',   'Fischer',      NULL,                             'C8HN3R5X1'),
    (15, 'Sofia',  'Marku',        'sofia.marku@example.org',        'AL6630187'),
    (16, 'Dritan', 'Marku',        'dritan.marku@example.org',       'AL7741098'),
    (17, 'Marta',  'Nowak',        'marta.nowak@example.com',        'EK5520913'),
    (18, 'Pierre', 'Dubois',       'pierre.dubois@example.com',      '18FV29034'),
    (19, 'Clara',  'Meier',        'clara.meier@example.com',        'X4502217'),
    (20, 'Oskar',  'Lindqvist',    'oskar.lindqvist@example.com',    '92318845'),
    (21, 'Ines',   'Costa',        'ines.costa@example.com',         'CA730156'),
    (22, 'Tomas',  'Novak',        'tomas.novak@example.com',        '44719205'),
    (23, 'Hanna',  'Nieminen',     'hanna.nieminen@example.com',     'FP6627103'),
    (24, 'Besnik', 'Dervishi',     'besnik.dervishi@example.com',    'AL8852076');

INSERT INTO bookings (id, flight_id, passenger_id, seat, price_eur, booked_at) VALUES
    (1,  11, 4,  '29F', 193.50, '2027-01-11 07:43:00'),
    (2,  1,  18, '13E', 196.90, '2027-01-11 08:24:00'),
    (3,  14, 1,  '23F', 197.00, '2027-01-12 12:31:00'),
    (4,  23, 18, '3C',  102.90, '2027-01-12 17:55:00'),
    (5,  6,  1,  '30F', 274.50, '2027-01-12 20:36:00'),
    (6,  5,  2,  '17D', 181.00, '2027-01-13 13:06:00'),
    (7,  17, 9,  '7C',  222.50, '2027-01-14 20:30:00'),
    (8,  5,  1,  '19F', 279.00, '2027-01-14 21:33:00'),
    (9,  19, 5,  '29A', 113.00, '2027-01-14 22:26:00'),
    (10, 19, 3,  '2A',  237.50, '2027-01-15 06:08:00'),
    (11, 24, 19, '12D', 213.50, '2027-01-15 15:11:00'),
    (12, 16, 10, '29F', 162.90, '2027-01-15 23:54:00'),
    (13, 1,  9,  '20F',  49.00, '2027-01-15 23:55:00'),
    (14, 16, 8,  '26A', 315.00, '2027-01-16 10:13:00'),
    (15, 3,  8,  '25D', 271.50, '2027-01-16 11:00:00'),
    (16, 3,  9,  '4E',  254.00, '2027-01-16 16:40:00'),
    (17, 24, 12, '8F',  218.50, '2027-01-18 07:30:00'),
    (18, 4,  5,  '23A', 196.50, '2027-01-19 10:18:00'),
    (19, 5,  5,  '2D',  112.50, '2027-01-20 06:23:00'),
    (20, 24, 4,  '3D',  207.00, '2027-01-20 15:00:00'),
    (21, 9,  18, '6E',  188.90, '2027-01-22 16:19:00'),
    (22, 8,  16, '9B',  268.90, '2027-01-23 15:39:00'),
    (23, 23, 12, '8F',   93.90, '2027-01-23 17:38:00'),
    (24, 15, 13, '17C', 293.00, '2027-01-23 21:22:00'),
    (25, 16, 1,  '20B',  95.00, '2027-01-25 13:09:00'),
    (26, 3,  18, '18E', 173.90, '2027-01-26 12:24:00'),
    (27, 24, 7,  '2E',  289.50, '2027-01-26 22:32:00'),
    (28, 24, 3,  '21E', 150.50, '2027-01-27 06:17:00'),
    (29, 1,  14, '23B',  65.50, '2027-01-27 18:06:00'),
    (30, 7,  15, '29F', 245.90, '2027-01-27 18:46:00'),
    (31, 18, 9,  '23A', 185.50, '2027-01-28 22:08:00'),
    (32, 11, 15, '24A', 127.50, '2027-01-31 08:06:00'),
    (33, 17, 15, '25F',  97.90, '2027-02-01 12:23:00'),
    (34, 9,  7,  '10D', 213.50, '2027-02-01 21:05:00'),
    (35, 17, 7,  '17B', 215.00, '2027-02-03 06:19:00'),
    (36, 11, 12, '15E', 107.00, '2027-02-03 08:19:00'),
    (37, 6,  21, '21B', 185.00, '2027-02-03 11:13:00'),
    (38, 11, 9,  '12B', 193.50, '2027-02-03 15:36:00'),
    (39, 1,  6,  '6C',  260.00, '2027-02-03 23:07:00'),
    (40, 1,  15, '29A', 122.00, '2027-02-04 09:06:00'),
    (41, 15, 19, '3E',  288.00, '2027-02-04 10:29:00'),
    (42, 16, 3,  '9E',   54.00, '2027-02-05 11:38:00'),
    (43, 6,  5,  '4D',  140.00, '2027-02-05 20:39:00'),
    (44, 7,  12, '7D',  238.90, '2027-02-06 18:42:00'),
    (45, 26, 11, '27A', 288.50, '2027-02-06 19:05:00'),
    (46, 4,  16, '25D', 320.00, '2027-02-07 16:45:00'),
    (47, 12, 11, '3F',   98.00, '2027-02-08 13:46:00'),
    (48, 2,  7,  '27F', 251.00, '2027-02-11 10:44:00'),
    (49, 12, 9,  '23C', 217.00, '2027-02-11 17:41:00'),
    (50, 1,  12, '11C', 274.50, '2027-02-12 20:37:00'),
    (51, 8,  5,  '18D', 174.00, '2027-02-12 22:05:00'),
    (52, 11, 5,  '16C', 107.00, '2027-02-12 23:21:00'),
    (53, 12, 21, '27F', 124.50, '2027-02-13 16:03:00'),
    (54, 19, 1,  '7D',  134.90, '2027-02-14 08:57:00'),
    (55, 3,  15, '16B', 251.00, '2027-02-14 14:51:00'),
    (56, 11, 17, '22B', 230.50, '2027-02-16 10:06:00'),
    (57, 20, 5,  '29D',  90.00, '2027-02-16 11:20:00'),
    (58, 6,  3,  '20E', 129.00, '2027-02-17 06:40:00'),
    (59, 6,  19, '25A', 108.50, '2027-02-17 14:52:00'),
    (60, 2,  18, '13E', 234.00, '2027-02-17 17:20:00'),
    (61, 2,  13, '29A', 102.00, '2027-02-17 21:05:00'),
    (62, 2,  14, '14B',  70.50, '2027-02-19 15:07:00'),
    (63, 8,  4,  '16C', 275.50, '2027-02-19 23:56:00'),
    (64, 4,  11, '16F', 298.00, '2027-02-20 14:21:00'),
    (65, 20, 9,  '28F', 112.00, '2027-02-20 22:01:00'),
    (66, 3,  5,  '13A', 283.00, '2027-02-23 10:33:00'),
    (67, 3,  17, '15C', 215.90, '2027-02-24 20:34:00'),
    (68, 16, 9,  '2D',  114.90, '2027-02-25 11:12:00'),
    (69, 14, 7,  '17B', 238.00, '2027-02-25 20:42:00'),
    (70, 1,  2,  '20E', 129.90, '2027-02-25 21:20:00');
