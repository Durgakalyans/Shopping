package com.example.shopping;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

@SpringBootApplication
@RestController
@RequestMapping("/api")
@CrossOrigin
public class Application {

    private final List<Product> products = List.of(
        new Product(1, "Wireless Headphones", "Bluetooth headphones with comfortable ear cushions.", new BigDecimal("2499.00"), "🎧"),
        new Product(2, "Smart Watch", "Everyday fitness tracking and notifications.", new BigDecimal("3999.00"), "⌚"),
        new Product(3, "Laptop Backpack", "Water-resistant backpack with laptop compartment.", new BigDecimal("1499.00"), "🎒"),
        new Product(4, "Mechanical Keyboard", "Compact keyboard for work and gaming.", new BigDecimal("2799.00"), "⌨️"),
        new Product(5, "Wireless Mouse", "Ergonomic wireless mouse for everyday use.", new BigDecimal("899.00"), "🖱️"),
        new Product(6, "USB-C Hub", "Multi-port hub for compatible laptops.", new BigDecimal("1299.00"), "🔌")
    );

    private final Map<Long, Order> orders = new LinkedHashMap<>();
    private final AtomicLong orderSequence = new AtomicLong(1000);

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

    @GetMapping("/products")
    public List<Product> getProducts() {
        return products;
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public Order placeOrder(@RequestBody OrderRequest request) {
        if (request.customerName() == null || request.customerName().isBlank()) {
            throw new IllegalArgumentException("Customer name is required.");
        }
        if (request.email() == null || !request.email().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        if (request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException("Your cart is empty.");
        }

        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (CartItem item : request.items()) {
            if (item.quantity() < 1 || item.quantity() > 99) {
                throw new IllegalArgumentException("Quantity must be between 1 and 99.");
            }
            Product product = products.stream()
                .filter(p -> p.id() == item.productId())
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + item.productId()));

            BigDecimal lineTotal = product.price().multiply(BigDecimal.valueOf(item.quantity()));
            total = total.add(lineTotal);
            orderItems.add(new OrderItem(product.id(), product.name(), item.quantity(), product.price(), lineTotal));
        }

        long id = orderSequence.incrementAndGet();
        Order order = new Order(id, request.customerName().trim(), request.email().trim(),
                                orderItems, total, "PLACED", Instant.now().toString());
        orders.put(id, order);
        return order;
    }

    @GetMapping("/orders/{id}")
    public Order getOrder(@PathVariable long id) {
        Order order = orders.get(id);
        if (order == null) {
            throw new OrderNotFoundException("Order " + id + " was not found.");
        }
        return order;
    }

    @ExceptionHandler({IllegalArgumentException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleBadRequest(IllegalArgumentException ex) {
        return Map.of("error", ex.getMessage());
    }

    @ExceptionHandler(OrderNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> handleNotFound(OrderNotFoundException ex) {
        return Map.of("error", ex.getMessage());
    }

    public record Product(int id, String name, String description, BigDecimal price, String emoji) {}
    public record CartItem(int productId, int quantity) {}
    public record OrderRequest(String customerName, String email, List<CartItem> items) {}
    public record OrderItem(int productId, String productName, int quantity,
                            BigDecimal unitPrice, BigDecimal lineTotal) {}
    public record Order(long orderId, String customerName, String email, List<OrderItem> items,
                        BigDecimal total, String status, String createdAt) {}

    static class OrderNotFoundException extends RuntimeException {
        OrderNotFoundException(String message) { super(message); }
    }
}
