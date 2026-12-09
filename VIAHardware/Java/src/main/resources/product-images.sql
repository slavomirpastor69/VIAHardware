-- Gives every product a picture in a database that was filled before pictures existed.
-- Run it by hand once (IntelliJ/DataGrip: open the file, pick the postgres database, Run).
-- A fresh database does not need it: test-data.sql already sets image_url.
-- The pictures are in Blazor/wwwroot/images/products/<product_id>.svg, so the Blazor app serves them.
SET search_path TO viahardware;

UPDATE product
SET image_url = '/images/products/' || product_id || '.svg'
WHERE product_id BETWEEN 1 AND 48;
