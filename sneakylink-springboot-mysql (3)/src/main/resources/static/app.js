const API = "/api";

const state = {
  role: null,
  customer: null,
  shoes: [],
  cart: { items: [], totalItems: 0, subtotalUsd: 0 }
};

function showToast(msg) {
  const el = document.getElementById("toast");
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(showToast._t);
  showToast._t = setTimeout(() => el.classList.add("hidden"), 2800);
}

function updateFulfillmentSchedule() {
  const method = document.getElementById("fulfillmentMethod").value;
  const input = document.getElementById("fulfillmentSchedule");
  const now = new Date();
  const fmt = (d) => d.toISOString().slice(0, 10);
  if (method === "pickup") {
    const pickupDay = new Date(now.getTime() + 86400000);
    input.value = `Showroom Pickup: ${fmt(pickupDay)} (09:00 - 17:30)`;
  } else {
    const start = new Date(now.getTime() + 2 * 86400000);
    const end = new Date(now.getTime() + 4 * 86400000);
    input.value = `Est. Delivery: ${fmt(start)} to ${fmt(end)}`;
  }
}

async function loadShoes() {
  const params = new URLSearchParams({
    search: document.getElementById("searchInput").value,
    primaryColor: document.getElementById("filterColor").value,
    colorway: document.getElementById("filterColorway").value,
    sizeRange: document.getElementById("filterSizeRange").value,
    exactSize: document.getElementById("filterExactSize").value,
    material: document.getElementById("filterMaterial").value,
    category: document.getElementById("filterCategory").value,
    sortBy: document.getElementById("sortBy").value,
    inStockOnly: document.getElementById("inStockOnly").checked
  });

  const res = await fetch(`${API}/shoes?${params}`);
  state.shoes = await res.json();
  populateColorwayDropdown();
  renderShoeGrid();
  if (state.role === "MANAGER") renderManagerShoes();
}

function populateColorwayDropdown() {
  const select = document.getElementById("filterColorway");
  const current = select.value;
  const unique = [...new Set(state.shoes.map((s) => s.colorway))].sort();
  select.innerHTML = `<option value="all">All Colorways</option>` +
    unique.map((c) => `<option value="${c}">${c}</option>`).join("");
  if (unique.includes(current)) select.value = current;
}

function renderShoeGrid() {
  document.getElementById("catalogCount").textContent = state.shoes.length;
  const grid = document.getElementById("shoeGrid");
  if (!state.shoes.length) {
    grid.innerHTML = `<p class="muted">No shoes match your current filters.</p>`;
    return;
  }
  grid.innerHTML = state.shoes.map((s) => {
    const sizes = (s.availableSizes || "7,8,9,10,11,12").split(",").map((x) => x.trim());
    return `
      <article class="shoe-card">
        <div class="shoe-img-wrap">
          <img src="${s.imageUrl}" alt="${s.modelName}" onerror="this.src='https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=800&q=80'" />
          <span class="stock-chip">${s.stockQuantity} left</span>
        </div>
        <div class="shoe-body">
          <div class="shoe-brand">${s.brand} • ${s.category}</div>
          <h3 class="shoe-title">${s.modelName}</h3>
          <div class="shoe-meta">${s.colorway} • ${s.material}</div>
          <div class="shoe-meta">${s.sizeRange} (${s.sku})</div>
          <div class="shoe-footer">
            <span class="price">$${Number(s.priceUsd).toFixed(2)}</span>
            <div style="display:flex; gap:0.4rem; align-items:center;">
              <select id="size-${s.id}" style="padding:0.35rem 0.5rem; font-size:0.8rem;">
                ${sizes.map((sz) => `<option value="${sz}">US ${sz}</option>`).join("")}
              </select>
              <button class="btn btn-primary" ${s.stockQuantity < 1 ? "disabled" : ""} onclick="addToCart(${s.id})">Add</button>
            </div>
          </div>
        </div>
      </article>
    `;
  }).join("");
}

async function addToCart(shoeId) {
  if (!state.customer) {
    document.getElementById("authModal").classList.remove("hidden");
    return;
  }
  const sizeEl = document.getElementById(`size-${shoeId}`);
  const selectedSize = sizeEl ? sizeEl.value : "10";
  const res = await fetch(`${API}/cart/items`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ customerId: state.customer.id, shoeId, selectedSize, quantity: 1 })
  });
  const data = await res.json();
  if (!res.ok) {
    showToast(data.error || "Could not add to cart");
    return;
  }
  state.cart = data;
  updateCartUI();
  showToast("Added to your shopping cart");
}

async function refreshCart() {
  if (!state.customer) return;
  const res = await fetch(`${API}/cart/${state.customer.id}`);
  if (res.ok) {
    state.cart = await res.json();
    updateCartUI();
  }
}

