package com.sneakylink.store.controller;

import com.sneakylink.store.model.*;
import com.sneakylink.store.service.CustomerService;
import com.sneakylink.store.service.StoreService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin
public class StoreApiController {

    private final StoreService storeService;
    private final CustomerService customerService;

    @Value("${sneakylink.manager.password:SneakyAdmin2026!}")
    private String managerPassword;

    public StoreApiController(StoreService storeService, CustomerService customerService) {
        this.storeService = storeService;
        this.customerService = customerService;
    }

    @GetMapping("/shoes")
    public List<Shoe> listShoes(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String brand,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String primaryColor,
        @RequestParam(required = false) String colorway,
        @RequestParam(required = false) String sizeRange,
        @RequestParam(required = false) String exactSize,
        @RequestParam(required = false) String material,
        @RequestParam(required = false) Boolean inStockOnly,
        @RequestParam(required = false, defaultValue = "featured") String sortBy
    ) {
        return storeService.findShoes(
            search, brand, category, primaryColor, colorway,
            sizeRange, exactSize, material, inStockOnly, sortBy
        );
    }

    @PostMapping("/shoes")
    public ResponseEntity<Shoe> createShoe(@RequestBody Shoe shoe) {
        return ResponseEntity.status(HttpStatus.CREATED).body(storeService.createShoe(shoe));
    }

    @PutMapping("/shoes/{id}")
    public Shoe updateShoe(@PathVariable Integer id, @RequestBody Shoe shoe) {
        return storeService.updateShoe(id, shoe);
    }

    @DeleteMapping("/shoes/{id}")
    public ResponseEntity<Void> deleteShoe(@PathVariable Integer id) {
        storeService.deleteShoe(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/customers/login")
    public CustomerProfile loginCustomer(@RequestBody CustomerLoginRequest request) {
        return customerService.loginOrRegister(request);
    }

    @GetMapping("/customers/{id}")
    public CustomerProfile getCustomer(@PathVariable Integer id) {
        return customerService.getById(id);
    }

    @PostMapping("/auth/manager")
    public ResponseEntity<?> authenticateManager(@RequestBody ManagerAuthRequest request) {
        if (request != null && managerPassword.equals(request.password())) {
            return ResponseEntity.ok(Map.of("authenticated", true, "role", "MANAGER"));
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(Map.of("authenticated", false, "message", "Invalid manager password."));
    }

    @GetMapping("/cart/{customerId}")
    public CartResponse getCart(@PathVariable Integer customerId) {
        return storeService.getCartByCustomer(customerId);
    }

    @PostMapping("/cart/items")
    public CartResponse addToCart(@RequestBody CartAddRequest request) {
        return storeService.addToCart(request);
    }

    @PutMapping("/cart/items/{cartItemId}")
    public CartResponse updateCartItem(
        @PathVariable Integer cartItemId,
        @RequestParam Integer customerId,
        @RequestBody CartQuantityUpdateRequest request
    ) {
        return storeService.updateCartItemQuantity(customerId, cartItemId, request.quantity());
    }

    @DeleteMapping("/cart/items/{cartItemId}")
    public CartResponse removeCartItem(
        @PathVariable Integer cartItemId,
        @RequestParam Integer customerId
    ) {
        return storeService.removeCartItem(customerId, cartItemId);
    }

    @PostMapping("/orders/checkout")
    public OrderSummary checkout(@RequestBody CheckoutRequest request) {
        return storeService.checkout(request);
    }

    @GetMapping("/orders")
    public List<OrderSummary> getOrders(@RequestParam(required = false) Integer customerId) {
        return storeService.getOrders(customerId);
    }

    @GetMapping("/orders/summary")
    public OrderCountsSummary getOrderSummary() {
        return storeService.getOrderCounts();
    }

    @PatchMapping("/orders/{orderId}/status")
    public OrderSummary updateOrderStatus(
        @PathVariable Integer orderId,
        @RequestBody OrderStatusUpdateRequest request
    ) {
        return storeService.updateOrderStatus(orderId, request.deliveryStatus());
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<Map<String, String>> handleBadRequest(RuntimeException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }
}
