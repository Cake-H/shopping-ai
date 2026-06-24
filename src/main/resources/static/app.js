const $ = (id) => document.getElementById(id);
const money = (v) => `$ ${Number(v||0).toLocaleString(undefined,{maximumFractionDigits:2})}`;
const pick = (row, ...keys) => { for (const k of keys) { if (row[k] !== undefined) return row[k]; const up = k.toUpperCase(); if (row[up] !== undefined) return row[up]; } return ""; };

const api = async (url, opts={}) => {
    const res = await fetch(url, { headers: {"Content-Type":"application/json"}, ...opts });
    if (!res.ok) { const e = await res.json().catch(()=>({})); throw new Error(e.message || e.error || `${res.status} ${res.statusText}`); }
    return res.json();
};

// ==================== 导航 ====================
const pageTitles = { dashboard: ["经营仪表盘","关键指标一览"], shop: ["电商购物","商品浏览 · 购物车 · 订单"], products: ["商品管理","增删改查"], query: ["智能查询","自然语言 → SQL → 结果"], report: ["分析报告","AI 多维分析"] };

document.querySelectorAll(".nav").forEach(b => b.addEventListener("click", () => {
    document.querySelectorAll(".nav,.view").forEach(x => x.classList.remove("active"));
    b.classList.add("active");
    const v = $(b.dataset.view);
    v.classList.add("active");
    const [t,s] = pageTitles[b.dataset.view] || ["",""];
    $("pageTitle").textContent = t; $("pageSubtitle").textContent = s;
}));

document.addEventListener("click", e => {
    const t = e.target.closest("[data-question]");
    if (!t) return;
    document.querySelector('[data-view="query"]').click();
    $("question").value = t.dataset.question;
    doQuery();
});

// ==================== 认证 ====================
document.querySelectorAll(".auth-tab").forEach(b => b.addEventListener("click", () => {
    document.querySelectorAll(".auth-tab,.auth-form").forEach(x => x.classList.remove("active"));
    b.classList.add("active"); $(b.dataset.auth).classList.add("active");
}));

$("loginForm").addEventListener("submit", async e => {
    e.preventDefault();
    const d = await api("/api/auth/login", {method:"POST", body:JSON.stringify({username:$("loginUser").value, password:$("loginPassword").value})});
    $("loginTip").textContent = d.message;
    if (d.success) { document.body.classList.add("authenticated"); $("currentUser").textContent = d.username; $("currentRole").textContent = d.role; refreshAll(); }
});

$("registerForm").addEventListener("submit", async e => {
    e.preventDefault();
    const d = await api("/api/auth/register", {method:"POST", body:JSON.stringify({username:$("registerUser").value, password:$("registerPassword").value})});
    $("registerTip").textContent = d.message;
    if (d.success) { $("loginUser").value = d.username; $("loginPassword").value=""; document.querySelector('[data-auth="loginForm"]').click(); }
});

$("logoutBtn").addEventListener("click", () => { document.body.classList.remove("authenticated"); $("currentUser").textContent="未登录"; $("currentRole").textContent=""; });

// ==================== 仪表盘 ====================
function renderBars(id, rows, labelKey="label", valueKey="metric_value") {
    const max = Math.max(...rows.map(r => Number(pick(r,valueKey)||0)), 1);
    $(id).innerHTML = rows.map(r => {
        const label = pick(r,labelKey), value = Number(pick(r,valueKey)||0), width = Math.max(4, value/max*100);
        return `<div class="bar-row"><strong title="${label}">${label}</strong><div class="bar-track"><div class="bar-fill" style="width:${width}%"></div></div><span class="bar-value">${money(value)}</span></div>`;
    }).join("");
}

async function loadDashboard() {
    const o = await api("/api/overview");
    $("mRecords").textContent = pick(o,"records"); $("mCustomers").textContent = pick(o,"customers");
    $("mRevenue").textContent = money(pick(o,"revenue")); $("mRating").textContent = pick(o,"avg_rating");
    renderBars("categoryChart", await api("/api/charts/category"));
    renderBars("seasonChart", await api("/api/charts/season"));
    renderBars("paymentChart", await api("/api/charts/payment"));
    renderBars("genderChart", await api("/api/charts/gender"));
}

// ==================== 商品管理 ====================
let products = [];

