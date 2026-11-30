CREATE DATABASE IF NOT EXISTS customer_read;
CREATE DATABASE IF NOT EXISTS inventory_read;
CREATE DATABASE IF NOT EXISTS order_read;
GRANT ALL ON customer_read.* TO 'exam'@'%';
GRANT ALL ON inventory_read.* TO 'exam'@'%';
GRANT ALL ON order_read.* TO 'exam'@'%';
