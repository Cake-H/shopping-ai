const $ = (id) => document.getElementById(id);
const money = (value) => `美元 ${Number(value || 0).toLocaleString(undefined, { maximumFractionDigits: 2 })}`;
const localModelLabel = () => "本地 Qwen 模型";
const pick = (row, ...keys) => {
    for (const key of keys) {
        if (row[key] !== undefined) return row[key];
        const upper = key.toUpperCase();
        if (row[upper] !== undefined) return row[upper];
    }
    return "";
};

const api = async (url, options = {}) => {
    const res = await fetch(url, {
        headers: { "Content-Type": "application/json" },
        ...options
    });
    if (!res.ok) throw new Error((await res.json()).message || res.statusText);
    return res.json();
};

document.querySelectorAll(".nav").forEach(btn => {
    btn.addEventListener("click", () => {
        document.querySelectorAll(".nav").forEach(x => x.classList.remove("active"));
        document.querySelectorAll(".view").forEach(x => x.classList.remove("active"));
        btn.classList.add("active");
        $(btn.dataset.view).classList.add("active");
    });
});

document.addEventListener("click", (event) => {
    const target = event.target.closest("[data-question]");
    if (!target) return;
    document.querySelector('[data-view="query"]').click();
    $("question").value = target.dataset.question;
});

document.querySelectorAll(".auth-tab").forEach(btn => {
    btn.addEventListener("click", () => {
        document.querySelectorAll(".auth-tab").forEach(x => x.classList.remove("active"));
        document.querySelectorAll(".auth-form").forEach(x => x.classList.remove("active"));
        btn.classList.add("active");
        $(btn.dataset.auth).classList.add("active");
    });
});

$("loginForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const data = await api("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ username: $("loginUser").value, password: $("loginPassword").value })
    });
    $("loginTip").textContent = data.message;
    if (data.success) {
        document.body.classList.add("authenticated");
        $("currentUser").textContent = data.username;
        $("currentRole").textContent = data.role;
    }
});

$("registerForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    const data = await api("/api/auth/register", {
        method: "POST",
        body: JSON.stringify({ username: $("registerUser").value, password: $("registerPassword").value })
    });
    $("registerTip").textContent = data.message;
    if (data.success) {
        $("loginUser").value = data.username;
        $("loginPassword").value = "";
        document.querySelector('[data-auth="loginForm"]').click();
        $("loginTip").textContent = "注册成功，请输入新密码登录。";
    }
});

$("logoutBtn").addEventListener("click", () => {
    document.body.classList.remove("authenticated");
    $("currentUser").textContent = "未登录";
    $("currentRole").textContent = "等待进入系统";
});

function renderBars(id, rows, labelKey = "label", valueKey = "metric_value") {
    const max = Math.max(...rows.map(row => Number(pick(row, valueKey) || 0)), 1);
    $(id).innerHTML = rows.map(row => {
        const label = pick(row, labelKey);
        const value = Number(pick(row, valueKey) || 0);
        const width = Math.max(6, value / max * 100);
        return `<div class="bar-row">
            <strong>${label}</strong>
            <div class="bar-track"><div class="bar-fill" style="width:${width}%"></div></div>
            <span class="bar-value">${money(value)}</span>
        </div>`;
    }).join("");
}

async function loadDashboard() {
    const overview = await api("/api/overview");
    $("mRecords").textContent = pick(overview, "records");
    $("mCustomers").textContent = pick(overview, "customers");
    $("mRevenue").textContent = money(pick(overview, "revenue"));
    $("mRating").textContent = pick(overview, "avg_rating");
    renderBars("categoryChart", await api("/api/charts/category"));
    renderBars("seasonChart", await api("/api/charts/season"));
    renderBars("paymentChart", await api("/api/charts/payment"));
    renderBars("genderChart", await api("/api/charts/gender"));
}

let products = [];
let cart = [];

async function loadProducts() {
    products = await api("/api/products");
    $("productRows").innerHTML = products.map(row => `
        <tr>
            <td>${pick(row, "product_id")}</td>
            <td>${pick(row, "item_name")}</td>
            <td>${pick(row, "category")}</td>
            <td>${pick(row, "size")}</td>
            <td>${pick(row, "color")}</td>
            <td>${pick(row, "sales")}</td>
            <td>${money(pick(row, "revenue"))}</td>
            <td><button data-delete="${pick(row, "product_id")}">删除</button></td>
        </tr>
    `).join("");
    document.querySelectorAll("[data-delete]").forEach(btn => {
        btn.addEventListener("click", async () => {
            try {
                await api(`/api/products/${btn.dataset.delete}`, { method: "DELETE" });
                await loadProducts();
            } catch (error) {
                alert(error.message);
            }
        });
    });
    renderShop();
}

function renderShop() {
    $("shopItems").innerHTML = products.slice(0, 8).map(row => `
        <article class="shop-item">
            <strong>${pick(row, "item_name")}</strong>
            <span>${pick(row, "category")} · ${pick(row, "size")} · ${pick(row, "color")}</span>
            <span>历史销售额 ${money(pick(row, "revenue"))}</span>
            <button data-cart="${pick(row, "product_id")}">加入购物车</button>
        </article>
    `).join("");
    document.querySelectorAll("[data-cart]").forEach(btn => {
        btn.addEventListener("click", () => {
            const row = products.find(item => String(pick(item, "product_id")) === btn.dataset.cart);
            cart.push(row);
            renderCart();
        });
    });
}