function updateCartUI() {
  document.getElementById("cartBadge").textContent = state.cart.totalItems || 0;
  document.getElementById("cartSubtotal").textContent = `$${Number(state.cart.subtotalUsd || 0).toFixed(2)}`;
  const container = document.getElementById("cartItemsContainer");
  if (!state.cart.items || !state.cart.items.length) {
    container.innerHTML = `<p class="muted">Your cart is currently empty.</p>`;
    return;
  }
  container.innerHTML = state.cart.items.map((item) => `
    <div class="cart-item-row">
      <div>
        <strong>${item.modelName}</strong> <span class="muted">(${item.sku}, US ${item.selectedSize})</span><br/>
        <span class="muted">$${Number(item.unitPriceUsd).toFixed(2)} each • Line total: $${Number(item.lineTotalUsd).toFixed(2)}</span>
      </div>
      <div style="display:flex; gap:0.4rem; align-items:center;">
        <button class="btn btn-ghost" onclick="changeQty(${item.cartItemId}, ${item.quantity - 1})">-</button>
        <span>${item.quantity}</span>
        <button class="btn btn-ghost" onclick="changeQty(${item.cartItemId}, ${item.quantity + 1})">+</button>
        <button class="btn btn-danger" onclick="removeItem(${item.cartItemId})">Remove</button>
      </div>
    </div>
  `).join("");
}

async function changeQty(cartItemId, quantity) {
  const res = await fetch(`${API}/cart/items/${cartItemId}?customerId=${state.customer.id}`, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ cartItemId, quantity })
  });
  if (res.ok) {
    state.cart = await res.json();
    updateCartUI();
  }
}

async function removeItem(cartItemId) {
  const res = await fetch(`${API}/cart/items/${cartItemId}?customerId=${state.customer.id}`, {
    method: "DELETE"
  });
  if (res.ok) {
    state.cart = await res.json();
    updateCartUI();
  }
}

document.getElementById("checkoutForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  if (!state.customer) return;
  const fd = new FormData(e.target);
  const payload = {
    customerId: state.customer.id,
    fulfillmentMethod: fd.get("fulfillmentMethod"),
    fulfillmentSchedule: fd.get("fulfillmentSchedule"),
    paymentMethod: fd.get("paymentMethod"),
    deliveryLocation: fd.get("deliveryLocation"),
    deliveryCity: fd.get("deliveryCity"),
    deliveryNotes: fd.get("deliveryNotes")
  };
  const res = await fetch(`${API}/orders/checkout`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload)
  });
  const data = await res.json();
  if (!res.ok) {
    showToast(data.error || "Checkout failed");
    return;
  }
  document.getElementById("cartModal").classList.add("hidden");
  await refreshCart();
  await loadShoes();
  showToast(`Order ${data.orderNumber} placed!`);
  switchView("orders");
});

async function loadOrdersView() {
  const url = state.role === "MANAGER" ? `${API}/orders` : `${API}/orders?customerId=${state.customer?.id || 0}`;
  const res = await fetch(url);
  const orders = await res.json();
  const list = document.getElementById("ordersList");
  if (!orders.length) {
    list.innerHTML = `<p class="muted">No orders recorded yet.</p>`;
    return;
  }
  list.innerHTML = orders.map((o) => `
    <div class="order-card">
      <div>
        <strong>${o.orderNumber}</strong> • <span class="role-pill">${o.deliveryStatus}</span><br/>
        <span class="muted">Customer: ${o.customerName} (${o.customerIdNumber}) • ${o.fulfillmentSchedule}</span><br/>
        <span class="muted">Items: ${o.totalItems} • Total: $${Number(o.totalAmountUsd).toFixed(2)} • ${o.deliveryLocation}, ${o.deliveryCity}</span>
      </div>
      <div class="muted">${o.orderedAt}</div>
    </div>
  `).join("");
}

