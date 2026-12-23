package com.krit.nplusone.repository;

import com.krit.nplusone.domain.SalesOrder;
import com.krit.nplusone.view.OrderItemRow;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {

    // Naive: orders only; items and products load lazily later
    List<SalesOrder> findTop20ByCustomerIdOrderByOrderDateDesc(Long customerId);

    // Fix 1: JOIN FETCH - one query, but see the pagination trap
    @Query("""
           select o from SalesOrder o
           join fetch o.items i
           join fetch i.product
           where o.customer.id = :customerId
           order by o.orderDate desc
           """)
    List<SalesOrder> findWithItemsJoinFetch(@Param("customerId") Long customerId, Pageable pageable);

    // Fix 2: @EntityGraph - same result, declared instead of written in JPQL
    @EntityGraph(attributePaths = {"items", "items.product"})
    List<SalesOrder> findTop20WithGraphByCustomerIdOrderByOrderDateDesc(Long customerId);

    // Fix 3: two-step - (a) page of IDs with a real LIMIT, (b) fetch join only those IDs
    @Query("""
           select o.id from SalesOrder o
           where o.customer.id = :customerId
           order by o.orderDate desc
           """)
    List<Long> findPageOfIds(@Param("customerId") Long customerId, Pageable pageable);

    @Query("""
           select o from SalesOrder o
           join fetch o.items i
           join fetch i.product
           where o.id in :ids
           order by o.orderDate desc
           """)
    List<SalesOrder> findWithItemsByIds(@Param("ids") List<Long> ids);

    // Fix 5: DTO projection - one native query, no entities at all
    @Query(value = """
           SELECT o.id           AS orderId,
                  o.order_date   AS orderDate,
                  o.status       AS status,
                  o.total_amount AS totalAmount,
                  p.name         AS productName,
                  oi.quantity    AS quantity,
                  oi.unit_price  AS unitPrice
           FROM (SELECT id, order_date, status, total_amount
                 FROM orders
                 WHERE customer_id = :customerId
                 ORDER BY order_date DESC
                 LIMIT 20) o
           JOIN order_items oi ON oi.order_id = o.id
           JOIN products p     ON p.id = oi.product_id
           ORDER BY o.order_date DESC, o.id
           """, nativeQuery = true)
    List<OrderItemRow> findOrderPageRows(@Param("customerId") Long customerId);
}