async function loadProducts() {
    products = await api("/api/products");
    $("productCount").textContent = products.length + " 个 SKU";
    $("productRows").innerHTML = products.map(r => `<tr>
        <td>${pick(r,"product_id")}</td><td>${pick(r,"item_name")}</td><td>${pick(r,"category")}</td>
        <td>${pick(r,"size")}</td><td>${pick(r,"color")}</td><td>${pick(r,"sales")}</td>
        <td>${money(pick(r,"revenue"))}</td>
        <td>
            <button data-edit="${pick(r,"product_id")}" class="btn-edit">编辑</button>
            <button data-delete="${pick(r,"product_id")}">删除</button>
        </td></tr>`).join("");
    document.querySelectorAll("[data-edit]").forEach(b => b.addEventListener("click", () => {
        const row = products.find(p => String(pick(p,"product_id")) === b.dataset.edit);
        if (!row) return;
        $("itemName").value = pick(row,"item_name"); $("category").value = pick(row,"category");
        $("size").value = pick(row,"size"); $("color").value = pick(row,"color");
        $("editProductId").value = pick(row,"product_id");
        $("productSubmitBtn").textContent = "更新商品"; $("productCancelBtn").style.display = "";
    }));
    document.querySelectorAll("[data-delete]").forEach(b => b.addEventListener("click", async () => {
        try { await api(`/api/products/${b.dataset.delete}`,{method:"DELETE"}); await loadProducts(); } catch(ex) { alert(ex.message); }
    }));
    renderShopItems();
}

$("productForm").addEventListener("submit", async e => {
    e.preventDefault();
    const body = { itemName:$("itemName").value, category:$("category").value, size:$("size").value, color:$("color").value };
    const editId = $("editProductId").value;
    if (editId) {
        await api(`/api/products/${editId}`, {method:"PUT", body:JSON.stringify(body)});
    } else {
        await api("/api/products", {method:"POST", body:JSON.stringify(body)});
    }
    resetProductForm(); await loadProducts();
});

$("productCancelBtn").addEventListener("click", resetProductForm);

function resetProductForm() {
    $("productForm").reset(); $("editProductId").value = "";
    $("productSubmitBtn").textContent = "新增商品"; $("productCancelBtn").style.display = "none";
    $("category").value = "服装"; $("size").value = "中码"; $("color").value = "黑色";
}

// ==================== 购物 ====================
let cart = [];

function renderShopItems() {
    $("shopItems").innerHTML = products.slice(0,12).map(r => `
        <div class="shop-item"><div class="shop-item-info"><strong>${pick(r,"item_name")}</strong>
        <span>${pick(r,"category")} · ${pick(r,"size")} · ${pick(r,"color")}</span>
        <span class="shop-item-sales">历史销量 ${pick(r,"sales")} 件</span></div>
        <button data-cart="${pick(r,"product_id")}">加入购物车</button></div>`).join("");
    document.querySelectorAll("[data-cart]").forEach(b => b.addEventListener("click", () => {
        const row = products.find(p => String(pick(p,"product_id")) === b.dataset.cart);
        if (row) { cart.push({...row, _cid:Date.now()}); renderCart(); }
    }));
}

function renderCart() {
    if (!cart.length) { $("cartList").innerHTML = "购物车为空"; $("cartTotal").style.display="none"; $("checkoutBtn").disabled=true; return; }
    $("cartList").innerHTML = cart.map((r,i) => `<div class="cart-line">
        <span>${pick(r,"item_name")} <small>${pick(r,"category")}</small></span>
        <button class="btn-remove" data-remove="${i}">移除</button></div>`).join("");
    document.querySelectorAll("[data-remove]").forEach(b => b.addEventListener("click", () => {
        cart.splice(parseInt(b.dataset.remove), 1); renderCart();
    }));
    $("cartTotal").style.display = ""; $("cartTotal").innerHTML = `<span>共 ${cart.length} 件商品</span>`;
    $("checkoutBtn").disabled = false;
}

$("checkoutBtn").addEventListener("click", async () => {
    if (!cart.length) return;
    $("orderMsg").textContent = "正在提交订单...";
    try {
        const items = cart.map(r => ({productId: parseInt(pick(r,"product_id")), quantity: 1}));
        const order = await api("/api/orders", {method:"POST", body:JSON.stringify({items})});
        $("orderMsg").innerHTML = `<span class="order-success">订单已生成！</span> 订单号：<strong>${order.orderNo}</strong>，金额：<strong>${money(order.totalAmount)}</strong>，客户地区：${order.customerName}`;
        cart = []; renderCart(); loadOrderHistory();
    } catch(ex) { $("orderMsg").textContent = "下单失败：" + ex.message; }
});

$("clearCartBtn").addEventListener("click", () => { cart = []; renderCart(); $("orderMsg").textContent = ""; });

async function loadOrderHistory() {
    try {
        const orders = await api("/api/orders");
        $("orderHistoryBody").innerHTML = orders.length ? orders.map(o => `<tr>
            <td><code>${o.order_no}</code></td><td>${o.customer_name}</td><td>${money(o.total_amount)}</td>
            <td>${o.item_count}</td><td>${o.created_at ? o.created_at.substring(0,16).replace("T"," ") : "-"}</td>
            <td><span class="badge ok">${o.status}</span></td></tr>`).join("") : '<tr><td colspan="6" style="color:#94A3B8;text-align:center">暂无订单</td></tr>';
    } catch(ex) { /* ignore */ }
}

