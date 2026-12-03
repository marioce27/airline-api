

INSERT INTO airports (code, name, city, country) VALUES ('FCO', 'Rome Fiumicino Airport', 'Rome', 'Italy');
INSERT INTO airports (code, name, city, country) VALUES ('HEL', 'Helsinki Airport', 'Helsinki', 'Finland');
INSERT INTO airports (code, name, city, country) VALUES ('IST', 'Istanbul Airport', 'Istanbul', 'Turkey');
INSERT INTO airports (code, name, city, country) VALUES ('TIA', 'Tirana International Airport', 'Tirana', 'Albania');
INSERT INTO airports (code, name, city, country) VALUES ('VIE', 'Vienna International Airport', 'Vienna', 'Austria');


INSERT INTO flights (flight_number, origin, destination, departure_time, total_seats, status)
VALUES ('AL101', 'TIA', 'VIE', '2027-03-01 08:30:00', 180, 'SCHEDULED');

INSERT INTO flights (flight_number, origin, destination, departure_time, total_seats, status)
VALUES ('AL102', 'VIE', 'TIA', '2027-03-01 12:15:00', 174, 'SCHEDULED');

INSERT INTO flights (flight_number, origin, destination, departure_time, total_seats, status)
VALUES ('AL205', 'TIA', 'FCO', '2027-03-01 07:05:00', 120, 'SCHEDULED');

INSERT INTO flights (flight_number, origin, destination, departure_time, total_seats, status)
VALUES ('AL310', 'VIE', 'HEL', '2027-03-02 09:40:00', 150, 'SCHEDULED');

INSERT INTO flights (flight_number, origin, destination, departure_time, total_seats, status)
VALUES ('AL311', 'HEL', 'VIE', '2027-03-02 14:20:00', 144, 'SCHEDULED');

INSERT INTO flights (flight_number, origin, destination, departure_time, total_seats, status)
VALUES ('AL420', 'TIA', 'IST', '2027-02-28 22:50:00', 200, 'SCHEDULED');