-- Example data so you can test orders. Run it by hand AFTER schema.sql
-- (IntelliJ/DataGrip: open the file, pick the postgres database, Run).
-- The Java server never runs this file itself.
SET search_path TO viahardware;

INSERT INTO category (name) VALUES ('Laptops'), ('Accessories');

INSERT INTO product (category_id, name, brand, description, price, stock) VALUES
    (1, 'ThinkPad T14', 'Lenovo', '14" business laptop', 7999.00, 5),
    (1, 'MacBook Air 13', 'Apple', 'M3, 16 GB', 9499.00, 3),
    (2, 'MX Master 3S', 'Logitech', 'Wireless mouse', 649.00, 20),
    (2, 'USB-C Hub 7-in-1', 'Anker', 'HDMI, USB-A, SD', 299.00, 10);

-- password_hash values are placeholders, not real hashes
INSERT INTO customer (first_name, last_name, username, password, street, city, postal_code, date_of_birth, gender, age) VALUES
    ('Anna', 'Nowak', 'AnnaNo', 'not-a-real-hash', 'Banegaardsgade 2', 'Horsens', '8700', '2000-01-01', 'Female', 26),
    ('Jonas', 'Hansen', 'JonasHa', 'not-a-real-hash', 'Banegaardsgade 2', 'Horsens', '8700', '2000-01-01', 'Female', 26);

INSERT INTO employee (first_name, last_name, username, password) VALUES
    ('Mette', 'Larsen', 'mette@viahardware.dk', 'not-a-real-hash');
