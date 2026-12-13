-- Local ERP order/stock query demo. Select a Ruoyi test schema before sourcing.
-- Fixtures belong to tenant 1. Existing rows are preserved on duplicate keys.
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS erp_product_category (
    id BIGINT NOT NULL AUTO_INCREMENT,
    parent_id BIGINT,
    name VARCHAR(255),
    code VARCHAR(255),
    sort INT,
    status INT,
    tenant_id BIGINT NOT NULL,
    creator VARCHAR(64) NOT NULL DEFAULT '',
    updater VARCHAR(64) NOT NULL DEFAULT '',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted BIT(1) NOT NULL DEFAULT b'0',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS erp_product_unit (
    id BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(255),
    `status` INT,
    tenant_id BIGINT NOT NULL,
    creator VARCHAR(64) NOT NULL DEFAULT '',
    updater VARCHAR(64) NOT NULL DEFAULT '',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted BIT(1) NOT NULL DEFAULT b'0',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS erp_product (
    id BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(255),
    `bar_code` VARCHAR(255),
    `category_id` BIGINT,
    `unit_id` BIGINT,
    `status` INT,
    `standard` VARCHAR(255),
    `remark` TEXT,
    `expiry_day` INT,
    `weight` DECIMAL(24,6),
    `purchase_price` DECIMAL(24,6),
    `sale_price` DECIMAL(24,6),
    `min_price` DECIMAL(24,6),
    tenant_id BIGINT NOT NULL,
    creator VARCHAR(64) NOT NULL DEFAULT '',
    updater VARCHAR(64) NOT NULL DEFAULT '',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted BIT(1) NOT NULL DEFAULT b'0',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS erp_customer (
    id BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(255),
    `contact` VARCHAR(255),
    `mobile` VARCHAR(255),
    `telephone` VARCHAR(255),
    `email` VARCHAR(255),
    `fax` VARCHAR(255),
    `remark` TEXT,
    `status` INT,
    `sort` INT,
    `tax_no` VARCHAR(255),
    `tax_percent` DECIMAL(24,6),
    `bank_name` VARCHAR(255),
    `bank_account` VARCHAR(255),
    `bank_address` VARCHAR(255),
    tenant_id BIGINT NOT NULL,
    creator VARCHAR(64) NOT NULL DEFAULT '',
    updater VARCHAR(64) NOT NULL DEFAULT '',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted BIT(1) NOT NULL DEFAULT b'0',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS erp_warehouse (
    id BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(255),
    `address` VARCHAR(255),
    `sort` BIGINT,
    `remark` TEXT,
    `principal` VARCHAR(255),
    `warehouse_price` DECIMAL(24,6),
    `truckage_price` DECIMAL(24,6),
    `status` INT,
    `default_status` BIT(1),
    tenant_id BIGINT NOT NULL,
    creator VARCHAR(64) NOT NULL DEFAULT '',
    updater VARCHAR(64) NOT NULL DEFAULT '',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted BIT(1) NOT NULL DEFAULT b'0',
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS erp_sale_order (
    id BIGINT NOT NULL AUTO_INCREMENT,
    `no` VARCHAR(255),
    `status` INT,
    `customer_id` BIGINT,
    `account_id` BIGINT,
    `sale_user_id` BIGINT,
    `order_time` DATETIME,
    `total_count` DECIMAL(24,6),
    `total_price` DECIMAL(24,6),
    `total_product_price` DECIMAL(24,6),
    `total_tax_price` DECIMAL(24,6),
    `discount_percent` DECIMAL(24,6),
    `discount_price` DECIMAL(24,6),
    `deposit_price` DECIMAL(24,6),
    `file_url` TEXT,
    `remark` TEXT,
    `out_count` DECIMAL(24,6),
    `return_count` DECIMAL(24,6),
    tenant_id BIGINT NOT NULL,
    creator VARCHAR(64) NOT NULL DEFAULT '',
    updater VARCHAR(64) NOT NULL DEFAULT '',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted BIT(1) NOT NULL DEFAULT b'0',
    PRIMARY KEY (id),
    UNIQUE KEY uk_demo_order_no (tenant_id, `no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS erp_sale_order_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    `order_id` BIGINT,
    `product_id` BIGINT,
    `product_unit_id` BIGINT,
    `product_price` DECIMAL(24,6),
    `count` DECIMAL(24,6),
    `total_price` DECIMAL(24,6),
    `tax_percent` DECIMAL(24,6),
    `tax_price` DECIMAL(24,6),
    `remark` TEXT,
    `out_count` DECIMAL(24,6),
    `return_count` DECIMAL(24,6),
    tenant_id BIGINT NOT NULL,
    creator VARCHAR(64) NOT NULL DEFAULT '',
    updater VARCHAR(64) NOT NULL DEFAULT '',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted BIT(1) NOT NULL DEFAULT b'0',
    PRIMARY KEY (id),
    KEY idx_demo_order (tenant_id, order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS erp_stock (
    id BIGINT NOT NULL AUTO_INCREMENT,
    `product_id` BIGINT,
    `warehouse_id` BIGINT,
    `count` DECIMAL(24,6),
    tenant_id BIGINT NOT NULL,
    creator VARCHAR(64) NOT NULL DEFAULT '',
    updater VARCHAR(64) NOT NULL DEFAULT '',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted BIT(1) NOT NULL DEFAULT b'0',
    PRIMARY KEY (id),
    UNIQUE KEY uk_demo_stock (tenant_id, product_id, warehouse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

START TRANSACTION;

INSERT INTO erp_product_unit (tenant_id, id,name,status) VALUES
    (1,990001,'件',0)
ON DUPLICATE KEY UPDATE id = erp_product_unit.id;

INSERT INTO erp_product_category (tenant_id, id, parent_id, name, code, sort, status) VALUES
    (1, 990001, 0, '演示分类', 'DEMO', 1, 0)
ON DUPLICATE KEY UPDATE id = erp_product_category.id;

INSERT INTO erp_product (tenant_id, id, name, bar_code, category_id, unit_id, status, sale_price) VALUES
    (1, 990001, '演示商品 A', 'DEMO-SKU-A', 990001, 990001, 0, 25),
    (1, 990002, '演示商品 B', 'DEMO-SKU-B', 990001, 990001, 0, 25),
    (1, 990003, '演示商品 C', 'DEMO-SKU-C', 990001, 990001, 0, 30),
    (1, 990004, '演示商品 D', 'DEMO-SKU-D', 990001, 990001, 0, 40),
    (1, 990005, '演示商品 E', 'DEMO-SKU-E', 990001, 990001, 0, 15)
ON DUPLICATE KEY UPDATE id = erp_product.id;

INSERT INTO erp_customer (tenant_id, id,name,status,sort) VALUES
    (1,990001,'演示客户',0,1)
ON DUPLICATE KEY UPDATE id = erp_customer.id;

INSERT INTO erp_warehouse (tenant_id, id,name,sort,status,default_status) VALUES
    (1,990001,'演示仓库',1,0,0),
    (1,990002,'备用仓库',2,0,0)
ON DUPLICATE KEY UPDATE id = erp_warehouse.id;

INSERT INTO erp_sale_order (tenant_id, id,`no`,status,customer_id,order_time,total_count,total_price,total_product_price,total_tax_price,discount_percent,discount_price,deposit_price,out_count,return_count) VALUES
    (1,990001,'DEMO-SO-001',20,990001,NOW(),10,250,250,0,0,0,0,4,0),
    (1,990002,'DEMO-SO-002',20,990001,NOW(),10,250,250,0,0,0,0,4,0),
    (1,990003,'DEMO-SO-003',20,990001,NOW(),12,410,410,0,0,0,0,3,0),
    (1,990004,'DEMO-SO-004',20,990001,NOW(),2,30,30,0,0,0,0,0,0)
ON DUPLICATE KEY UPDATE id = erp_sale_order.id;

INSERT INTO erp_sale_order_items (tenant_id, id,order_id,product_id,product_unit_id,product_price,`count`,total_price,tax_percent,tax_price,out_count,return_count) VALUES
    (1,990001,990001,990001,990001,25,10,250,0,0,4,0),
    (1,990002,990002,990002,990001,25,10,250,0,0,4,0),
    (1,990003,990003,990003,990001,30,4,120,0,0,1,0),
    (1,990004,990003,990003,990001,30,3,90,0,0,1,0),
    (1,990005,990003,990004,990001,40,5,200,0,0,1,0),
    (1,990006,990004,990005,990001,15,2,30,0,0,0,0)
ON DUPLICATE KEY UPDATE id = erp_sale_order_items.id;

INSERT INTO erp_stock (tenant_id, id,product_id,warehouse_id,`count`) VALUES
    (1,990001,990001,990001,12),
    (1,990002,990002,990001,3),
    (1,990003,990003,990001,2),
    (1,990004,990004,990001,5),
    (1,990005,990005,990001,0),
    (1,990006,990001,990002,4),
    (1,990007,990002,990002,8),
    (1,990008,990003,990002,4),
    (1,990009,990004,990002,1),
    (1,990010,990005,990002,4)
ON DUPLICATE KEY UPDATE id = erp_stock.id;

COMMIT;

SELECT o.no, p.name AS product, w.name AS warehouse,
       GREATEST(SUM(i.`count`) - SUM(i.out_count), 0) AS pending_quantity,
       s.`count` AS book_stock,
       GREATEST(GREATEST(SUM(i.`count`) - SUM(i.out_count), 0) - s.`count`, 0) AS shortage
FROM erp_sale_order o
JOIN erp_sale_order_items i ON i.order_id = o.id AND i.tenant_id = o.tenant_id AND i.deleted = b'0'
JOIN erp_product p ON p.id = i.product_id AND p.tenant_id = o.tenant_id AND p.deleted = b'0'
JOIN erp_stock s ON s.product_id = i.product_id AND s.tenant_id = o.tenant_id AND s.deleted = b'0'
JOIN erp_warehouse w ON w.id = s.warehouse_id AND w.tenant_id = o.tenant_id AND w.deleted = b'0'
WHERE o.no IN ('DEMO-SO-001', 'DEMO-SO-002', 'DEMO-SO-003', 'DEMO-SO-004')
  AND o.tenant_id = 1 AND o.deleted = b'0' AND w.id IN (990001, 990002)
GROUP BY o.no, p.id, p.name, w.id, w.name, s.`count`
ORDER BY o.no, p.id, w.id;
