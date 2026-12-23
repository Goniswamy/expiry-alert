import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) throws IOException {
        ExpiryManager manager = new ExpiryManager();
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // Separate HTML Pages
        server.createContext("/", ex -> sendResponse(ex, 200, "text/html", getDashboardPage()));
        server.createContext("/add", ex -> sendResponse(ex, 200, "text/html", getAddProductPage()));
        server.createContext("/products", ex -> sendResponse(ex, 200, "text/html", getAllProductsPage()));

        // Backend APIs
        server.createContext("/api/products", ex ->
            sendResponse(ex, 200, "application/json", manager.getProductsAsJson())
        );

        server.createContext("/api/add", ex -> {
            Map<String, String> params = parseQuery(ex.getRequestURI().getRawQuery());
            String result = manager.addProduct(
                params.getOrDefault("name", ""),
                params.getOrDefault("category", "Food"),
                params.getOrDefault("expiryDate", "")
            );
            sendResponse(ex, result.equals("OK") ? 200 : 400, "text/plain", result);
        });

        server.createContext("/api/delete", ex -> {
            Map<String, String> params = parseQuery(ex.getRequestURI().getRawQuery());
            try {
                int id = Integer.parseInt(params.getOrDefault("id", "-1"));
                boolean removed = manager.deleteProduct(id);
                sendResponse(ex, removed ? 200 : 404, "text/plain", removed ? "Deleted" : "Not found");
            } catch (NumberFormatException e) {
                sendResponse(ex, 400, "text/plain", "Invalid ID");
            }
        });

        server.start();
        System.out.println("ExpiryAlert is LIVE at: http://localhost:8080");
    }

    private static void sendResponse(HttpExchange exchange, int code, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=UTF-8");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isEmpty()) return map;
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2) {
                map.put(
                    URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                    URLDecoder.decode(parts[1], StandardCharsets.UTF_8)
                );
            }
        }
        return map;
    }

    // Shared CSS & Top Navigation Bar (uses .replace so CSS % signs never crash)
    private static String getHeaderAndStyle(String activePage) {
        String dashCls = activePage.equals("dash") ? "nav-link active" : "nav-link";
        String addCls  = activePage.equals("add")  ? "nav-link active" : "nav-link";
        String listCls = activePage.equals("list") ? "nav-link active" : "nav-link";

        String template = """
            <meta charset="UTF-8" />
            <meta name="viewport" content="width=device-width, initial-scale=1.0" />
            <title>ExpiryAlert – Smart Product Tracker</title>
            <style>
              * { box-sizing: border-box; margin: 0; padding: 0; font-family: 'Segoe UI', system-ui, sans-serif; }
              body { background: #0f172a; color: #e2e8f0; min-height: 100vh; }

              header {
                background: #1e293b;
                border-bottom: 1px solid #334155;
                padding: 14px 32px;
                display: flex;
                justify-content: space-between;
                align-items: center;
                flex-wrap: wrap;
                gap: 12px;
              }
              .brand { display: flex; align-items: center; gap: 10px; text-decoration: none; color: #f8fafc; }
              .brand-dot { width: 12px; height: 12px; border-radius: 50%; background: #38bdf8; }
              .brand h1 { font-size: 20px; }

              nav { display: flex; gap: 8px; }
              .nav-link {
                color: #94a3b8;
                text-decoration: none;
                padding: 8px 16px;
                border-radius: 8px;
                font-size: 14px;
                font-weight: 500;
              }
              .nav-link:hover { background: #0f172a; color: #f8fafc; }
              .nav-link.active { background: #38bdf8; color: #0f172a; font-weight: 700; }

              .container { max-width: 1080px; margin: 32px auto; padding: 0 18px; }
              .page-title { font-size: 24px; color: #f8fafc; margin-bottom: 6px; }
              .page-sub { font-size: 14px; color: #94a3b8; margin-bottom: 24px; }

              .stats {
                display: grid;
                grid-template-columns: repeat(auto-fit, minmax(210px, 1fr));
                gap: 16px;
                margin-bottom: 28px;
              }
              .stat-card {
                background: #1e293b;
                border: 1px solid #334155;
                border-radius: 12px;
                padding: 20px;
                border-top: 4px solid #38bdf8;
              }
              .stat-card.safe { border-top-color: #22c55e; }
              .stat-card.soon { border-top-color: #f59e0b; }
              .stat-card.expired { border-top-color: #ef4444; }
              .stat-card span { font-size: 13px; color: #94a3b8; }
              .stat-card h2 { font-size: 34px; margin-top: 6px; color: #f8fafc; }

              .panel {
                background: #1e293b;
                border: 1px solid #334155;
                border-radius: 12px;
                padding: 24px;
                margin-bottom: 24px;
              }
              .panel h3 { font-size: 16px; color: #f8fafc; margin-bottom: 16px; }

              .form-group { margin-bottom: 16px; }
              label { display: block; font-size: 13px; color: #cbd5e1; margin-bottom: 6px; }
              input, select {
                width: 100%;
                background: #0f172a;
                color: #f8fafc;
                border: 1px solid #334155;
                padding: 12px 14px;
                border-radius: 8px;
                font-size: 14px;
              }
              input:focus, select:focus { outline: none; border-color: #38bdf8; }

              .btn {
                display: inline-block;
                background: #38bdf8;
                color: #0f172a;
                border: none;
                padding: 11px 22px;
                border-radius: 8px;
                font-weight: 700;
                font-size: 14px;
                cursor: pointer;
                text-decoration: none;
              }
              .btn:hover { background: #7dd3fc; }
              .btn-secondary { background: #0f172a; color: #e2e8f0; border: 1px solid #334155; margin-left: 8px; }
              .btn-secondary:hover { background: #263348; }

              .alert-msg { margin-top: 12px; font-size: 14px; }
              .alert-msg.err { color: #f87171; }
              .alert-msg.ok { color: #4ade80; }

              .toolbar {
                display: flex;
                flex-wrap: wrap;
                justify-content: space-between;
                align-items: center;
                gap: 12px;
                margin-bottom: 16px;
              }
              .tabs { display: flex; gap: 8px; flex-wrap: wrap; }
              .tab {
                background: #0f172a;
                color: #94a3b8;
                border: 1px solid #334155;
                padding: 7px 14px;
                border-radius: 999px;
                font-size: 13px;
                cursor: pointer;
              }
              .tab.active { background: #38bdf8; color: #0f172a; border-color: #38bdf8; font-weight: 600; }
              .toolbar input { width: 260px; }

              table { width: 100%; border-collapse: collapse; font-size: 14px; }
              th, td { text-align: left; padding: 13px 12px; border-bottom: 1px solid #334155; }
              th { color: #94a3b8; font-size: 12px; text-transform: uppercase; letter-spacing: 0.05em; }
              tr:hover td { background: #263348; }

              .badge { padding: 4px 10px; border-radius: 999px; font-size: 12px; font-weight: 600; display: inline-block; }
              .badge.safe { background: rgba(34,197,94,0.18); color: #4ade80; }
              .badge.soon { background: rgba(245,158,11,0.18); color: #fbbf24; }
              .badge.expired { background: rgba(239,68,68,0.18); color: #f87171; }
              .cat-tag { background: #0f172a; border: 1px solid #334155; padding: 3px 9px; border-radius: 6px; font-size: 12px; color: #cbd5e1; }

              button.del {
                background: rgba(239,68,68,0.15);
                color: #f87171;
                border: 1px solid rgba(239,68,68,0.3);
                padding: 6px 12px;
                border-radius: 6px;
                cursor: pointer;
                font-size: 12px;
              }
              button.del:hover { background: rgba(239,68,68,0.3); }
            </style>
            <header>
              <a href="/" class="brand">
                <div class="brand-dot"></div>
                <h1>ExpiryAlert</h1>
              </a>
              <nav>
                <a href="/" class="__DASH__">Dashboard</a>
                <a href="/add" class="__ADD__">Add Product</a>
                <a href="/products" class="__LIST__">All Products</a>
              </nav>
            </header>
            """;

        return template
            .replace("__DASH__", dashCls)
            .replace("__ADD__", addCls)
            .replace("__LIST__", listCls);
    }

    // PAGE 1: Dashboard (/)
    private static String getDashboardPage() {
        return "<!DOCTYPE html><html lang='en'><head>" + getHeaderAndStyle("dash") + "</head><body>" + """
            <div class="container">
              <h2 class="page-title">ExpiryAlert Dashboard</h2>
              <p class="page-sub">Track food, medicine, and household items before they expire.</p>

              <div class="stats">
                <div class="stat-card"><span>Total Tracked</span><h2 id="totalCount">0</h2></div>
                <div class="stat-card safe"><span>Safe</span><h2 id="safeCount">0</h2></div>
                <div class="stat-card soon"><span>Expiring Soon (&le; 7d)</span><h2 id="soonCount">0</h2></div>
                <div class="stat-card expired"><span>Expired</span><h2 id="expiredCount">0</h2></div>
              </div>

              <div class="panel">
                <h3>Priority Alerts (Expired & Expiring Soon)</h3>
                <table>
                  <thead>
                    <tr>
                      <th>Product</th>
                      <th>Category</th>
                      <th>Expiry Date</th>
                      <th>Days Remaining</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody id="alertTable"></tbody>
                </table>
                <div style="margin-top: 20px;">
                  <a href="/add" class="btn">+ Add New Product</a>
                  <a href="/products" class="btn btn-secondary">View All Products</a>
                </div>
              </div>
            </div>

            <script>
              fetch('/api/products')
                .then(r => r.json())
                .then(data => {
                  document.getElementById('totalCount').textContent = data.length;
                  document.getElementById('safeCount').textContent = data.filter(p => p.status === 'Safe').length;
                  document.getElementById('soonCount').textContent = data.filter(p => p.status === 'Expiring Soon').length;
                  document.getElementById('expiredCount').textContent = data.filter(p => p.status === 'Expired').length;

                  const alerts = data.filter(p => p.status !== 'Safe');
                  const tbody = document.getElementById('alertTable');
                  if (alerts.length === 0) {
                    tbody.innerHTML = '<tr><td colspan="5" style="text-align:center;color:#4ade80;padding:20px;">All products are safe!</td></tr>';
                    return;
                  }
                  tbody.innerHTML = alerts.map(p => {
                    const cls = p.status === 'Expired' ? 'expired' : 'soon';
                    const days = p.daysLeft < 0 ? `${Math.abs(p.daysLeft)} days ago` : `${p.daysLeft} days left`;
                    return `<tr>
                      <td><strong>${p.name}</strong></td>
                      <td><span class="cat-tag">${p.category}</span></td>
                      <td>${p.expiryDate}</td>
                      <td>${days}</td>
                      <td><span class="badge ${cls}">${p.status}</span></td>
                    </tr>`;
                  }).join('');
                });
            </script>
            </body></html>
            """;
    }

    // PAGE 2: Add Product (/add)
    private static String getAddProductPage() {
        return "<!DOCTYPE html><html lang='en'><head>" + getHeaderAndStyle("add") + "</head><body>" + """
            <div class="container" style="max-width: 600px;">
              <h2 class="page-title">Add New Product</h2>
              <p class="page-sub">Enter product details and its expiry date to start tracking.</p>

              <div class="panel">
                <form id="addForm">
                  <div class="form-group">
                    <label for="name">Product Name</label>
                    <input type="text" id="name" placeholder="e.g. Amul Milk, Vitamin C, Soap" required />
                  </div>
                  <div class="form-group">
                    <label for="category">Category</label>
                    <select id="category">
                      <option value="Food">Food</option>
                      <option value="Medicine">Medicine</option>
                      <option value="Household">Household</option>
                    </select>
                  </div>
                  <div class="form-group">
                    <label for="expiryDate">Expiry Date</label>
                    <input type="date" id="expiryDate" required />
                  </div>
                  <button type="submit" class="btn">Save Product</button>
                  <a href="/products" class="btn btn-secondary">Cancel</a>
                </form>
                <div id="msg" class="alert-msg"></div>
              </div>
            </div>

            <script>
              document.getElementById('addForm').addEventListener('submit', async (e) => {
                e.preventDefault();
                const name = encodeURIComponent(document.getElementById('name').value.trim());
                const category = encodeURIComponent(document.getElementById('category').value);
                const expiryDate = encodeURIComponent(document.getElementById('expiryDate').value);

                const res = await fetch(`/api/add?name=${name}&category=${category}&expiryDate=${expiryDate}`);
                const msg = document.getElementById('msg');
                if (res.ok) {
                  msg.className = 'alert-msg ok';
                  msg.textContent = 'Product added successfully! Redirecting to All Products...';
                  setTimeout(() => window.location.href = '/products', 800);
                } else {
                  msg.className = 'alert-msg err';
                  msg.textContent = await res.text();
                }
              });
            </script>
            </body></html>
            """;
    }

    // PAGE 3: All Products (/products)
    private static String getAllProductsPage() {
        return "<!DOCTYPE html><html lang='en'><head>" + getHeaderAndStyle("list") + "</head><body>" + """
            <div class="container">
              <h2 class="page-title">All Tracked Products</h2>
              <p class="page-sub">Search, filter by expiry status, or delete products.</p>

              <div class="panel">
                <div class="toolbar">
                  <div class="tabs">
                    <button class="tab active" onclick="setFilter('All', this)">All</button>
                    <button class="tab" onclick="setFilter('Safe', this)">Safe</button>
                    <button class="tab" onclick="setFilter('Expiring Soon', this)">Expiring Soon</button>
                    <button class="tab" onclick="setFilter('Expired', this)">Expired</button>
                  </div>
                  <input type="text" id="searchInput" placeholder="Search product by name..." />
                </div>
                <table>
                  <thead>
                    <tr>
                      <th>ID</th>
                      <th>Product Name</th>
                      <th>Category</th>
                      <th>Expiry Date</th>
                      <th>Days Remaining</th>
                      <th>Status</th>
                      <th>Action</th>
                    </tr>
                  </thead>
                  <tbody id="productTable"></tbody>
                </table>
              </div>
            </div>

            <script>
              let allProducts = [];
              let currentFilter = 'All';

              async function loadProducts() {
                const res = await fetch('/api/products');
                allProducts = await res.json();
                render();
              }

              function setFilter(status, btn) {
                currentFilter = status;
                document.querySelectorAll('.tab').forEach(t => t.classList.remove('active'));
                btn.classList.add('active');
                render();
              }

              function render() {
                const q = document.getElementById('searchInput').value.toLowerCase();
                const list = allProducts.filter(p =>
                  (currentFilter === 'All' || p.status === currentFilter) &&
                  p.name.toLowerCase().includes(q)
                );

                const tbody = document.getElementById('productTable');
                if (list.length === 0) {
                  tbody.innerHTML = '<tr><td colspan="7" style="text-align:center;color:#94a3b8;padding:24px;">No matching products found.</td></tr>';
                  return;
                }

                tbody.innerHTML = list.map(p => {
                  const cls = p.status === 'Safe' ? 'safe' : p.status === 'Expiring Soon' ? 'soon' : 'expired';
                  const days = p.daysLeft < 0 ? `${Math.abs(p.daysLeft)} days ago` : `${p.daysLeft} days left`;
                  return `<tr>
                    <td>#${p.id}</td>
                    <td><strong>${p.name}</strong></td>
                    <td><span class="cat-tag">${p.category}</span></td>
                    <td>${p.expiryDate}</td>
                    <td>${days}</td>
                    <td><span class="badge ${cls}">${p.status}</span></td>
                    <td><button class="del" onclick="deleteProduct(${p.id})">Delete</button></td>
                  </tr>`;
                }).join('');
              }

              async function deleteProduct(id) {
                await fetch(`/api/delete?id=${id}`);
                loadProducts();
              }

              document.getElementById('searchInput').addEventListener('input', render);
              loadProducts();
            </script>
            </body></html>
            """;
    }
}