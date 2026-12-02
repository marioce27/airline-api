-- Question 5.1-2
--
-- "What leaves Tirana? I need every flight whose origin is TIA, the earliest one first."
--
-- Columns, in this order: flight_number, destination, departure_time
-- Sorted by: departure_time, earliest first
--
-- Write your query below this line.
SELECT flight_number,destination,departure_time
FROM flights
WHERE origin ='TIA'
ORDER BY departure_time ASC;