async function loadManagerDashboard() {
  const [summaryRes, ordersRes] = await Promise.all([
    fetch(`${API}/orders/summary`),
    fetch(`${API}/orders`)
  ]);
  const summary = await summaryRes.json();
  const orders = await ordersRes.json();

  document.getElementById("kpiGrid").innerHTML = `
    <div class="kpi-card"><div class="muted">Total Orders</div><div class="kpi-val">${summary.totalOrders}</div></div>
    <div class="kpi-card"><div class="muted">Yet to be Delivered</div><div class="kpi-val">${summary.yetToBeDeliveredCount}</div></div>
    <div class="kpi-card"><div class="muted">Delivered</div><div class="kpi-val">${summary.deliveredCount}</div></div>
    <div class="kpi-card"><div class="muted">Revenue (USD)</div><div class="kpi-val">$${Number(summary.totalRevenueUsd || 0).toFixed(2)}</div></div>
  `;

  document.getElementById("managerOrdersList").innerHTML = orders.length ? orders.map((o) => `
    <div class="order-card">
      <div>
        <strong>${o.orderNumber}</strong> — ${o.customerName} (${o.totalItems} items, $${Number(o.totalAmountUsd).toFixed(2)})<br/>
        <span class="muted">${o.fulfillmentSchedule} • ${o.deliveryLocation}, ${o.deliveryCity}</span>
      </div>
      <select onchange="updateOrderStatus(${o.id}, this.value)">
        ${["pending", "processing", "out_for_delivery", "ready_for_pickup", "delivered", "cancelled"].map((st) =>
          `<option value="${st}" ${o.deliveryStatus === st ? "selected" : ""}>${st}</option>`
        ).join("")}
      </select>
    </div>
  `).join("") : `<p class="muted">No orders yet.</p>`;

  renderManagerShoes();
}

function renderManagerShoes() {
  document.getElementById("managerShoesBody").innerHTML = state.shoes.map((s) => `
    <tr>
      <td>${s.sku}</td>
      <td>${s.modelName}</td>
      <td>${s.brand}</td>
      <td>${s.colorway}</td>
      <td>${s.material}</td>
      <td>$${Number(s.priceUsd).toFixed(2)}</td>
      <td>${s.stockQuantity}</td>
      <td style="display:flex; gap:0.35rem;">
        <button class="btn btn-ghost" onclick='openEditShoe(${JSON.stringify(s).replace(/'/g, "&#39;")})'>Edit</button>
        <button class="btn btn-danger" onclick="deleteShoe(${s.id})">Delete</button>
      </td>
    </tr>
  `).join("");
}

async function updateOrderStatus(orderId, deliveryStatus) {
  const res = await fetch(`${API}/orders/${orderId}/status`, {
    method: "PATCH",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ deliveryStatus })
  });
  if (res.ok) {
    showToast("Order status updated");
    loadManagerDashboard();
  }
}

function openEditShoe(shoe) {
  const form = document.getElementById("shoeForm");
  document.getElementById("shoeModalTitle").textContent = `Edit ${shoe.modelName}`;
  form.id.value = shoe.id;
  form.sku.value = shoe.sku;
  form.modelName.value = shoe.modelName;
  form.brand.value = shoe.brand;
  form.category.value = shoe.category;
  form.colorway.value = shoe.colorway;
  form.primaryColor.value = shoe.primaryColor;
  form.sizeRange.value = shoe.sizeRange;
  form.availableSizes.value = shoe.availableSizes;
  form.material.value = shoe.material;
  form.priceUsd.value = shoe.priceUsd;
  form.stockQuantity.value = shoe.stockQuantity;
  form.featured.value = String(Boolean(shoe.featured));
  form.imageUrl.value = shoe.imageUrl;
  form.description.value = shoe.description || "";
  document.getElementById("shoeModal").classList.remove("hidden");
}

document.getElementById("btnNewShoe").addEventListener("click", () => {
  const form = document.getElementById("shoeForm");
  document.getElementById("shoeModalTitle").textContent = "Add New Shoe Model";
  form.reset();
  form.id.value = "";
  form.featured.value = "true";
  document.getElementById("shoeModal").classList.remove("hidden");
});

document.getElementById("shoeImageFile").addEventListener("change", (e) => {
  const file = e.target.files[0];
  if (!file) return;
  const reader = new FileReader();
  reader.onload = () => {
    document.getElementById("shoeForm").imageUrl.value = reader.result;
  };
  reader.readAsDataURL(file);
});

document.getElementById("shoeForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const fd = new FormData(e.target);
  const id = fd.get("id");
  const payload = {
    id: id ? Number(id) : null,
    sku: fd.get("sku"),
    modelName: fd.get("modelName"),
    brand: fd.get("brand"),
    category: fd.get("category"),
    colorway: fd.get("colorway"),
    primaryColor: fd.get("primaryColor"),
    sizeRange: fd.get("sizeRange"),
    availableSizes: fd.get("availableSizes"),
    material: fd.get("material"),
    priceUsd: Number(fd.get("priceUsd")),
    stockQuantity: Number(fd.get("stockQuantity")),
    featured: fd.get("featured") === "true",
    imageUrl: fd.get("imageUrl"),
    description: fd.get("description")
  };

  const res = await fetch(id ? `${API}/shoes/${id}` : `${API}/shoes`, {
    method: id ? "PUT" : "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload)
  });
  if (res.ok) {
    document.getElementById("shoeModal").classList.add("hidden");
    showToast("Saved to MySQL");
    await loadShoes();
    await loadManagerDashboard();
  } else {
    const err = await res.json();
    showToast(err.error || "Failed to save shoe");
  }
});

