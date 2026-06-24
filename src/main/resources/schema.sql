-- ============================================================
-- 购物智析数据平台 - MySQL 建表脚本
-- 使用方式：
--   1) 先登录本地 MySQL：mysql -u root -p
--   2) 执行：source schema.sql;  （本脚本会自动建库 + 建表）
--   3) 然后启动 Spring Boot 应用，DataInitializer 会自动把
--      shopping_behavior_updated.csv 导入下列三张表（仅在空表时导入）。
-- ============================================================

CREATE DATABASE IF NOT EXISTS shopping_ai
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE shopping_ai;

-- ------------------------------------------------------------
-- 客户维度表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS customers (
    customer_id         INT          NOT NULL COMMENT '客户编号(来自CSV的Customer ID)',
    age                 INT          NOT NULL COMMENT '年龄',
    gender              VARCHAR(20)  NOT NULL COMMENT '性别(男/女)',
    location            VARCHAR(80)  NOT NULL COMMENT '地区(美国州名中文翻译)',
    subscription_status VARCHAR(10)  NOT NULL COMMENT '是否订阅会员(是/否)',
    PRIMARY KEY (customer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='客户维度表';

-- ------------------------------------------------------------
-- 商品维度表
-- 商品按 (名称+品类+尺码+颜色) 去重，product_id 自增作为代理主键
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS products (
    product_id  INT            NOT NULL AUTO_INCREMENT COMMENT '商品代理主键',
    item_name   VARCHAR(80)    NOT NULL COMMENT '商品名称(中文)',
    category    VARCHAR(40)    NOT NULL COMMENT '品类(服装/鞋履/外套/配饰)',
    size        VARCHAR(20)    NOT NULL COMMENT '尺码(小码/中码/大码/加大码)',
    color       VARCHAR(40)    NOT NULL COMMENT '颜色(中文)',
    price       DECIMAL(10,2)  NOT NULL DEFAULT 59.00 COMMENT '商品售价(美元)',
    stock       INT            NOT NULL DEFAULT 100   COMMENT '库存数量',
    description VARCHAR(500)            DEFAULT ''    COMMENT '商品描述',
    PRIMARY KEY (product_id),
    UNIQUE KEY uk_product (item_name, category, size, color)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='商品维度表';

-- ------------------------------------------------------------
-- 购买事实表
-- 一条记录 = 一次购买行为，关联客户与商品
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS purchases (
    purchase_id           INT           NOT NULL AUTO_INCREMENT COMMENT '购买记录主键',
    customer_id           INT           NOT NULL COMMENT '客户编号',
    product_id            INT           NOT NULL COMMENT '商品编号',
    amount                DECIMAL(10,2) NOT NULL COMMENT '购买金额(美元)',
    season                VARCHAR(20)   NOT NULL COMMENT '季节(春/夏/秋/冬)',
    review_rating         DECIMAL(3,1)  NOT NULL COMMENT '评价评分(2.5-5.0)',
    shipping_type         VARCHAR(40)   NOT NULL COMMENT '配送方式',
    discount_applied      VARCHAR(10)   NOT NULL COMMENT '是否享受折扣(是/否)',
    promo_code_used       VARCHAR(10)   NOT NULL COMMENT '是否使用促销码(是/否)',
    previous_purchases    INT           NOT NULL COMMENT '历史购买次数',
    payment_method        VARCHAR(40)   NOT NULL COMMENT '支付方式',
    frequency_of_purchases VARCHAR(40)  NOT NULL COMMENT '购买频率',
    PRIMARY KEY (purchase_id),
    KEY idx_purchases_customer (customer_id),
    KEY idx_purchases_product  (product_id),
    KEY idx_purchases_category_lookup (product_id),
    CONSTRAINT fk_purchases_customer FOREIGN KEY (customer_id)
        REFERENCES customers(customer_id),
    CONSTRAINT fk_purchases_product FOREIGN KEY (product_id)
        REFERENCES products(product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='购买事实表';

-- ------------------------------------------------------------
-- 订单表（真实下单入库）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS orders (
    order_id    BIGINT       NOT NULL AUTO_INCREMENT COMMENT '订单主键',
    order_no    VARCHAR(32)  NOT NULL              COMMENT '订单号',
    customer_id INT          NOT NULL              COMMENT '下单客户编号',
    total_amount DECIMAL(12,2) NOT NULL            COMMENT '订单总金额(美元)',
    status      VARCHAR(20)  NOT NULL DEFAULT '已下单' COMMENT '订单状态',
    carrier     VARCHAR(60)           DEFAULT NULL COMMENT '物流公司',
    tracking_no VARCHAR(80)           DEFAULT NULL COMMENT '运单号',
    ship_note   VARCHAR(255)          DEFAULT NULL COMMENT '发货备注',
    shipped_at  DATETIME              DEFAULT NULL COMMENT '发货时间',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (order_id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_orders_customer (customer_id),
    CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id)
        REFERENCES customers(customer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='订单表';

-- ------------------------------------------------------------
-- 订单明细表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS order_items (
    item_id    BIGINT        NOT NULL AUTO_INCREMENT COMMENT '明细主键',
    order_id   BIGINT        NOT NULL              COMMENT '所属订单编号',
    product_id INT           NOT NULL              COMMENT '商品编号',
    quantity   INT           NOT NULL DEFAULT 1    COMMENT '购买数量',
    unit_price DECIMAL(10,2) NOT NULL              COMMENT '商品单价(美元)',
    PRIMARY KEY (item_id),
    KEY idx_order_items_order (order_id),
    KEY idx_order_items_product (product_id),
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id)
        REFERENCES orders(order_id),
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id)
        REFERENCES products(product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='订单明细表';

-- ------------------------------------------------------------
-- 系统用户表（登录鉴权）
-- role: ADMIN=管理员, USER=普通用户
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_users (
    user_id     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户主键',
    username    VARCHAR(50)  NOT NULL              COMMENT '登录账号',
    password    VARCHAR(100) NOT NULL              COMMENT 'BCrypt 加密密码',
    role        VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT '角色 ADMIN/USER',
    nickname    VARCHAR(50)           DEFAULT '' COMMENT '昵称',
    customer_id INT                   DEFAULT NULL COMMENT '关联客户编号(可选)',
    status      TINYINT      NOT NULL DEFAULT 1   COMMENT '1启用 0禁用',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_username (username),
    KEY idx_sys_users_customer (customer_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='系统用户表';

-- ------------------------------------------------------------
-- 商品图片表（封面）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS product_images (
    image_id    BIGINT       NOT NULL AUTO_INCREMENT COMMENT '图片主键',
    product_id  INT          NOT NULL              COMMENT '商品编号',
    file_name   VARCHAR(120) NOT NULL              COMMENT '原始文件名',
    file_path   VARCHAR(255) NOT NULL              COMMENT '访问路径',
    is_cover    TINYINT      NOT NULL DEFAULT 1    COMMENT '是否封面 1是',
    sort_order  INT          NOT NULL DEFAULT 0    COMMENT '排序',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (image_id),
    KEY idx_product_images_product (product_id),
    CONSTRAINT fk_product_images_product FOREIGN KEY (product_id)
        REFERENCES products(product_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='商品图片表';
