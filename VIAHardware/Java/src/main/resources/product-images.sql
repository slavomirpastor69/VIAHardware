-- Sets the product photos in a database that was filled before the photos existed.
-- Run it by hand once (IntelliJ/DataGrip: open the file, pick the postgres database, Run).
-- A fresh database does not need it: test-data.sql already sets image_url.
-- The photos are in Blazor/wwwroot/images/products (credits in CREDITS.md there).
SET search_path TO viahardware;

UPDATE product SET image_url = NULL;

UPDATE product SET image_url = '/images/products/1.jpg' WHERE product_id = 1;
UPDATE product SET image_url = '/images/products/3.jpg' WHERE product_id = 3;
UPDATE product SET image_url = '/images/products/6.jpg' WHERE product_id = 6;
UPDATE product SET image_url = '/images/products/7.jpg' WHERE product_id = 7;
UPDATE product SET image_url = '/images/products/8.jpg' WHERE product_id = 8;
UPDATE product SET image_url = '/images/products/9.jpg' WHERE product_id = 9;
UPDATE product SET image_url = '/images/products/11.jpg' WHERE product_id = 11;
UPDATE product SET image_url = '/images/products/13.jpg' WHERE product_id = 13;
UPDATE product SET image_url = '/images/products/14.jpg' WHERE product_id = 14;
UPDATE product SET image_url = '/images/products/15.jpg' WHERE product_id = 15;
UPDATE product SET image_url = '/images/products/16.jpg' WHERE product_id = 16;
UPDATE product SET image_url = '/images/products/18.jpg' WHERE product_id = 18;
UPDATE product SET image_url = '/images/products/19.jpg' WHERE product_id = 19;
UPDATE product SET image_url = '/images/products/21.jpg' WHERE product_id = 21;
UPDATE product SET image_url = '/images/products/22.jpg' WHERE product_id = 22;
UPDATE product SET image_url = '/images/products/23.jpg' WHERE product_id = 23;
UPDATE product SET image_url = '/images/products/24.jpg' WHERE product_id = 24;
UPDATE product SET image_url = '/images/products/26.jpg' WHERE product_id = 26;
UPDATE product SET image_url = '/images/products/28.jpg' WHERE product_id = 28;
UPDATE product SET image_url = '/images/products/29.jpg' WHERE product_id = 29;
UPDATE product SET image_url = '/images/products/30.jpg' WHERE product_id = 30;
UPDATE product SET image_url = '/images/products/33.jpg' WHERE product_id = 33;
UPDATE product SET image_url = '/images/products/34.jpg' WHERE product_id = 34;
UPDATE product SET image_url = '/images/products/35.jpg' WHERE product_id = 35;
UPDATE product SET image_url = '/images/products/36.jpg' WHERE product_id = 36;
UPDATE product SET image_url = '/images/products/37.jpg' WHERE product_id = 37;
UPDATE product SET image_url = '/images/products/38.jpg' WHERE product_id = 38;
UPDATE product SET image_url = '/images/products/39.jpg' WHERE product_id = 39;
UPDATE product SET image_url = '/images/products/42.png' WHERE product_id = 42;
UPDATE product SET image_url = '/images/products/43.jpg' WHERE product_id = 43;
UPDATE product SET image_url = '/images/products/44.jpg' WHERE product_id = 44;
UPDATE product SET image_url = '/images/products/45.jpg' WHERE product_id = 45;
UPDATE product SET image_url = '/images/products/46.jpg' WHERE product_id = 46;
UPDATE product SET image_url = '/images/products/47.jpg' WHERE product_id = 47;
UPDATE product SET image_url = '/images/products/48.jpg' WHERE product_id = 48;
