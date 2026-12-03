-- Question 5.3-5
--
-- "Who are our three best customers? I mean the passengers who spent the most money on
-- bookings, all their bookings added up."
--
-- Columns, in this order: first_name, last_name, the sum of price_eur
-- Sorted by: the sum of price_eur, largest first. Only the first three rows
--
-- Write your query below this line.


SELECT passengers.first_name,
       passengers.last_name,
       SUM(bookings.price_eur)
FROM passengers
JOIN bookings ON passengers.id = bookings.passenger_id
GROUP BY passengers.id,passengers.first_name, passengers.last_name
ORDER BY SUM(bookings.price_eur) DESC
LIMIT 3;