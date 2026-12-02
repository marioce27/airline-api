-- Question 5.2-5
--
-- "A departure screen showed a flight with an empty city name. Find the flights whose origin
-- is not in our list of airports."
--
-- Columns, in this order: id (of the flight), flight_number, origin
-- Sorted by: id, smallest first
--
-- Write your query below this line.


SELECT
    flights.id,
    flights.flight_number,
    flights.origin
FROM flights
LEFT JOIN airports ON flights.origin = airports.code
WHERE airports.code is NULL
ORDER BY flights.id ASC;