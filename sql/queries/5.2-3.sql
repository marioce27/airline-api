-- Question 5.2-3
--
-- "Anna Gruber is on the phone, she is the passenger with id 7. She wants an overview of every
-- flight she booked: where it goes, when it leaves and what she paid."
--
-- Columns, in this order: flight_number, the city of the destination, departure_time, price_eur
-- Sorted by: departure_time, earliest first
--
-- Write your query below this line.


SELECT flights.flight_number, destination.city, flights.departure_time, bookings.price_eur
FROM bookings
JOIN flights ON bookings.flight_id = flights.id
JOIN airports destination ON flights.destination = destination.code
WHERE bookings.passenger_id = 7
ORDER BY departure_time ASC;



