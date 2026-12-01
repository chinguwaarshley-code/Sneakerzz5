package com.sneakylink.store.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record Shoe(
    Integer id,
    String sku,
    String modelName,
    String brand,
    String category,
    String colorway,
    String primaryColor,
    String sizeRange,
    String availableSizes,
    String material,
    BigDecimal priceUsd,
    Integer stockQuantity,
    Boolean featured,
    String imageUrl,
    String description
) {}

public record CustomerLoginRequest(
    String firstName,
    String lastName,
    String idNumber,
    String email,
    String phoneNumber,
    String sex,
    LocalDate dateOfBirth,
    String location,
    String addressLine,
    String city,
    String country
) {}

public record CustomerProfile(
    Integer id,
    String customerCode,
    String firstName,
    String lastName,
    String idNumber,
    String email,
    String phoneNumber,
    String sex,
    LocalDate dateOfBirth,
    Integer age,
    String location,
    String addressLine,
    String city,
    String country
) {}

public record ManagerAuthRequest(
    String password
) {}

public record CartAddRequest(
    Integer customerId,
    Integer shoeId,
    String selectedSize,
    Integer quantity
) {}

public record CartQuantityUpdateRequest(
    Integer cartItemId,
    Integer quantity
) {}

public record CartItemView(
    Integer cartItemId,
    Integer cartId,
    Integer shoeId,
    String sku,
    String modelName,
    String brand,
    String colorway,
    String imageUrl,
    String selectedSize,
    Integer quantity,
    BigDecimal unitPriceUsd,
    BigDecimal lineTotalUsd,
    Integer stockAvailable
) {}

public record CartResponse(
    Integer cartId,
    Integer customerId,
    String status,
    Integer totalItems,
    BigDecimal subtotalUsd,
    List<CartItemView> items
) {}

public record CheckoutRequest(
    Integer customerId,
    String fulfillmentMethod,
    String fulfillmentSchedule,
    String paymentMethod,
    String deliveryLocation,
    String deliveryCity,
    String deliveryNotes
) {}

public record OrderSummary(
    Integer id,
    String orderNumber,
    Integer customerId,
    String customerName,
    String customerIdNumber,
    String fulfillmentMethod,
    String fulfillmentSchedule,
    String paymentMethod,
    String deliveryStatus,
    String paymentStatus,
    Integer totalItems,
    BigDecimal totalAmountUsd,
    String deliveryLocation,
    String deliveryCity,
    String orderedAt,
    String deliveredAt
) {}

public record OrderStatusUpdateRequest(
    String deliveryStatus
) {}

public record OrderCountsSummary(
    long totalOrders,
    long deliveredCount,
    long yetToBeDeliveredCount,
    long cancelledCount,
    BigDecimal totalRevenueUsd
) {}
