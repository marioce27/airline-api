-- Question 5.3-2
--
-- "A gate agent says she saw the same flight number on two different flights. Which flight
-- numbers are used by more than one flight?"
--
-- Columns, in this order: flight_number, the number of flights that use it
-- Sorted by: flight_number, A to Z
--
-- Write your query below this line.


SELECT
    flight_number,
    COUNT(*)
FROM flights
GROUP BY flight_number
HAVING COUNT(*) > 1
ORDER BY flight_number ASC;