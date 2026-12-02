-- Question 5.1-3
--
-- "Vienna asks for the next three flights that leave from VIE on 3 March 2027 or later.
-- Cancelled flights count too, they want to see the status."
--
-- Columns, in this order: flight_number, destination, departure_time, status
-- Sorted by: departure_time, earliest first. Only the first three rows
--
-- Write your query below this line.

SELECT flight_number,destination,departure_time,status
FROM flights
WHERE origin = 'VIE' AND departure_time >= '2027-03-03 00:00:00'
ORDER BY departure_time ASC
LIMIT 3;