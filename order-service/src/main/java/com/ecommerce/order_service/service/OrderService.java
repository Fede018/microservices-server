package com.ecommerce.order_service.service;

import com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.dto.OrderResponse;

import java.util.List;

public interface OrderService {

    OrderResponse placeOrder(OrderRequest orderRequest);        // create
    List<OrderResponse> getAllOrders();                         // Read All
    OrderResponse getOrderById(Long id);                        // Read one
    void deleteOrder(Long id);                                  // delete

}
