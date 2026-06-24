# 本地运行说明

## 架构说明

本项目采用**前后端分离**：

| 组件 | 技术栈 | 端口 |
|---|---|---|
| 后端 | Spring Boot 3 + MyBatis + Langchain4j | 8081 |
| 前端 | Vue 3 + Vite + Element Plus | 5173 |

推荐使用 Vue 前端（`frontend/`）。原 `src/main/resources/static/` 静态页仍可使用，但不再维护。

---

## 1. 准备 MySQL

```bash
mysql -u root -p < src/main/resources/schema.sql
```

修改 `src/main/resources/application.properties`：

```properties
spring.datasource.password=你的MySQL密码
deepseek.api-key=sk-你的DeepSeek密钥
```

> 首次启动会自动导入 CSV（约 3900 条）并创建默认账号。

---

## 2. 启动后端

**IDEA**：运行 `ShoppingAiApplication`（需 JDK 21）

**终端**：

```bash
mvn spring-boot:run
```

看到 `Tomcat started on port 8081` 即成功。

---

## 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

浏览器访问 http://localhost:5173

Vite 已将 `/api` 代理到 `http://localhost:8081`，无需额外配置 CORS。

---

## 4. 默认账号

| 账号 | 密码 | 角色 |
|---|---|---|
| admin | 123456 | 管理员（管理后台 + 数据分析） |
| demo | 123456 | 普通用户（商城购物） |

也可在登录页注册新用户（默认为 USER 角色）。

---

## 5. 功能入口

### 用户端（demo 登录）

- 商品浏览 / 详情 / 购物车 / 下单
- 我的订单
- 智能数据问答

### 管理端（admin 登录）

- 数据仪表盘
- 商品管理（新增/编辑/删除）
- 订单管理
- Text2SQL 智能查询
- 智能分析报告
- 智能体问答

---

## 6. DeepSeek 配置（可选但建议）

在 https://platform.deepseek.com 申请 API Key，填入 `deepseek.api-key`。

- **已配置**：Text2SQL 与智能报告/问答走 Langchain4j + DeepSeek
- **未配置**：自动降级为规则模式，系统仍可运行

---

## 7. 生产构建

```bash
cd frontend
npm run build
```

产物在 `frontend/dist/`，可部署到 Nginx，并将 `/api` 反向代理到后端 8081。
