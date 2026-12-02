-- Question 5.1-5
--
-- "The mail server of example.org was down last night. I need every passenger whose email
-- address ends with example.org."
--
-- Columns, in this order: first_name, last_name, email
-- Sorted by: last_name, A to Z. Passengers with the same last name: first_name, A to Z
--
-- Write your query below this line.

SELECT first_name,last_name,email
FROM passengers
WHERE email LIKE '%example.org%'
ORDER BY last_name ASC, first_name ASC;
