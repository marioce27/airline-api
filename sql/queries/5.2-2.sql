-- Question 5.2-2
--
-- "The departure screens must show city names, not airport codes. Give me every flight that
-- departs before 2 March 2027, with the city it leaves from and the city it flies to."
--
-- Columns, in this order: flight_number, the city of the origin, the city of the destination, departure_time
-- Sorted by: departure_time, earliest first
--
-- Write your query below this line.


SELECT flights.flight_number, origin.city, destination.city, flights.departure_time FROM flights
JOIN airports origin ON flights.origin = origin.code
JOIN airports destination ON flights.destination = destination.code
WHERE flights.departure_time < '2027-03-02 00:00:00'
ORDER BY flights.departure_time ASC;
