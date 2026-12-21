USE perf_lab;

-- Baseline schema: primary keys + genuine business-unique keys ONLY.
-- No secondary indexes and no FOREIGN KEY constraints (see notes).

CREATE TABLE customers (
                           id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
                           full_name   VARCHAR(100)  NOT NULL,
                           email       VARCHAR(150)  NOT NULL,
                           phone       VARCHAR(15),
                           city        VARCHAR(50)   NOT NULL,
                           state       VARCHAR(50)   NOT NULL,
                           tier        VARCHAR(10)   NOT NULL,              -- BRONZE / SILVER / GOLD
                           is_active   TINYINT(1)    NOT NULL DEFAULT 1,
                           created_at  DATETIME      NOT NULL,
                           UNIQUE KEY uk_customers_email (email)
) ENGINE=InnoDB;

CREATE TABLE products (
                          id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
                          sku         VARCHAR(20)   NOT NULL,
                          name        VARCHAR(150)  NOT NULL,
                          category    VARCHAR(50)   NOT NULL,
                          brand       VARCHAR(50)   NOT NULL,
                          price       DECIMAL(10,2) NOT NULL,
                          is_active   TINYINT(1)    NOT NULL DEFAULT 1,
                          created_at  DATETIME      NOT NULL,
                          UNIQUE KEY uk_products_sku (sku)
) ENGINE=InnoDB;

CREATE TABLE orders (
                        id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
                        customer_id     BIGINT UNSIGNED NOT NULL,
                        order_date      DATETIME        NOT NULL,
                        status          VARCHAR(20)     NOT NULL,        -- PENDING/SHIPPED/DELIVERED/CANCELLED
                        payment_method  VARCHAR(20)     NOT NULL,        -- UPI/CARD/COD/NETBANKING
                        shipping_city   VARCHAR(50)     NOT NULL,
                        shipping_state  VARCHAR(50)     NOT NULL,
                        total_amount    DECIMAL(12,2)   NOT NULL,
                        updated_at      DATETIME        NOT NULL
) ENGINE=InnoDB;

CREATE TABLE order_items (
                             id          BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
                             order_id    BIGINT UNSIGNED NOT NULL,
                             product_id  BIGINT UNSIGNED NOT NULL,
                             quantity    INT             NOT NULL,
                             unit_price  DECIMAL(10,2)   NOT NULL,
                             discount    DECIMAL(10,2)   NOT NULL DEFAULT 0
) ENGINE=InnoDB;

CREATE TABLE invoices (
                          id           BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
                          order_id     BIGINT UNSIGNED NOT NULL,
                          invoice_no   VARCHAR(20)     NOT NULL,           -- e.g. 'INV2025000123'
                          invoice_date DATE            NOT NULL,
                          due_date     DATE            NOT NULL,
                          amount       DECIMAL(12,2)   NOT NULL,
                          tax_amount   DECIMAL(12,2)   NOT NULL,
                          status       VARCHAR(10)     NOT NULL,           -- PAID / UNPAID / OVERDUE
                          paid_at      DATETIME        NULL,
                          UNIQUE KEY uk_invoices_invoice_no (invoice_no)
) ENGINE=InnoDB;