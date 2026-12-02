-- Question 5.2-1
--
-- "The gate needs the passenger list of flight AL205. That is the flight with id 3.
-- Who is booked on it, and in which seat?"
--
-- Columns, in this order: seat, first_name, last_name
-- Sorted by: last_name, A to Z
--
-- Write your query below this line.



SELECT bookings.seat, passengers.first_name , passengers.last_name
FROM bookings
JOIN passengers ON bookings.passenger_id = passengers.id
WHERE bookings.flight_id = 3
ORDER BY last_name ASC;