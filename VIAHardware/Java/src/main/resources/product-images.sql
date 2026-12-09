-- Sets the product photos (and where each photo comes from) in a database that was filled
-- before the photos existed. Run it by hand once (IntelliJ/DataGrip: open the file, pick the
-- postgres database, Run). A fresh database does not need it: schema.sql has the image_source
-- column and test-data.sql already sets both columns.
-- The photos are in Blazor/wwwroot/images/products.
SET search_path TO viahardware;

ALTER TABLE product ADD COLUMN IF NOT EXISTS image_source VARCHAR(300);

UPDATE product SET image_url = NULL, image_source = NULL;

UPDATE product SET image_url = '/images/products/1.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Red_KitchenAid_Artisan.jpg' WHERE product_id = 1;
UPDATE product SET image_url = '/images/products/2.jpg', image_source = 'https://www.usa.philips.com/c-p/HD9650_90/premium-airfryer-xxl' WHERE product_id = 2;
UPDATE product SET image_url = '/images/products/3.png', image_source = 'https://www.breville.com/ca/en/products/nespresso/bnv550.html' WHERE product_id = 3;
UPDATE product SET image_url = '/images/products/4.jpg', image_source = 'https://www.smeg.com/ie/products/TSF01PBUK' WHERE product_id = 4;
UPDATE product SET image_url = '/images/products/5.jpg', image_source = 'https://www.smeg.com/ie/products/KLF04PBUK' WHERE product_id = 5;
UPDATE product SET image_url = '/images/products/6.jpg', image_source = 'https://www.vitamix.com/us/en_us/shop/e310' WHERE product_id = 6;
UPDATE product SET image_url = '/images/products/7.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Thermomix_TM6_Vorwerk.jpg' WHERE product_id = 7;
UPDATE product SET image_url = '/images/products/8.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Instant_Pot_(49907000991).jpg' WHERE product_id = 8;
UPDATE product SET image_url = '/images/products/9.jpg', image_source = 'https://www.lg.com/uk/tvs-soundbars/oled-evo/oled55c44la/' WHERE product_id = 9;
UPDATE product SET image_url = '/images/products/10.png', image_source = 'https://www.sonos.com/en-us/shop/beam-black' WHERE product_id = 10;
UPDATE product SET image_url = '/images/products/11.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Philips_Hue_hub_and_2_bulbs.jpg' WHERE product_id = 11;
UPDATE product SET image_url = '/images/products/12.jpg', image_source = 'https://www.richersounds.com/samsung-the-frame-qe55ls03d/' WHERE product_id = 12;
UPDATE product SET image_url = '/images/products/13.png', image_source = 'https://www.sonos.com/en-us/shop/era-100-black' WHERE product_id = 13;
UPDATE product SET image_url = '/images/products/14.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Apple_TV_4K_and_Siri_Remote.jpg' WHERE product_id = 14;
UPDATE product SET image_url = '/images/products/15.jpg', image_source = 'https://www.gamestop.com/consoles-hardware/playstation-5/consoles/products/sony-playstation-5-slim-console-1tb-disc-edition/402379.html' WHERE product_id = 15;
UPDATE product SET image_url = '/images/products/16.jpg', image_source = 'https://usa.yamaha.com/audio/home-audio/products/av-receivers-amps/rx-v4a/' WHERE product_id = 16;
UPDATE product SET image_url = '/images/products/17.png', image_source = 'https://www.dell.com/en-us/shop/dell-ultrasharp-27-4k-usb-c-hub-monitor-u2723qe/apd/210-bdpf/' WHERE product_id = 17;
UPDATE product SET image_url = '/images/products/18.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Logitech_MX_Keys_YR0073_Wireless_Keyboard.jpg' WHERE product_id = 18;
UPDATE product SET image_url = '/images/products/19.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:SAMSUNG_M.2_NVMe_SSD_990_PRO_4TB.jpg' WHERE product_id = 19;
UPDATE product SET image_url = '/images/products/20.png', image_source = 'https://www.asus.com/uk/motherboards-components/graphics-cards/dual/dual-rtx4070s-o12g/' WHERE product_id = 20;
UPDATE product SET image_url = '/images/products/21.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:AMD@5nmCCD(6nmIOD)@Zen4@Raphael@Ryzen_7_7800X3D@100-000000910_BS_2312PGY_9LW3390030138_DSCx01.jpg' WHERE product_id = 21;
UPDATE product SET image_url = '/images/products/22.png', image_source = 'https://www.corsair.com/us/en/p/memory/cmk32gx5m2b6000c36/vengeance-32gb-2x16gb-ddr5-dram-6000mhz-c36-memory-kit-black-cmk32gx5m2b6000c36' WHERE product_id = 22;
UPDATE product SET image_url = '/images/products/23.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Logitech_Pro_X_Superlight_2_sample_20231216.jpg' WHERE product_id = 23;
UPDATE product SET image_url = '/images/products/24.png', image_source = 'https://www.logitech.com/en-us/business/shop/p/brio-4k-hdr-webcam.960-001105' WHERE product_id = 24;
UPDATE product SET image_url = '/images/products/25.jpg', image_source = 'https://www.philips.co.uk/c-p/HF3520_01/wake-up-light' WHERE product_id = 25;
UPDATE product SET image_url = '/images/products/26.jpg', image_source = 'https://www.dyson.com/air-treatment/air-purifiers/purifier-cool-tp07/white-silver' WHERE product_id = 26;
UPDATE product SET image_url = '/images/products/27.jpg', image_source = 'https://www.withings.com/en-uk/products/sleep-analyzer' WHERE product_id = 27;
UPDATE product SET image_url = '/images/products/28.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Amazon_Echo_Dot_5th_Generation_With_Clock.jpg' WHERE product_id = 28;
UPDATE product SET image_url = '/images/products/29.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Amazon_Kindle_Paperwhite_5_Eleventh_Generation_(C2V2L3)_6-inch_e-reader.jpg' WHERE product_id = 29;
UPDATE product SET image_url = '/images/products/30.png', image_source = 'https://www.mi.com/uk/product/xiaomi-smart-air-purifier-4-compact/' WHERE product_id = 30;
UPDATE product SET image_url = '/images/products/31.jpg', image_source = 'https://byloftie.com/products/loftie-clock' WHERE product_id = 31;
UPDATE product SET image_url = '/images/products/32.webp', image_source = 'https://www.philips-hue.com/en-gb/p/hue-white-and-colour-ambiance-hue-go-portable-table-lamp/8719514404595' WHERE product_id = 32;
UPDATE product SET image_url = '/images/products/33.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:IKEA_SITTBRUNN_USB_C_TO_C_CABLE.jpg' WHERE product_id = 33;
UPDATE product SET image_url = '/images/products/34.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:HDMI_Cable_1.JPG' WHERE product_id = 34;
UPDATE product SET image_url = '/images/products/35.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:CAT8_Ethernet_Cable-0319.jpg' WHERE product_id = 35;
UPDATE product SET image_url = '/images/products/36.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Lightning_connector.jpg' WHERE product_id = 36;
UPDATE product SET image_url = '/images/products/37.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Displayport-cable.jpg' WHERE product_id = 37;
UPDATE product SET image_url = '/images/products/38.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Thunderbolt_3_connector_and_cable_of_Macbook_Air_2020_(M1)_-_1.jpg' WHERE product_id = 38;
UPDATE product SET image_url = '/images/products/39.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:USB-C_cable_2017_A.jpg' WHERE product_id = 39;
UPDATE product SET image_url = '/images/products/40.jpg', image_source = 'https://www.belkin.com/p/displayport-to-hdmi-cable-m%2Fm-4k/F2CD001b06-E.html' WHERE product_id = 40;
UPDATE product SET image_url = '/images/products/42.png', image_source = 'https://commons.wikimedia.org/wiki/File:USB_C_Hub.png' WHERE product_id = 42;
UPDATE product SET image_url = '/images/products/43.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Logitech_MX_Master_3S_HS05.jpg' WHERE product_id = 43;
UPDATE product SET image_url = '/images/products/44.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Apple_AirTag_(51334123725).jpg' WHERE product_id = 44;
UPDATE product SET image_url = '/images/products/45.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Anker_power_bank_and_cable.jpg' WHERE product_id = 45;
UPDATE product SET image_url = '/images/products/46.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:Rain_Design_M_Stand_under_MacBook,_along_with_Yamaha_HS50M_on_stand_(2014-11-24_21.38.58_by_c-g.).jpg' WHERE product_id = 46;
UPDATE product SET image_url = '/images/products/47.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:MagSafe_and_USB-C_Cable_Charger_for_iPhone.jpg' WHERE product_id = 47;
UPDATE product SET image_url = '/images/products/48.jpg', image_source = 'https://commons.wikimedia.org/wiki/File:SanDisk_Extreme_Portable_SSD_1_TB_-_front_view.jpg' WHERE product_id = 48;
