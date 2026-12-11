DROP SCHEMA IF EXISTS viahardware CASCADE;
CREATE SCHEMA viahardware;
SET search_path TO viahardware;

CREATE TABLE category
(
    category_id SERIAL PRIMARY KEY,
    name        VARCHAR(50) NOT NULL UNIQUE,
    CONSTRAINT category_name_not_blank CHECK (TRIM(name) <> '')
);

CREATE TABLE product
(
    product_id  SERIAL PRIMARY KEY,
    category_id INT            NOT NULL REFERENCES category (category_id) ON DELETE RESTRICT,
    name        VARCHAR(100)   NOT NULL UNIQUE,
    brand       VARCHAR(50)    NOT NULL,
    description VARCHAR(500),
    image_url   VARCHAR(300),
    image_source VARCHAR(300),   -- web page the picture comes from, shown under it
    price       NUMERIC(10, 2) NOT NULL,
    stock       INT            NOT NULL DEFAULT 0,
    reserved    INT            NOT NULL DEFAULT 0,
    CONSTRAINT product_name_not_blank CHECK (TRIM(name) <> ''),
    CONSTRAINT product_price_positive CHECK (price > 0),
    CONSTRAINT product_stock_not_negative CHECK (stock >= 0),
    CONSTRAINT product_reserved_valid CHECK (reserved >= 0 AND reserved <= stock)
);

-- Detailed specification of a product: one row per line (name + value)
CREATE TABLE product_specification
(
    product_id INT          NOT NULL REFERENCES product (product_id) ON DELETE CASCADE,
    position   INT          NOT NULL, -- order the rows are shown in on the details page
    name       VARCHAR(50)  NOT NULL, -- e.g. 'Screen size'
    value      VARCHAR(200) NOT NULL, -- e.g. '27 inch'
    PRIMARY KEY (product_id, position),
    CONSTRAINT spec_name_not_blank CHECK (TRIM(name) <> ''),
    CONSTRAINT spec_value_not_blank CHECK (TRIM(value) <> '')
);

CREATE TABLE customer
(
    customer_id   SERIAL PRIMARY KEY,
    first_name    VARCHAR(50)  NOT NULL,
    last_name     VARCHAR(50)  NOT NULL,
    username      VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    street        VARCHAR(100),
    city          VARCHAR(50),
    postal_code   VARCHAR(10),
    date_of_birth DATE,
    gender        VARCHAR(20),
    age           INT
);

CREATE TABLE employee
(
    employee_id   SERIAL PRIMARY KEY,
    first_name    VARCHAR(50)  NOT NULL,
    last_name     VARCHAR(50)  NOT NULL,
    username      VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL
);

CREATE TABLE orders
(
    order_id         SERIAL PRIMARY KEY,
    customer_id      INT          NOT NULL REFERENCES customer (customer_id) ON DELETE RESTRICT,
    handled_by       INT          REFERENCES employee (employee_id) ON DELETE SET NULL,
    order_date       TIMESTAMP    NOT NULL DEFAULT NOW(),
    status           VARCHAR(20)  NOT NULL DEFAULT 'Pending',
    pickup_time      TIMESTAMP    NOT NULL, -- click and collect only: every order is picked up in the shop
    decline_reason   VARCHAR(200),
    CONSTRAINT orders_valid_status CHECK (status IN ('Pending', 'Accepted', 'Declined', 'Completed', 'Cancelled')),
    CONSTRAINT orders_pickup_after_order CHECK (pickup_time >= order_date),
    CONSTRAINT orders_reason_only_when_declined CHECK (decline_reason IS NULL OR status = 'Declined')
);

CREATE TABLE order_item
(
    order_id   INT            NOT NULL REFERENCES orders (order_id) ON DELETE CASCADE,
    product_id INT            NOT NULL REFERENCES product (product_id) ON DELETE RESTRICT,
    quantity   INT            NOT NULL,
    unit_price NUMERIC(10, 2) NOT NULL,
    PRIMARY KEY (order_id, product_id),
    CONSTRAINT order_item_quantity_positive CHECK (quantity > 0),
    CONSTRAINT order_item_price_positive CHECK (unit_price > 0)
);

CREATE INDEX idx_product_category ON product (category_id);
CREATE INDEX idx_orders_customer ON orders (customer_id);
CREATE INDEX idx_orders_date ON orders (order_date);
CREATE INDEX idx_orders_status ON orders (status);
