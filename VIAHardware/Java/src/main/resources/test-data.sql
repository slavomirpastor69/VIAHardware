-- Example data so you can test orders. Run it by hand AFTER schema.sql
-- (IntelliJ/DataGrip: open the file, pick the postgres database, Run).
-- The Java server never runs this file itself.
SET search_path TO viahardware;

INSERT INTO category (category_id, name) VALUES
    (1, 'Kitchen'),
    (2, 'Living room'),
    (3, 'PC equipment'),
    (4, 'Bedroom'),
    (5, 'Cables and accessories');

-- Real products so they are easy to look up later.
-- Prices in DKK, stock is random 5-20, reserved is 0 for now, image_url comes later.
INSERT INTO product (product_id, category_id, name, brand, description, image_url, price, stock, reserved) VALUES
    -- 1. Kitchen
    (1, 1, 'Artisan Stand Mixer 5KSM175PS', 'KitchenAid', 'Tilt-head stand mixer with a 4.8 L stainless steel bowl.', NULL, 4999.00, 6, 0),
    (2, 1, 'Airfryer XXL HD9650/90', 'Philips', 'Large air fryer that cooks with hot air and little or no oil.', NULL, 1999.00, 11, 0),
    (3, 1, 'Vertuo Next Coffee Machine', 'Nespresso', 'Capsule coffee machine for espresso and larger cups of coffee.', NULL, 999.00, 8, 0),
    (4, 1, '2-Slice Toaster TSF01', 'Smeg', 'Retro-style toaster for two slices of bread.', NULL, 1299.00, 16, 0),
    (5, 1, 'Electric Kettle KLF04', 'Smeg', '1.7 L electric kettle with adjustable temperature.', NULL, 1199.00, 11, 0),
    (6, 1, 'Explorian E310 Blender', 'Vitamix', 'Powerful countertop blender with a 1.4 L jug.', NULL, 3499.00, 12, 0),
    (7, 1, 'Thermomix TM6', 'Vorwerk', 'All-in-one kitchen machine that weighs, chops, cooks and steams.', NULL, 11499.00, 17, 0),
    (8, 1, 'Duo 7-in-1 Pressure Cooker 5.7 L', 'Instant Pot', 'Electric multicooker: pressure cooker, slow cooker, rice cooker and more.', NULL, 899.00, 15, 0),

    -- 2. Living room
    (9, 2, 'OLED55C4 55" 4K OLED TV', 'LG', '55 inch 4K OLED smart TV.', NULL, 10999.00, 10, 0),
    (10, 2, 'Beam (Gen 2) Soundbar', 'Sonos', 'Compact smart soundbar with Dolby Atmos.', NULL, 3999.00, 8, 0),
    (11, 2, 'Hue White and Colour Ambiance Starter Kit E27', 'Philips Hue', 'Smart colour bulbs (E27) with a Hue Bridge.', NULL, 1499.00, 13, 0),
    (12, 2, 'The Frame QE55LS03D 55" TV', 'Samsung', '55 inch 4K QLED TV that shows artwork when not in use.', NULL, 7999.00, 15, 0),
    (13, 2, 'Era 100 Speaker', 'Sonos', 'Compact wireless smart speaker.', NULL, 1999.00, 9, 0),
    (14, 2, 'Apple TV 4K (128 GB)', 'Apple', 'Streaming box for 4K HDR video and apps.', NULL, 1599.00, 10, 0),
    (15, 2, 'PlayStation 5 Slim', 'Sony', 'Game console with a disc drive and 1 TB storage.', NULL, 4499.00, 8, 0),
    (16, 2, 'RX-V4A AV Receiver', 'Yamaha', '5.2 channel AV receiver for home cinema.', NULL, 3999.00, 16, 0),

    -- 3. PC equipment
    (17, 3, 'UltraSharp U2723QE 27" 4K Monitor', 'Dell', '27 inch 4K IPS monitor with a USB-C hub.', NULL, 4499.00, 12, 0),
    (18, 3, 'MX Keys S Wireless Keyboard', 'Logitech', 'Wireless full-size keyboard with backlit keys.', NULL, 899.00, 14, 0),
    (19, 3, '990 PRO 2TB NVMe SSD', 'Samsung', '2 TB PCIe 4.0 NVMe M.2 SSD.', NULL, 1499.00, 16, 0),
    (20, 3, 'Dual GeForce RTX 4070 SUPER OC 12GB', 'ASUS', 'Graphics card with an NVIDIA RTX 4070 SUPER chip and 12 GB memory.', NULL, 4999.00, 13, 0),
    (21, 3, 'Ryzen 7 7800X3D Processor', 'AMD', '8-core desktop CPU for the AM5 socket, built for gaming.', NULL, 2999.00, 11, 0),
    (22, 3, 'Vengeance DDR5 32GB (2x16GB) 6000MHz', 'Corsair', '32 GB DDR5 desktop RAM kit (2 x 16 GB).', NULL, 899.00, 16, 0),
    (23, 3, 'PRO X SUPERLIGHT 2 Gaming Mouse', 'Logitech', 'Lightweight wireless gaming mouse.', NULL, 1149.00, 11, 0),
    (24, 3, 'Brio 4K Webcam', 'Logitech', '4K webcam with HDR for video calls.', NULL, 1499.00, 19, 0),

    -- 4. Bedroom
    (25, 4, 'SmartSleep Wake-up Light HF3520/01', 'Philips', 'Alarm clock lamp that wakes you with simulated sunrise.', NULL, 1199.00, 11, 0),
    (26, 4, 'Purifier Cool TP07', 'Dyson', 'Air purifier and fan in one.', NULL, 4499.00, 8, 0),
    (27, 4, 'Sleep Analyzer', 'Withings', 'Sleep tracking pad that goes under the mattress.', NULL, 1099.00, 9, 0),
    (28, 4, 'Echo Dot (5th Gen)', 'Amazon', 'Small smart speaker with the Alexa voice assistant.', NULL, 449.00, 18, 0),
    (29, 4, 'Kindle Paperwhite (16 GB)', 'Amazon', 'E-reader with a 7 inch glare-free screen.', NULL, 1299.00, 9, 0),
    (30, 4, 'Smart Air Purifier 4 Compact', 'Xiaomi', 'Small air purifier for bedrooms.', NULL, 699.00, 15, 0),
    (31, 4, 'Rise Smart Alarm Clock', 'Loftie', 'Phone-free alarm clock with sleep sounds.', NULL, 1199.00, 16, 0),
    (32, 4, 'Hue Go Portable Table Lamp', 'Philips Hue', 'Portable smart lamp with coloured light.', NULL, 699.00, 12, 0),

    -- 5. Cables and accessories
    (33, 5, 'PowerLine III USB-C to USB-C Cable 1.8 m', 'Anker', '1.8 m USB-C charging and data cable.', NULL, 149.00, 9, 0),
    (34, 5, 'Ultra High Speed HDMI 2.1 Cable 2 m', 'Belkin', '2 m HDMI 2.1 cable for 4K/120 Hz and 8K.', NULL, 299.00, 12, 0),
    (35, 5, 'Cat 8 Ethernet Cable 3 m', 'UGREEN', '3 m Cat 8 network cable.', NULL, 99.00, 20, 0),
    (36, 5, 'USB-C to Lightning Cable 1 m', 'Apple', '1 m cable for charging iPhones from USB-C.', NULL, 199.00, 13, 0),
    (37, 5, 'DisplayPort 1.4 Cable 2 m', 'UGREEN', '2 m DisplayPort 1.4 cable for high refresh rate monitors.', NULL, 149.00, 18, 0),
    (38, 5, 'Thunderbolt 4 Cable 0.7 m', 'Anker', '0.7 m Thunderbolt 4 cable, 40 Gbps.', NULL, 299.00, 8, 0),
    (39, 5, 'PowerLine III USB-A to USB-C Cable 0.9 m', 'Anker', '0.9 m USB-A to USB-C charging cable.', NULL, 99.00, 13, 0),
    (40, 5, 'DisplayPort to HDMI Cable 1.8 m', 'Belkin', '1.8 m cable from a DisplayPort output to an HDMI screen.', NULL, 199.00, 11, 0),
    (41, 5, '735 Charger (Nano II 65W)', 'Anker', '65 W USB-C wall charger with three ports.', NULL, 399.00, 14, 0),
    (42, 5, '341 USB-C Hub (7-in-1)', 'Anker', 'USB-C hub with HDMI, USB-A, SD card and more.', NULL, 299.00, 8, 0),
    (43, 5, 'MX Master 3S Wireless Mouse', 'Logitech', 'Wireless ergonomic office mouse.', NULL, 649.00, 14, 0),
    (44, 5, 'AirTag 4-pack', 'Apple', 'Four Bluetooth trackers for finding your things.', NULL, 1049.00, 19, 0),
    (45, 5, 'PowerCore 10000 Power Bank', 'Anker', '10000 mAh portable power bank.', NULL, 249.00, 14, 0),
    (46, 5, 'mStand Laptop Stand', 'Rain Design', 'Aluminium stand that raises a laptop to eye level.', NULL, 499.00, 9, 0),
    (47, 5, 'MagSafe Charger 1 m', 'Apple', 'Magnetic wireless charger for iPhone.', NULL, 349.00, 7, 0),
    (48, 5, 'Extreme Portable SSD 1TB', 'SanDisk', '1 TB rugged portable USB-C SSD.', NULL, 999.00, 11, 0);

