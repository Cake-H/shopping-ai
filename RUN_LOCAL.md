# 本地运行说明

## IntelliJ IDEA 运行

1. 打开外层目录 `java课设` 后，等待 IDEA 自动导入 `shopping-ai-platform/pom.xml`。
2. 右上角运行配置选择 `ShoppingAiApplication`。
3. 点击绿色运行按钮。
4. 控制台出现 `Tomcat started on port 8081` 后访问 `http://localhost:8081`。

如果 IDEA 没有自动导入 Maven，右键 `shopping-ai-platform/pom.xml`，选择 `Add as Maven Project`。

## 终端运行

```bash
cd "/Users/kunshuai/Documents/大三下大四选修课设/java课设/shopping-ai-platform"
./mvnw spring-boot:run
```

也可以直接运行：

```bash
cd "/Users/kunshuai/Documents/大三下大四选修课设/java课设/shopping-ai-platform"
./run-local.sh
```

## 访问地址

- 系统首页：http://localhost:8081
- H2 数据库控制台：http://localhost:8081/h2-console

H2 连接信息：

- JDBC URL：`jdbc:h2:mem:shoppingdb`
- User Name：`sa`
- Password：留空
