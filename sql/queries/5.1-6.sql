-- Question 5.1-6
--
-- "Snow is coming. Which flights go to VIE, HEL or IST and depart from 2 March 2027 up to and
-- including 5 March 2027? All of 5 March counts, until midnight."
--
-- Columns, in this order: flight_number, destination, departure_time, status
-- Sorted by: departure_time, earliest first
--
-- Write your query below this line.

SELECT flight_number, destination, departure_time, status
FROM flights
WHERE destination IN ('VIE', 'HEL', 'IST')
  AND departure_time >= '2027-03-02 00:00:00'
  AND departure_time < '2027-03-06 00:00:00'
ORDER BY departure_time ASC;