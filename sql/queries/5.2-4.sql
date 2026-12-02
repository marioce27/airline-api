-- Question 5.2-4
--
-- "Which flights has nobody booked? Not a single booking."
--
-- Columns, in this order: id (of the flight), flight_number, status
-- Sorted by: id, smallest first
--
-- Write your query below this line.



SELECT
    flights.id,
    flights.flight_number,
    flights.status
FROM flights
         LEFT JOIN bookings ON flights.id = bookings.flight_id
WHERE bookings.id IS NULL
ORDER BY flights.id ASC;