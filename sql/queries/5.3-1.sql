-- Question 5.3-1
--
-- "How busy is each airport? Count the flights that leave from each origin."
--
-- Columns, in this order: origin, the number of flights
-- Sorted by: the number of flights, largest first. Origins with the same number: origin, A to Z
--
-- Write your query below this line.


SELECT origin, COUNT(*) AS flights
FROM flights
GROUP BY origin
ORDER BY flights DESC, origin;