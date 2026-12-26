package com.ecommerce.order_service.service.impl;

import  com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.dto.OrderResponse;
import com.ecommerce.order_service.exception.ResourceNotFoundException;
import com.ecommerce.order_service.mapper.OrderMapper;
import com.ecommerce.order_service.model.Order;
import com.ecommerce.order_service.repository.OrderRepository;
import com.ecommerce.order_service.service.OrderService;
import com.ecommerce.order_service.service.client.InventoryClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
@RefreshScope
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
//    private final WebClient.Builder webClientBuilder;
    private final InventoryClient inventoryClient;

    @Value("${order.enabled:true}")
    private boolean ordersEnabled;


    @Override
    @Transactional
    public OrderResponse placeOrder(OrderRequest orderRequest) {

        if (!ordersEnabled) {
            log.warn("Pedido rechazado: Servicio desahibilitado por configuracion");
            throw new RuntimeException("El servicio de pedidos està actualmente en mantenimiento. Intente mas tarde");
        }


        log.info("Colocando nuevo pedido");

        Order order = orderMapper.toOrder(orderRequest);

        for (var item : order.getOrderLineItemsList()){
            String sku = item.getSku();
            Integer quantity = item.getQuantity();

            try{
//                webClientBuilder.build().put()
//                        .uri("http://localhost:8082/api/v1/inventory/reduce/" + sku,
//                                uriBuilder -> uriBuilder.queryParam("quantity", quantity).build())
//                        .retrieve()
//                        .bodyToMono(String.class)
//                        .block();

                inventoryClient.reduceStock(sku, quantity);

            }catch (Exception e){
                log.error("Error al reducir stock para el producto {}: {}", sku, e.getMessage());
                throw new IllegalArgumentException("No se pudo procesar la orden: Stock Insuficiente o " +
                        "error de inventario");
            }

        }

        order.setOrderNumber(UUID.randomUUID().toString());

        Order saveOrder = orderRepository.save(order);

        log.info("Order guardada con exito. ID: {}", saveOrder.getId());

        return orderMapper.toOrderResponse(saveOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAll()
                .stream().map(orderMapper::toOrderResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long id) {

        Order oder = orderRepository.findById(id)
                .orElseThrow(
                        () -> new ResourceNotFoundException("Order", "id", id)
                );
        return orderMapper.toOrderResponse(oder);
    }

    @Override
    @Transactional(readOnly = true)
    public void deleteOrder(Long id) {

        if (!orderRepository.existsById(id)) {
            throw new ResourceNotFoundException("Order", "id", id);
        }

        orderRepository.deleteById(id);
        log.info("Order eliminada con exito. ID: {}", id);
    }
}
