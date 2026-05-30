DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS loyality_data;

CREATE TABLE loyality_data (
    product_sku BIGINT NOT NULL PRIMARY KEY,
    loyality_data VARCHAR(120) NOT NULL
);

CREATE TABLE products (
    product_id BIGINT NOT NULL PRIMARY KEY,
    product_sku BIGINT NOT NULL UNIQUE,
    product_name VARCHAR(120) NOT NULL,
    product_amount BIGINT NOT NULL,
    product_data VARCHAR(255),
    loyality_data VARCHAR(120),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
