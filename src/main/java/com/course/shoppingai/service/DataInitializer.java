package com.course.shoppingai.service;

import com.course.shoppingai.entity.SysUser;
import com.course.shoppingai.mapper.UserMapper;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private static final Map<String, String> ITEM_NAMES = Map.ofEntries(
            Map.entry("Blouse", "上衣"), Map.entry("Sweater", "毛衣"), Map.entry("Jeans", "牛仔裤"),
            Map.entry("Sandals", "凉鞋"), Map.entry("Sneakers", "运动鞋"), Map.entry("Shirt", "衬衫"),
            Map.entry("Shorts", "短裤"), Map.entry("Coat", "大衣"), Map.entry("Handbag", "手提包"),
            Map.entry("Shoes", "鞋子"), Map.entry("Dress", "连衣裙"), Map.entry("Skirt", "半身裙"),
            Map.entry("Sunglasses", "太阳镜"), Map.entry("Pants", "长裤"), Map.entry("Jewelry", "首饰"),
            Map.entry("Hoodie", "连帽衫"), Map.entry("Belt", "腰带"), Map.entry("Backpack", "双肩包"),
            Map.entry("Gloves", "手套"), Map.entry("Scarf", "围巾"), Map.entry("Hat", "帽子"),
            Map.entry("T-shirt", "短袖衫"), Map.entry("Boots", "靴子"), Map.entry("Socks", "袜子"),
            Map.entry("Jacket", "夹克")
    );
    private static final Map<String, String> CATEGORIES = Map.of(
            "Clothing", "服装", "Footwear", "鞋履", "Outerwear", "外套", "Accessories", "配饰"
    );
    private static final Map<String, String> SIZES = Map.of("S", "小码", "M", "中码", "L", "大码", "XL", "加大码");
    private static final Map<String, String> COLORS = Map.ofEntries(
            Map.entry("Gray", "灰色"), Map.entry("Maroon", "栗色"), Map.entry("Turquoise", "青绿色"),
            Map.entry("White", "白色"), Map.entry("Charcoal", "炭灰色"), Map.entry("Silver", "银色"),
            Map.entry("Pink", "粉色"), Map.entry("Purple", "紫色"), Map.entry("Olive", "橄榄色"),
            Map.entry("Gold", "金色"), Map.entry("Violet", "紫罗兰色"), Map.entry("Teal", "蓝绿色"),
            Map.entry("Lavender", "薰衣草色"), Map.entry("Black", "黑色"), Map.entry("Green", "绿色"),
            Map.entry("Peach", "桃色"), Map.entry("Red", "红色"), Map.entry("Cyan", "青色"),
            Map.entry("Brown", "棕色"), Map.entry("Beige", "米色"), Map.entry("Orange", "橙色"),
            Map.entry("Indigo", "靛蓝色"), Map.entry("Yellow", "黄色"), Map.entry("Magenta", "品红色"),
            Map.entry("Blue", "蓝色")
    );
    private static final Map<String, String> SEASONS = Map.of("Spring", "春季", "Summer", "夏季", "Fall", "秋季", "Winter", "冬季");
    private static final Map<String, String> GENDERS = Map.of("Male", "男", "Female", "女");
    private static final Map<String, String> YES_NO = Map.of("Yes", "是", "No", "否");
    private static final Map<String, String> PAYMENTS = Map.of(
            "PayPal", "贝宝", "Credit Card", "信用卡", "Cash", "现金",
            "Debit Card", "借记卡", "Venmo", "电子钱包", "Bank Transfer", "银行转账"
    );
    private static final Map<String, String> SHIPPING = Map.of(
            "Express", "快速配送", "Free Shipping", "包邮", "Next Day Air", "次日达",
            "Standard", "标准配送", "2-Day Shipping", "两日达", "Store Pickup", "门店自提"
    );
    private static final Map<String, String> FREQUENCY = Map.ofEntries(
            Map.entry("Weekly", "每周"), Map.entry("Fortnightly", "每两周"), Map.entry("Bi-Weekly", "双周"),
            Map.entry("Monthly", "每月"), Map.entry("Quarterly", "每季度"), Map.entry("Every 3 Months", "每三个月"),
            Map.entry("Annually", "每年")
    );
    private static final Map<String, String> LOCATIONS = Map.ofEntries(
            Map.entry("Alabama", "阿拉巴马州"), Map.entry("Alaska", "阿拉斯加州"), Map.entry("Arizona", "亚利桑那州"),
            Map.entry("Arkansas", "阿肯色州"), Map.entry("California", "加利福尼亚州"), Map.entry("Colorado", "科罗拉多州"),
            Map.entry("Connecticut", "康涅狄格州"), Map.entry("Delaware", "特拉华州"), Map.entry("Florida", "佛罗里达州"),
            Map.entry("Georgia", "佐治亚州"), Map.entry("Hawaii", "夏威夷州"), Map.entry("Idaho", "爱达荷州"),
            Map.entry("Illinois", "伊利诺伊州"), Map.entry("Indiana", "印第安纳州"), Map.entry("Iowa", "艾奥瓦州"),
            Map.entry("Kansas", "堪萨斯州"), Map.entry("Kentucky", "肯塔基州"), Map.entry("Louisiana", "路易斯安那州"),
            Map.entry("Maine", "缅因州"), Map.entry("Maryland", "马里兰州"), Map.entry("Massachusetts", "马萨诸塞州"),
            Map.entry("Michigan", "密歇根州"), Map.entry("Minnesota", "明尼苏达州"), Map.entry("Mississippi", "密西西比州"),
            Map.entry("Missouri", "密苏里州"), Map.entry("Montana", "蒙大拿州"), Map.entry("Nebraska", "内布拉斯加州"),
            Map.entry("Nevada", "内华达州"), Map.entry("New Hampshire", "新罕布什尔州"), Map.entry("New Jersey", "新泽西州"),
            Map.entry("New Mexico", "新墨西哥州"), Map.entry("New York", "纽约州"), Map.entry("North Carolina", "北卡罗来纳州"),
            Map.entry("North Dakota", "北达科他州"), Map.entry("Ohio", "俄亥俄州"), Map.entry("Oklahoma", "俄克拉荷马州"),
            Map.entry("Oregon", "俄勒冈州"), Map.entry("Pennsylvania", "宾夕法尼亚州"), Map.entry("Rhode Island", "罗得岛州"),
            Map.entry("South Carolina", "南卡罗来纳州"), Map.entry("South Dakota", "南达科他州"), Map.entry("Tennessee", "田纳西州"),
            Map.entry("Texas", "得克萨斯州"), Map.entry("Utah", "犹他州"), Map.entry("Vermont", "佛蒙特州"),
            Map.entry("Virginia", "弗吉尼亚州"), Map.entry("Washington", "华盛顿州"), Map.entry("West Virginia", "西弗吉尼亚州"),
            Map.entry("Wisconsin", "威斯康星州"), Map.entry("Wyoming", "怀俄明州")
    );
    private final JdbcTemplate jdbcTemplate;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public DataInitializer(JdbcTemplate jdbcTemplate, UserMapper userMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.userMapper = userMapper;
    }

    @Override
    public void run(String... args) throws Exception {
        createTablesIfAbsent();
        migrateProductColumns();
        migrateExtendedSchema();
        if (isDataLoaded()) {
            log.info("数据库已有购物数据，跳过 CSV 导入（持久化模式，不覆盖现有数据）。");
        } else {
            importCsv();
        }
        seedUsersIfAbsent();
    }

    private void createTablesIfAbsent() {
        // 幂等建表：表已存在则跳过，绝不 drop，保证 MySQL 持久化数据不丢失。
        jdbcTemplate.execute("""
                create table if not exists customers (
                    customer_id int primary key,
                    age int not null,
                    gender varchar(20) not null,
                    location varchar(80) not null,
                    subscription_status varchar(10) not null
                )
                """);
        jdbcTemplate.execute("""
                create table if not exists products (
                    product_id int auto_increment primary key,
                    item_name varchar(80) not null,
                    category varchar(40) not null,
                    size varchar(20) not null,
                    color varchar(40) not null,
                    price decimal(10,2) not null default 59.00,
                    stock int not null default 100,
                    description varchar(500) default '',
                    unique(item_name, category, size, color)
                )
                """);
        jdbcTemplate.execute("""
                create table if not exists purchases (
                    purchase_id int auto_increment primary key,
                    customer_id int not null,
                    product_id int not null,
                    amount decimal(10,2) not null,
                    season varchar(20) not null,
                    review_rating decimal(3,1) not null,
                    shipping_type varchar(40) not null,
                    discount_applied varchar(10) not null,
                    promo_code_used varchar(10) not null,
                    previous_purchases int not null,
                    payment_method varchar(40) not null,
                    frequency_of_purchases varchar(40) not null,
                    foreign key (customer_id) references customers(customer_id),
                    foreign key (product_id) references products(product_id)
                )
                """);
        jdbcTemplate.execute("""
                create table if not exists orders (
                    order_id bigint auto_increment primary key,
                    order_no varchar(32) not null unique,
                    customer_id int not null,
                    total_amount decimal(12,2) not null,
                    status varchar(20) not null default '已下单',
                    created_at datetime not null default current_timestamp,
                    foreign key (customer_id) references customers(customer_id)
                )
                """);
        jdbcTemplate.execute("""
                create table if not exists order_items (
                    item_id bigint auto_increment primary key,
                    order_id bigint not null,
                    product_id int not null,
                    quantity int not null default 1,
                    unit_price decimal(10,2) not null,
                    foreign key (order_id) references orders(order_id),
                    foreign key (product_id) references products(product_id)
                )
                """);
        jdbcTemplate.execute("""
                create table if not exists sys_users (
                    user_id bigint auto_increment primary key,
                    username varchar(50) not null unique,
                    password varchar(100) not null,
                    role varchar(20) not null default 'USER',
                    nickname varchar(50) default '',
                    customer_id int default null,
                    status tinyint not null default 1,
                    created_at datetime not null default current_timestamp
                )
                """);
    }

    private void migrateProductColumns() {
        try {
            jdbcTemplate.execute("alter table products add column price decimal(10,2) not null default 59.00");
        } catch (Exception ignored) { /* 列已存在 */ }
        try {
            jdbcTemplate.execute("alter table products add column stock int not null default 100");
        } catch (Exception ignored) { }
    try {
      jdbcTemplate.execute("alter table products add column description varchar(500) default ''");
    } catch (Exception ignored) { }
    try {
      jdbcTemplate.update("""
              update products p set price = (
                select round(coalesce(avg(o.amount), 59.0), 2)
                from purchases o where o.product_id = p.product_id
              ) where price is null or price = 0
              """);
    } catch (Exception ignored) { }
  }

    private void migrateExtendedSchema() {
        jdbcTemplate.execute("""
                create table if not exists product_images (
                    image_id bigint auto_increment primary key,
                    product_id int not null,
                    file_name varchar(120) not null,
                    file_path varchar(255) not null,
                    is_cover tinyint not null default 1,
                    sort_order int not null default 0,
                    created_at datetime not null default current_timestamp,
                    key idx_product_images_product (product_id)
                )
                """);
        try {
            jdbcTemplate.execute("alter table orders add column carrier varchar(60) default null");
        } catch (Exception ignored) { }
        try {
            jdbcTemplate.execute("alter table orders add column tracking_no varchar(80) default null");
        } catch (Exception ignored) { }
        try {
            jdbcTemplate.execute("alter table orders add column ship_note varchar(255) default null");
        } catch (Exception ignored) { }
        try {
            jdbcTemplate.execute("alter table orders add column shipped_at datetime default null");
        } catch (Exception ignored) { }
    }

    private void seedUsersIfAbsent() {
        if (userMapper.countUsers() > 0) {
            return;
        }
        Integer customerId = null;
        try {
            customerId = jdbcTemplate.queryForObject(
                    "select customer_id from customers order by customer_id limit 1", Integer.class);
        } catch (Exception ignored) {
            log.warn("客户表为空，默认用户暂不关联 customer_id");
        }

        SysUser admin = new SysUser();
        admin.setUsername("admin");
        admin.setPassword(passwordEncoder.encode("123456"));
        admin.setRole("ADMIN");
        admin.setNickname("系统管理员");
        admin.setCustomerId(customerId);
        admin.setStatus(1);
        userMapper.insert(admin);

        SysUser demo = new SysUser();
        demo.setUsername("demo");
        demo.setPassword(passwordEncoder.encode("123456"));
        demo.setRole("USER");
        demo.setNickname("演示用户");
        demo.setCustomerId(customerId);
        demo.setStatus(1);
        userMapper.insert(demo);
        log.info("已初始化默认账号：admin/123456（管理员）、demo/123456（普通用户）");
    }

    private boolean isDataLoaded() {
        Integer count = jdbcTemplate.queryForObject("select count(*) from purchases", Integer.class);
        return count != null && count > 0;
    }

    private void importCsv() throws Exception {
        ClassPathResource resource = new ClassPathResource("data/shopping_behavior_updated.csv");
        Map<String, Integer> productCache = new HashMap<>();
        int rows = 0;
        try (InputStreamReader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build().parse(reader)) {
            for (CSVRecord record : parser) {
                int customerId = intValue(record, "Customer ID");
                jdbcTemplate.update("""
                                insert into customers(customer_id, age, gender, location, subscription_status)
                                values(?, ?, ?, ?, ?)
                                """,
                        customerId,
                        intValue(record, "Age"),
                        translate(GENDERS, record.get("Gender")),
                        translate(LOCATIONS, record.get("Location")),
                        translate(YES_NO, record.get("Subscription Status")));

                String itemName = translate(ITEM_NAMES, record.get("Item Purchased"));
                String category = translate(CATEGORIES, record.get("Category"));
                String size = translate(SIZES, record.get("Size"));
                String color = translate(COLORS, record.get("Color"));
                String productKey = itemName + "|" + category + "|" + size + "|" + color;
                Integer productId = productCache.get(productKey);
                if (productId == null) {
                    jdbcTemplate.update("""
                                    insert into products(item_name, category, size, color, price, stock)
                                    values(?, ?, ?, ?, ?, ?)
                                    """,
                            itemName,
                            category,
                            size,
                            color,
                            Double.parseDouble(record.get("Purchase Amount (USD)")),
                            100);
                    productId = jdbcTemplate.queryForObject("select product_id from products where item_name=? and category=? and size=? and color=?",
                            Integer.class,
                            itemName,
                            category,
                            size,
                            color);
                    productCache.put(productKey, productId);
                }

                jdbcTemplate.update("""
                                insert into purchases(customer_id, product_id, amount, season, review_rating,
                                    shipping_type, discount_applied, promo_code_used, previous_purchases,
                                    payment_method, frequency_of_purchases)
                                values(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                                """,
                        customerId,
                        productId,
                        Double.parseDouble(record.get("Purchase Amount (USD)")),
                        translate(SEASONS, record.get("Season")),
                        Double.parseDouble(record.get("Review Rating")),
                        translate(SHIPPING, record.get("Shipping Type")),
                        translate(YES_NO, record.get("Discount Applied")),
                        translate(YES_NO, record.get("Promo Code Used")),
                        intValue(record, "Previous Purchases"),
                        translate(PAYMENTS, record.get("Payment Method")),
                        translate(FREQUENCY, record.get("Frequency of Purchases")));
                rows++;
            }
        }
        log.info("Imported {} shopping records into customers/products/purchases tables.", rows);
    }

    private int intValue(CSVRecord record, String name) {
        return Integer.parseInt(record.get(name));
    }

    private String translate(Map<String, String> dictionary, String value) {
        return dictionary.getOrDefault(value, value);
    }
}