async function deleteShoe(id) {
  const res = await fetch(`${API}/shoes/${id}`, { method: "DELETE" });
  if (res.ok) {
    showToast("Shoe removed");
    await loadShoes();
    await loadManagerDashboard();
  } else {
    showToast("Cannot delete shoe referenced by existing orders");
  }
}

document.getElementById("tabCustomer").addEventListener("click", () => {
  document.getElementById("tabCustomer").classList.add("active");
  document.getElementById("tabManager").classList.remove("active");
  document.getElementById("customerLoginForm").classList.remove("hidden");
  document.getElementById("managerLoginForm").classList.add("hidden");
});

document.getElementById("tabManager").addEventListener("click", () => {
  document.getElementById("tabManager").classList.add("active");
  document.getElementById("tabCustomer").classList.remove("active");
  document.getElementById("managerLoginForm").classList.remove("hidden");
  document.getElementById("customerLoginForm").classList.add("hidden");
});

document.getElementById("customerLoginForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const fd = new FormData(e.target);
  const res = await fetch(`${API}/customers/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(Object.fromEntries(fd.entries()))
  });
  if (res.ok) {
    state.customer = await res.json();
    state.role = "CUSTOMER";
    document.getElementById("rolePill").textContent = "CUSTOMER";
    document.getElementById("userBanner").textContent =
      `${state.customer.firstName} ${state.customer.lastName} • Age ${state.customer.age} • ${state.customer.location}, ${state.customer.city}`;
    document.getElementById("btnManagerView").classList.add("hidden");
    document.getElementById("authModal").classList.add("hidden");
    await refreshCart();
    switchView("shop");
    showToast(`Welcome, ${state.customer.firstName}!`);
  }
});

document.getElementById("managerLoginForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const fd = new FormData(e.target);
  const res = await fetch(`${API}/auth/manager`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ password: fd.get("managerPassword") })
  });
  const errEl = document.getElementById("managerAuthError");
  if (res.ok) {
    state.role = "MANAGER";
    errEl.classList.add("hidden");
    document.getElementById("rolePill").textContent = "MANAGER";
    document.getElementById("userBanner").textContent = "Authenticated Manager Session";
    document.getElementById("btnManagerView").classList.remove("hidden");
    document.getElementById("authModal").classList.add("hidden");
    switchView("manager");
    showToast("Manager portal unlocked");
  } else {
    errEl.textContent = "Invalid manager password.";
    errEl.classList.remove("hidden");
  }
});

function switchView(view) {
  document.getElementById("storefrontSection").classList.toggle("hidden", view !== "shop");
  document.getElementById("ordersSection").classList.toggle("hidden", view !== "orders");
  document.getElementById("managerSection").classList.toggle("hidden", view !== "manager");
  if (view === "orders") loadOrdersView();
  if (view === "manager") loadManagerDashboard();
}

document.getElementById("btnShopView").addEventListener("click", () => switchView("shop"));
document.getElementById("btnOrdersView").addEventListener("click", () => switchView("orders"));
document.getElementById("btnManagerView").addEventListener("click", () => switchView("manager"));
document.getElementById("btnSwitchRole").addEventListener("click", () => document.getElementById("authModal").classList.remove("hidden"));
document.getElementById("btnOpenCart").addEventListener("click", () => {
  if (!state.customer) {
    document.getElementById("authModal").classList.remove("hidden");
    return;
  }
  updateFulfillmentSchedule();
  updateCartUI();
  document.getElementById("cartModal").classList.remove("hidden");
});
document.getElementById("btnCloseCart").addEventListener("click", () => document.getElementById("cartModal").classList.add("hidden"));
document.getElementById("btnCloseShoeModal").addEventListener("click", () => document.getElementById("shoeModal").classList.add("hidden"));
document.getElementById("fulfillmentMethod").addEventListener("change", updateFulfillmentSchedule);

["searchInput", "filterColor", "filterColorway", "filterSizeRange", "filterExactSize", "filterMaterial", "filterCategory", "sortBy", "inStockOnly"]
  .forEach((id) => document.getElementById(id).addEventListener("input", loadShoes));

document.getElementById("btnResetFilters").addEventListener("click", () => {
  ["searchInput"].forEach((id) => (document.getElementById(id).value = ""));
  ["filterColor", "filterColorway", "filterSizeRange", "filterMaterial", "filterCategory"].forEach((id) => (document.getElementById(id).value = "all"));
  document.getElementById("filterExactSize").value = "any";
  document.getElementById("sortBy").value = "featured";
  document.getElementById("inStockOnly").checked = false;
  loadShoes();
});

updateFulfillmentSchedule();
loadShoes();
