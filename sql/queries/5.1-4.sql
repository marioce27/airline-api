-- Question 5.1-4
--
-- "Some passengers never got their ticket by email. Which passengers have no email address at all?"
--
-- Columns, in this order: id, first_name, last_name
-- Sorted by: id, smallest first
--
-- Write your query below this line.
SELECT id,first_name,last_name
FROM passengers
WHERE email is NULL
ORDER BY id ASC;