// ==================== 自然语言查询 ====================
$("askBtn").addEventListener("click", doQuery);

async function doQuery() {
    const q = $("question").value.trim();
    if (!q) return;
    $("queryEmpty").style.display = "none";
    $("queryResult").style.display = "none";
    try {
        const r = await api("/api/query", {method:"POST", body:JSON.stringify({question:q})});
        $("sqlBox").textContent = r.sql;
        renderQueryTable(r.columns, r.rows);
        // 如果有数据，生成自然语言摘要
        if (r.rows.length) {
            const top = r.rows[0];
            const colKeys = r.columns;
            const topLabel = pick(top, colKeys[0]);
            const summary = colKeys.length >= 3
                ? `查询到 ${r.rows.length} 条结果。排名第一：${colKeys[0]}="${topLabel}"，${colKeys[1]}=${pick(top,colKeys[1])}，${colKeys[2]}=${pick(top,colKeys[2])}。`
                : `查询到 ${r.rows.length} 条结果，首行：${colKeys.map(c => c+"="+pick(top,c)).join("，")}`;
            $("queryAnswer").innerHTML = `<strong>结果概要</strong><p>${summary}</p>`;
        } else {
            $("queryAnswer").innerHTML = `<strong>结果概要</strong><p>未查询到符合条件的数据。</p>`;
        }
        $("queryResult").style.display = "";
    } catch(ex) {
        $("queryAnswer").innerHTML = `<strong>查询出错</strong><p>${ex.message}</p>`;
        $("queryResult").style.display = "";
    }
}

function renderQueryTable(cols, rows) {
    $("queryTable").innerHTML = cols.length ? `<thead><tr>${cols.map(c => `<th>${c}</th>`).join("")}</tr></thead>
        <tbody>${rows.map(r => `<tr>${cols.map(c => `<td>${r[c]}</td>`).join("")}</tr>`).join("")}</tbody>` : "";
}

// ==================== 智能报告 ====================
$("reportBtn").addEventListener("click", async () => {
    $("reportEmpty").style.display = "none"; $("reportLoading").style.display = "";
    try {
        const r = await api("/api/report");
        $("reportLoading").style.display = "none";
        renderReport(r);
    } catch(ex) {
        $("reportLoading").style.display = "none";
        $("reportBody").innerHTML = `<p class="error">报告生成失败：${ex.message}</p>`;
    }
});

$("explainBtn").addEventListener("click", () => {
    $("reportEmpty").style.display = "none";
    $("reportBody").innerHTML = `<h2>分析流程</h2>
        <div class="step-list">${["系统读取 customers/products/purchases 三张表","AI 自主调用统计工具查询品类、季节、支付等维度","AI 基于真实数据生成洞察与建议","转化为报告展示"]
        .map((t,i) => `<div class="step"><strong>${i+1}</strong><span>${t}</span></div>`).join("")}</div>`;
});

function renderReport(r) {
    const m = r.metrics || {}, ov = m.overview || {}, cats = m.categoryRevenue||[], seas = m.seasonRevenue||[];
    const topCat = cats.length ? cats[0].label : "-";
    const topSea = seas.length ? seas[0].label : "-";
    $("reportBody").innerHTML = `
        <div class="report-grid">
            <div class="mini-card"><span>数据规模</span><strong>${pick(ov,"records")} 条</strong></div>
            <div class="mini-card"><span>总销售额</span><strong>${money(pick(ov,"revenue"))}</strong></div>
            <div class="mini-card"><span>平均评分</span><strong>${pick(ov,"avg_rating")} / 5</strong></div>
        </div>
        ${section("核心洞察", r.insights)}
        ${section("运营建议", r.recommendations)}
        ${section("入门解读", r.beginnerGuide)}
        ${section("执行计划", r.actionPlan, true)}
        <h3 style="margin-top:18px">继续探索</h3>
        <div class="question-chips">${(r.followUpQuestions||[]).map(q => `<button data-question="${q}">${q}</button>`).join("")}</div>
        <details style="margin-top:16px;font-size:12px;color:var(--text-muted)"><summary>技术信息</summary>
            <p style="margin:6px 0">生成方式：${r.generatedBy} · ${r.modelStatus||""}</p>
            ${section("调用步骤", r.callSteps, true)}</details>`;
}

function section(title, items, numbered) {
    if (!items || !items.length) return "";
    const lis = items.map((t,i) => numbered
        ? `<li><span>${i+1}</span>${t}</li>`
        : `<li>${t}</li>`).join("");
    return `<h3>${title}</h3><ul class="${numbered?'numbered-list':''}">${lis}</ul>`;
}

// ==================== 全局刷新 ====================
function refreshAll() {
    loadDashboard(); loadProducts(); renderCart(); loadOrderHistory();
}

refreshAll();
