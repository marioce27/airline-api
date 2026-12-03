-- Question 5.3-3
--
-- "Which flights sell well? Show every flight with at least 5 bookings: how many bookings
-- it has and how much money they brought in together."
--
-- Columns, in this order: flight_id, the number of bookings, the sum of price_eur
-- Sorted by: the sum of price_eur, largest first
--
-- Write your query below this line.

SELECT
    flight_id,
    COUNT(*),
    SUM(price_eur)
FROM bookings
GROUP BY flight_id
HAVING COUNT(*) >= 5
ORDER BY SUM(price_eur) DESC;