function renderCart() {
    $("cartList").innerHTML = cart.length
        ? cart.map(row => `<div class="cart-line"><span>${pick(row, "item_name")}</span><strong>${pick(row, "category")}</strong></div>`).join("")
        : "购物车为空";
}

$("checkoutBtn").addEventListener("click", async () => {
    const order = await api("/api/orders", {
        method: "POST",
        body: JSON.stringify({ items: cart.map(row => pick(row, "product_id")) })
    });
    $("orderMsg").textContent = `${order.message} 订单号：${order.orderNo}`;
    cart = [];
    renderCart();
});

$("productForm").addEventListener("submit", async (event) => {
    event.preventDefault();
    await api("/api/products", {
        method: "POST",
        body: JSON.stringify({
            itemName: $("itemName").value,
            category: $("category").value,
            size: $("size").value,
            color: $("color").value
        })
    });
    $("itemName").value = "";
    await loadProducts();
});

$("askBtn").addEventListener("click", async () => {
    const result = await api("/api/query", {
        method: "POST",
        body: JSON.stringify({ question: $("question").value })
    });
    $("sqlBox").textContent = `${result.source}\n已生成只读查询并通过安全校验：${result.question}`;
    renderQueryTable(result.columns, result.rows);
});

function renderQueryTable(columns, rows) {
    renderTableInto("queryTable", columns, rows);
}

function renderTableInto(tableId, columns = [], rows = []) {
    $(tableId).innerHTML = columns.length ? `
        <thead><tr>${columns.map(col => `<th>${col}</th>`).join("")}</tr></thead>
        <tbody>${rows.map(row => `<tr>${columns.map(col => `<td>${row[col]}</td>`).join("")}</tr>`).join("")}</tbody>
    ` : "";
}

$("reportBtn").addEventListener("click", async () => {
    const report = await api("/api/report");
    renderReport(report);
});

$("localModelBtn").addEventListener("click", async () => {
    $("localModelAnswer").textContent = "正在查询本地数据库并调用本地模型";
    renderTableInto("localEvidenceTable", [], []);
    try {
        const result = await api("/api/local-model/chat", {
            method: "POST",
            body: JSON.stringify({ question: $("localModelQuestion").value })
        });
        $("localModelAnswer").textContent = `分析方式：${result.mode}\n本地模型：${localModelLabel()}\n回答：${result.answer}`;
        renderTableInto("localEvidenceTable", result.columns || [], result.rows || []);
    } catch (error) {
        $("localModelAnswer").textContent = `本地模型调用失败：${error.message}`;
        renderTableInto("localEvidenceTable", [], []);
    }
});

$("explainBtn").addEventListener("click", () => {
    $("reportBody").innerHTML = `
        <h2>调用流程教学</h2>
        <div class="step-list">
            ${[
                "准备数据：系统启动时自动读取购物数据。",
                "计算指标：先统计品类、季节、支付、性别等维度。",
                "组织问题：把统计结果整理成大模型看得懂的文字。",
                "调用模型：配置密钥时真实调用；没有密钥时进入教学演示模式。",
                "输出结果：把专业数字翻译成普通人能看懂的建议。"
            ].map((item, index) => `<div class="step"><strong>${index + 1}</strong><span>${item}</span></div>`).join("")}
        </div>
    `;
});

function renderReport(report) {
    const metrics = report.metrics || {};
    const overview = metrics.overview || {};
    $("reportBody").innerHTML = `
        <h2>${report.title} <span class="pill">${report.generatedBy}</span></h2>
        <div class="report-grid">
            <section class="mini-card"><span>模型状态</span><strong>${report.modelStatus}</strong></section>
            <section class="mini-card"><span>数据规模</span><strong>${pick(overview, "records")} 条记录</strong></section>
            <section class="mini-card"><span>总销售额</span><strong>${money(pick(overview, "revenue"))}</strong></section>
        </div>
        <p>${report.summary}</p>
        ${reportBlock("调用流程", report.callSteps, true)}
        ${reportBlock("小白解读", report.beginnerGuide)}
        ${reportBlock("核心洞察", report.insights)}
        ${reportBlock("可执行动作", report.actionPlan)}
        ${reportBlock("运营建议", report.recommendations)}
        ${questionChips(report.followUpQuestions)}
    `;
}

function reportBlock(title, rows, numbered = false) {
    if (!rows || !rows.length) return "";
    const items = rows.map((item, index) => numbered
        ? `<li><span>${index + 1}</span>${item}</li>`
        : `<li>${item}</li>`).join("");
    return `<h3>${title}</h3><ul class="${numbered ? "numbered-list" : ""}">${items}</ul>`;
}

function questionChips(rows = []) {
    return `
        <h3>可以继续这样问</h3>
        <div class="question-chips">
            ${rows.map(item => `<button data-question="${item}">${item}</button>`).join("")}
        </div>
    `;
}

loadDashboard();
loadProducts();
renderCart();
loadLocalModelStatus();

async function loadLocalModelStatus() {
    try {
        const status = await api("/api/local-model/status");
        $("localModelStatus").textContent = `${status.message} 当前模型：${localModelLabel()}`;
    } catch (error) {
        $("localModelStatus").textContent = "本地模型状态检查失败";
    }
}
