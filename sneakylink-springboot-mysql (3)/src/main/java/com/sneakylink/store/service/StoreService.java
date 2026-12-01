package com.sneakylink.store.service;

import com.sneakylink.store.model.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class StoreService {

    private final JdbcTemplate jdbc;
    private final CustomerService customerService;

    public StoreService(JdbcTemplate jdbc, CustomerService customerService) {
        this.jdbc = jdbc;
        this.customerService = customerService;
    }

    public List<Shoe> findShoes(
        String search,
        String brand,
        String category,
        String primaryColor,
        String colorway,
        String sizeRange,
        String exactSize,
        String material,
        Boolean inStockOnly,
        String sortBy
    ) {
        StringBuilder sql = new StringBuilder("""
            SELECT id, sku, model_name, brand, category, colorway, primary_color,
                   size_range, available_sizes, material, price_usd, stock_quantity,
                   featured, image_url, description
            FROM shoes
            WHERE 1=1
            """);

        java.util.List<Object> params = new java.util.ArrayList<>();

        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(model_name) LIKE ? OR LOWER(brand) LIKE ? OR LOWER(sku) LIKE ? OR LOWER(colorway) LIKE ? OR LOWER(material) LIKE ?)");
            String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
            for (int i = 0; i < 5; i++) params.add(pattern);
        }
        if (brand != null && !brand.isBlank() && !"all".equalsIgnoreCase(brand)) {
            sql.append(" AND LOWER(brand) = ?");
            params.add(brand.trim().toLowerCase(Locale.ROOT));
        }
        if (category != null && !category.isBlank() && !"all".equalsIgnoreCase(category)) {
            sql.append(" AND LOWER(category) = ?");
            params.add(category.trim().toLowerCase(Locale.ROOT));
        }
        if (primaryColor != null && !primaryColor.isBlank() && !"all".equalsIgnoreCase(primaryColor)) {
            sql.append(" AND LOWER(primary_color) = ?");
            params.add(primaryColor.trim().toLowerCase(Locale.ROOT));
        }
        if (colorway != null && !colorway.isBlank() && !"all".equalsIgnoreCase(colorway)) {
            sql.append(" AND LOWER(colorway) = ?");
            params.add(colorway.trim().toLowerCase(Locale.ROOT));
        }
        if (sizeRange != null && !sizeRange.isBlank() && !"all".equalsIgnoreCase(sizeRange)) {
            sql.append(" AND LOWER(size_range) = ?");
            params.add(sizeRange.trim().toLowerCase(Locale.ROOT));
        }
        if (exactSize != null && !exactSize.isBlank() && !"any".equalsIgnoreCase(exactSize)) {
            sql.append(" AND FIND_IN_SET(?, available_sizes) > 0");
            params.add(exactSize.trim());
        }
        if (material != null && !material.isBlank() && !"all".equalsIgnoreCase(material)) {
            sql.append(" AND LOWER(material) = ?");
            params.add(material.trim().toLowerCase(Locale.ROOT));
        }
        if (Boolean.TRUE.equals(inStockOnly)) {
            sql.append(" AND stock_quantity > 0");
        }

        String orderClause = switch (sortBy == null ? "featured" : sortBy.toLowerCase(Locale.ROOT)) {
            case "price_asc" -> " ORDER BY price_usd ASC, id ASC";
            case "price_desc" -> " ORDER BY price_usd DESC, id ASC";
            case "name_asc" -> " ORDER BY model_name ASC";
            default -> " ORDER BY featured DESC, id ASC";
        };
        sql.append(orderClause);

        return jdbc.query(sql.toString(), (rs, rowNum) -> new Shoe(
            rs.getInt("id"),
            rs.getString("sku"),
            rs.getString("model_name"),
            rs.getString("brand"),
            rs.getString("category"),
            rs.getString("colorway"),
            rs.getString("primary_color"),
            rs.getString("size_range"),
            rs.getString("available_sizes"),
            rs.getString("material"),
            rs.getBigDecimal("price_usd"),
            rs.getInt("stock_quantity"),
            rs.getBoolean("featured"),
            rs.getString("image_url"),
            rs.getString("description")
        ), params.toArray());
    }

    @Transactional
    public Shoe createShoe(Shoe shoe) {
        String sql = """
            INSERT INTO shoes (
                sku, model_name, brand, category, colorway, primary_color,
                size_range, available_sizes, material, price_usd, stock_quantity,
                featured, image_url, description
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, shoe.sku());
            ps.setString(2, shoe.modelName());
            ps.setString(3, shoe.brand());
            ps.setString(4, shoe.category());
            ps.setString(5, shoe.colorway());
            ps.setString(6, shoe.primaryColor());
            ps.setString(7, shoe.sizeRange());
            ps.setString(8, shoe.availableSizes());
            ps.setString(9, shoe.material());
            ps.setBigDecimal(10, shoe.priceUsd());
            ps.setInt(11, shoe.stockQuantity());
            ps.setBoolean(12, Boolean.TRUE.equals(shoe.featured()));
            ps.setString(13, shoe.imageUrl());
            ps.setString(14, shoe.description());
            return ps;
        }, keyHolder);

        int id = keyHolder.getKey().intValue();
        return getShoeById(id);
    }

    @Transactional
    public Shoe updateShoe(Integer id, Shoe shoe) {
        int updated = jdbc.update("""
            UPDATE shoes
            SET sku = ?, model_name = ?, brand = ?, category = ?, colorway = ?,
                primary_color = ?, size_range = ?, available_sizes = ?, material = ?,
                price_usd = ?, stock_quantity = ?, featured = ?, image_url = ?, description = ?
            WHERE id = ?
            """,
            shoe.sku(), shoe.modelName(), shoe.brand(), shoe.category(), shoe.colorway(),
            shoe.primaryColor(), shoe.sizeRange(), shoe.availableSizes(), shoe.material(),
            shoe.priceUsd(), shoe.stockQuantity(), Boolean.TRUE.equals(shoe.featured()),
            shoe.imageUrl(), shoe.description(), id
        );
        if (updated == 0) {
            throw new IllegalArgumentException("Shoe not found with id: " + id);
        }
        return getShoeById(id);
    }

    @Transactional
    public void deleteShoe(Integer id) {
        jdbc.update("DELETE FROM shoes WHERE id = ?", id);
    }

    public Shoe getShoeById(Integer id) {
        List<Shoe> rows = jdbc.query("""
            SELECT id, sku, model_name, brand, category, colorway, primary_color,
                   size_range, available_sizes, material, price_usd, stock_quantity,
                   featured, image_url, description
            FROM shoes WHERE id = ?
            """, (rs, rowNum) -> new Shoe(
            rs.getInt("id"),
            rs.getString("sku"),
            rs.getString("model_name"),
            rs.getString("brand"),
            rs.getString("category"),
            rs.getString("colorway"),
            rs.getString("primary_color"),
            rs.getString("size_range"),
            rs.getString("available_sizes"),
            rs.getString("material"),
            rs.getBigDecimal("price_usd"),
            rs.getInt("stock_quantity"),
            rs.getBoolean("featured"),
            rs.getString("image_url"),
            rs.getString("description")
        ), id);

        if (rows.isEmpty()) {
            throw new IllegalArgumentException("Shoe not found with id: " + id);
        }
        return rows.get(0);
    }

    @Transactional
    public CartResponse addToCart(CartAddRequest req) {
        customerService.ensureActiveCartExists(req.customerId());
        Integer cartId = jdbc.queryForObject(
            "SELECT id FROM shopping_carts WHERE customer_id = ?",
            Integer.class,
            req.customerId()
        );

        Shoe shoe = getShoeById(req.shoeId());
        int qtyToAdd = (req.quantity() == null || req.quantity() < 1) ? 1 : req.quantity();
        if (shoe.stockQuantity() < qtyToAdd) {
            throw new IllegalStateException("Insufficient stock for " + shoe.modelName());
        }

        String chosenSize = (req.selectedSize() == null || req.selectedSize().isBlank())
            ? shoe.availableSizes().split(",")[0].trim()
            : req.selectedSize().trim();

        jdbc.update("""
            INSERT INTO cart_items (cart_id, shoe_id, selected_size, quantity, unit_price_usd)
            VALUES (?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                quantity = quantity + VALUES(quantity),
                unit_price_usd = VALUES(unit_price_usd),
                updated_at = CURRENT_TIMESTAMP
            """, cartId, shoe.id(), chosenSize, qtyToAdd, shoe.priceUsd());

        return getCartByCustomer(req.customerId());
    }

    @Transactional
    public CartResponse updateCartItemQuantity(Integer customerId, Integer cartItemId, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            jdbc.update("DELETE FROM cart_items WHERE id = ?", cartItemId);
        } else {
            jdbc.update("UPDATE cart_items SET quantity = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", quantity, cartItemId);
        }
        return getCartByCustomer(customerId);
    }

    @Transactional
    public CartResponse removeCartItem(Integer customerId, Integer cartItemId) {
        jdbc.update("DELETE FROM cart_items WHERE id = ?", cartItemId);
        return getCartByCustomer(customerId);
    }

    public CartResponse getCartByCustomer(Integer customerId) {
        customerService.ensureActiveCartExists(customerId);
        Integer cartId = jdbc.queryForObject(
            "SELECT id FROM shopping_carts WHERE customer_id = ?",
            Integer.class,
            customerId
        );
        String status = jdbc.queryForObject(
            "SELECT status FROM shopping_carts WHERE id = ?",
            String.class,
            cartId
        );

        List<CartItemView> items = jdbc.query("""
            SELECT ci.id AS cart_item_id, ci.cart_id, ci.shoe_id, s.sku, s.model_name,
                   s.brand, s.colorway, s.image_url, ci.selected_size, ci.quantity,
                   s.price_usd AS unit_price_usd,
                   (ci.quantity * s.price_usd) AS line_total_usd,
                   s.stock_quantity AS stock_available
            FROM cart_items ci
            JOIN shoes s ON ci.shoe_id = s.id
            WHERE ci.cart_id = ?
            ORDER BY ci.id ASC
            """, (rs, rowNum) -> new CartItemView(
            rs.getInt("cart_item_id"),
            rs.getInt("cart_id"),
            rs.getInt("shoe_id"),
            rs.getString("sku"),
            rs.getString("model_name"),
            rs.getString("brand"),
            rs.getString("colorway"),
            rs.getString("image_url"),
            rs.getString("selected_size"),
            rs.getInt("quantity"),
            rs.getBigDecimal("unit_price_usd"),
            rs.getBigDecimal("line_total_usd"),
            rs.getInt("stock_available")
        ), cartId);

        int totalItems = items.stream().mapToInt(CartItemView::quantity).sum();
        BigDecimal subtotal = items.stream()
            .map(CartItemView::lineTotalUsd)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new CartResponse(cartId, customerId, status, totalItems, subtotal, items);
    }

    @Transactional
    public OrderSummary checkout(CheckoutRequest req) {
        CartResponse cart = getCartByCustomer(req.customerId());
        if (cart.items().isEmpty()) {
            throw new IllegalStateException("Shopping cart is empty.");
        }

        for (CartItemView item : cart.items()) {
            int deducted = jdbc.update("""
                UPDATE shoes
                SET stock_quantity = stock_quantity - ?
                WHERE id = ? AND stock_quantity >= ?
                """, item.quantity(), item.shoeId(), item.quantity());
            if (deducted == 0) {
                throw new IllegalStateException("Not enough stock for " + item.modelName());
            }
        }

        String method = "pickup".equalsIgnoreCase(req.fulfillmentMethod()) ? "pickup" : "delivery";
        String schedule = (req.fulfillmentSchedule() != null && !req.fulfillmentSchedule().isBlank())
            ? req.fulfillmentSchedule().trim()
            : generateSchedule(method);
        String paymentMethod = (req.paymentMethod() != null && !req.paymentMethod().isBlank())
            ? req.paymentMethod().trim()
            : "Card / Instant Transfer";
        String initialStatus = "pickup".equals(method) ? "ready_for_pickup" : "processing";
        String orderNumber = "ORD-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
            + UUID.randomUUID().toString().substring(0, 5).toUpperCase(Locale.ROOT);

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement("""
                INSERT INTO orders (
                    order_number, customer_id, cart_id, fulfillment_method,
                    fulfillment_schedule, payment_method, delivery_status, payment_status,
                    total_items, total_amount_usd, delivery_location, delivery_city, delivery_notes
                ) VALUES (?, ?, ?, ?, ?, ?, ?, 'paid', ?, ?, ?, ?, ?)
                """, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, orderNumber);
            ps.setInt(2, req.customerId());
            ps.setInt(3, cart.cartId());
            ps.setString(4, method);
            ps.setString(5, schedule);
            ps.setString(6, paymentMethod);
            ps.setString(7, initialStatus);
            ps.setInt(8, cart.totalItems());
            ps.setBigDecimal(9, cart.subtotalUsd());
            ps.setString(10, req.deliveryLocation() != null ? req.deliveryLocation().trim() : "Main Showroom");
            ps.setString(11, req.deliveryCity() != null ? req.deliveryCity().trim() : "Bulawayo");
            ps.setString(12, req.deliveryNotes() != null ? req.deliveryNotes().trim() : "");
            return ps;
        }, keyHolder);

        Integer orderId = keyHolder.getKey().intValue();

        for (CartItemView item : cart.items()) {
            jdbc.update("""
                INSERT INTO order_items (order_id, shoe_id, selected_size, quantity, unit_price_usd)
                VALUES (?, ?, ?, ?, ?)
                """, orderId, item.shoeId(), item.selectedSize(), item.quantity(), item.unitPriceUsd());
        }

        jdbc.update("DELETE FROM cart_items WHERE cart_id = ?", cart.cartId());
        jdbc.update("UPDATE shopping_carts SET status = 'active', updated_at = CURRENT_TIMESTAMP WHERE id = ?", cart.cartId());

        return getOrderById(orderId);
    }

    public List<OrderSummary> getOrders(Integer customerId) {
        String baseSql = """
            SELECT o.id, o.order_number, o.customer_id,
                   CONCAT(c.first_name, ' ', c.last_name) AS customer_name,
                   c.id_number AS customer_id_number,
                   o.fulfillment_method, o.fulfillment_schedule, o.payment_method,
                   o.delivery_status, o.payment_status, o.total_items, o.total_amount_usd,
                   o.delivery_location, o.delivery_city,
                   DATE_FORMAT(o.ordered_at, '%Y-%m-%d %H:%i') AS ordered_at,
                   DATE_FORMAT(o.delivered_at, '%Y-%m-%d %H:%i') AS delivered_at
            FROM orders o
            JOIN customers c ON o.customer_id = c.id
            """;

        if (customerId != null) {
            return jdbc.query(baseSql + " WHERE o.customer_id = ? ORDER BY o.ordered_at DESC", (rs, i) -> mapOrder(rs), customerId);
        }
        return jdbc.query(baseSql + " ORDER BY o.ordered_at DESC", (rs, i) -> mapOrder(rs));
    }

    @Transactional
    public OrderSummary updateOrderStatus(Integer orderId, String status) {
        String normalized = status.trim().toLowerCase(Locale.ROOT);
        if ("delivered".equals(normalized)) {
            jdbc.update("""
                UPDATE orders
                SET delivery_status = 'delivered',
                    delivered_at = COALESCE(delivered_at, CURRENT_TIMESTAMP)
                WHERE id = ?
                """, orderId);
        } else {
            jdbc.update("""
                UPDATE orders
                SET delivery_status = ?
                WHERE id = ?
                """, normalized, orderId);
        }
        return getOrderById(orderId);
    }

    public OrderCountsSummary getOrderCounts() {
        long total = jdbc.queryForObject("SELECT COUNT(*) FROM orders", Long.class);
        long delivered = jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE delivery_status = 'delivered'", Long.class);
        long cancelled = jdbc.queryForObject("SELECT COUNT(*) FROM orders WHERE delivery_status = 'cancelled'", Long.class);
        long yetToBeDelivered = jdbc.queryForObject(
            "SELECT COUNT(*) FROM orders WHERE delivery_status NOT IN ('delivered', 'cancelled')",
            Long.class
        );
        BigDecimal revenue = jdbc.queryForObject(
            "SELECT COALESCE(SUM(total_amount_usd), 0.00) FROM orders WHERE delivery_status <> 'cancelled'",
            BigDecimal.class
        );
        return new OrderCountsSummary(total, delivered, yetToBeDelivered, cancelled, revenue);
    }

    private OrderSummary getOrderById(Integer orderId) {
        List<OrderSummary> rows = jdbc.query("""
            SELECT o.id, o.order_number, o.customer_id,
                   CONCAT(c.first_name, ' ', c.last_name) AS customer_name,
                   c.id_number AS customer_id_number,
                   o.fulfillment_method, o.fulfillment_schedule, o.payment_method,
                   o.delivery_status, o.payment_status, o.total_items, o.total_amount_usd,
                   o.delivery_location, o.delivery_city,
                   DATE_FORMAT(o.ordered_at, '%Y-%m-%d %H:%i') AS ordered_at,
                   DATE_FORMAT(o.delivered_at, '%Y-%m-%d %H:%i') AS delivered_at
            FROM orders o
            JOIN customers c ON o.customer_id = c.id
            WHERE o.id = ?
            """, (rs, i) -> mapOrder(rs), orderId);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("Order not found with id: " + orderId);
        }
        return rows.get(0);
    }

    private OrderSummary mapOrder(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new OrderSummary(
            rs.getInt("id"),
            rs.getString("order_number"),
            rs.getInt("customer_id"),
            rs.getString("customer_name"),
            rs.getString("customer_id_number"),
            rs.getString("fulfillment_method"),
            rs.getString("fulfillment_schedule"),
            rs.getString("payment_method"),
            rs.getString("delivery_status"),
            rs.getString("payment_status"),
            rs.getInt("total_items"),
            rs.getBigDecimal("total_amount_usd"),
            rs.getString("delivery_location"),
            rs.getString("delivery_city"),
            rs.getString("ordered_at"),
            rs.getString("delivered_at")
        );
    }

    private String generateSchedule(String method) {
        LocalDate today = LocalDate.now();
        if ("pickup".equals(method)) {
            return "Showroom Pickup: " + today.plusDays(1) + " (09:00 - 17:30)";
        }
        return "Est. Delivery: " + today.plusDays(2) + " to " + today.plusDays(4);
    }
}
