
package com.fortest.myorders.order;

import com.fortest.myorders.order.client.CustomerClient;
import com.fortest.myorders.order.client.ProductClient;
import com.fortest.myorders.order.dto.CustomerDTO;
import com.fortest.myorders.order.dto.ProductDTO;

import feign.FeignException;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CustomerClient customerClient;
    private final ProductClient productClient;

    // Constructor injection
    public OrderService(
            OrderRepository orderRepository,
            CustomerClient customerClient,
            ProductClient productClient) {

        this.orderRepository = orderRepository;
        this.customerClient = customerClient;
        this.productClient = productClient;
    }

    // Verify customer
    private void validateCustomer(Integer customerId) {

        try {
            CustomerDTO customer =
                    customerClient.getCustomerById(customerId);

            if (customer == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer not found"
                );
            }

        } catch (FeignException e) {

            if (e.status() == 404) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer not found"
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Customer service unavailable",
                    e
            );
        }
    }

    // Verify products
    private void validateProducts(OrderRequest orderRequest) {

        orderRequest.getOrderItems().forEach(item -> {

            try {
                ProductDTO product =
                        productClient.getProductById(item.getProductId());

                if (product == null) {
                    throw new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Product not found"
                    );
                }

            } catch (FeignException e) {

                if (e.status() == 404) {
                    throw new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Product not found"
                    );
                }

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Product service unavailable",
                        e
                );
            }
        });
    }

    // Create order
    public Order createOrder(OrderRequest orderRequest) {

        validateCustomer(orderRequest.getCustomerId());
        validateProducts(orderRequest);

        List<OrderItem> orderItems =
                orderRequest.getOrderItems().stream()
                        .map(item -> OrderItem.builder()
                                .productId(item.getProductId())
                                .quantity(item.getQuantity())
                                .build())
                        .collect(Collectors.toList());

        Order order = Order.builder()
                .customerId(orderRequest.getCustomerId())
                .orderItems(orderItems)
                .build();

        orderItems.forEach(item -> item.setOrder(order));

        return orderRepository.save(order);
    }

    // Get all orders
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    // Get order by ID
    public Optional<Order> getOrderById(Integer id) {
        return orderRepository.findById(id);
    }

    // Update order: the old items are removed (orphanRemoval) and replaced
    @Transactional
    public Optional<Order> updateOrder(
            Integer id,
            OrderRequest orderRequest) {

        return orderRepository.findById(id).map(order -> {

            validateCustomer(orderRequest.getCustomerId());
            validateProducts(orderRequest);

            List<OrderItem> orderItems =
                    orderRequest.getOrderItems().stream()
                            .map(item -> OrderItem.builder()
                                    .order(order)
                                    .productId(item.getProductId())
                                    .quantity(item.getQuantity())
                                    .build())
                            .collect(Collectors.toList());

            order.getOrderItems().clear();
            order.getOrderItems().addAll(orderItems);
            order.setCustomerId(orderRequest.getCustomerId());

            return orderRepository.save(order);
        });
    }

    // Delete order
    public void deleteOrder(Integer id) {
        orderRepository.deleteById(id);
    }
}
