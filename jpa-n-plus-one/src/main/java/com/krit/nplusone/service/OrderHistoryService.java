package com.krit.nplusone.service;

import com.krit.nplusone.domain.SalesOrder;
import com.krit.nplusone.repository.SalesOrderRepository;
import com.krit.nplusone.view.ItemView;
import com.krit.nplusone.view.OrderView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krit.nplusone.view.OrderItemRow;
import org.springframework.data.domain.PageRequest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import java.util.List;

@Service
public class OrderHistoryService {

    private final SalesOrderRepository orderRepository;

    public OrderHistoryService(SalesOrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    /** Looks harmless. Each getItems() and getProduct() fires its own query. */
    @Transactional(readOnly = true)
    public List<OrderView> naive(Long customerId) {
        return orderRepository.findTop20ByCustomerIdOrderByOrderDateDesc(customerId)
                .stream()
                .map(OrderHistoryService::toView)
                .toList();
    }

    private static final PageRequest FIRST_20 = PageRequest.of(0, 20);

    @Transactional(readOnly = true)
    public List<OrderView> joinFetch(Long customerId) {
        return orderRepository.findWithItemsJoinFetch(customerId, FIRST_20)
                .stream().map(OrderHistoryService::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderView> entityGraph(Long customerId) {
        return orderRepository.findTop20WithGraphByCustomerIdOrderByOrderDateDesc(customerId)
                .stream().map(OrderHistoryService::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderView> twoStep(Long customerId) {
        List<Long> ids = orderRepository.findPageOfIds(customerId, FIRST_20);
        return orderRepository.findWithItemsByIds(ids)
                .stream().map(OrderHistoryService::toView).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderView> dtoProjection(Long customerId) {
        // Rows arrive sorted by order; group consecutive rows into one OrderView each
        Map<Long, List<ItemView>> itemsByOrder = new LinkedHashMap<>();
        Map<Long, OrderItemRow> headerByOrder = new LinkedHashMap<>();
        for (OrderItemRow row : orderRepository.findOrderPageRows(customerId)) {
            headerByOrder.putIfAbsent(row.getOrderId(), row);
            itemsByOrder.computeIfAbsent(row.getOrderId(), id -> new ArrayList<>())
                    .add(new ItemView(row.getProductName(), row.getQuantity(), row.getUnitPrice()));
        }
        return headerByOrder.values().stream()
                .map(h -> new OrderView(h.getOrderId(), h.getOrderDate(), h.getStatus(),
                        h.getTotalAmount(), itemsByOrder.get(h.getOrderId())))
                .toList();
    }

    static OrderView toView(SalesOrder order) {
        List<ItemView> items = order.getItems().stream()          // lazy: 1 query per order
                .map(item -> new ItemView(
                        item.getProduct().getName(),               // lazy: 1 query per new product
                        item.getQuantity(),
                        item.getUnitPrice()))
                .toList();
        return new OrderView(order.getId(), order.getOrderDate(), order.getStatus(),
                order.getTotalAmount(), items);
    }
}