-- We set the ids by hand above, so move the id counters past them.
-- Otherwise the next INSERT without an id would fail with a duplicate key.
SELECT setval('category_category_id_seq', (SELECT MAX(category_id) FROM category));
SELECT setval('product_product_id_seq', (SELECT MAX(product_id) FROM product));

-- password_hash values are placeholders, not real hashes
-- Passwords are BCrypt hashes. Every test account logs in with: password123
INSERT INTO customer (first_name, last_name, username, password, street, city, postal_code, date_of_birth, gender, age) VALUES
    ('Anna', 'Nowak', 'AnnaNo', '$2a$10$0b4D1PgJU41cxvg.Wfi.gutSGIV2W6SlRRbnkw4J6ZHbrtrN2fb5y', 'Banegaardsgade 2', 'Horsens', '8700', '2000-01-01', 'Female', 26),
    ('Jonas', 'Hansen', 'JonasHa', '$2a$10$qQdcB9/YsFaz7XwJCV2V.O0hRuVNmA4IXzTCqwjixxEeaCEgrDE0i', 'Banegaardsgade 2', 'Horsens', '8700', '2000-01-01', 'Female', 26);

INSERT INTO employee (first_name, last_name, username, password) VALUES
    ('Mette', 'Larsen', 'mette@viahardware.dk', '$2a$10$nF4UpuxzaTVZE2/hjzRcD.Sy7FA6Ge1wXY7RYQBsfNYSyBIw4H2ZO');
