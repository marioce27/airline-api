-- Question 5.3-4
--
-- "What does a ticket cost on average, per destination? I also want to see how many bookings
-- each average is based on."
--
-- Columns, in this order: destination (the airport code), the number of bookings, the average price_eur (the check compares it with 2 decimals)
-- Sorted by: the average price, largest first
--
-- Write your query below this line.


SELECT
    flights.destination,
    COUNT(*),
    ROUND(AVG(bookings.price_eur), 2)
FROM flights
         JOIN bookings ON flights.id = bookings.flight_id
GROUP BY flights.destination
ORDER BY ROUND(AVG(bookings.price_eur), 2) DESC;


