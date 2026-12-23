package com.krit.nplusone;

import com.krit.nplusone.service.OrderHistoryService;
import com.krit.nplusone.view.OrderView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fix 4: the SAME naive code, but Hibernate loads lazy associations in batches:
 * WHERE order_id IN (?, ?, ... up to 100) instead of one query per order.
 */
@SpringBootTest(properties = "spring.jpa.properties.hibernate.default_batch_fetch_size=100")
class BatchFetchTest extends QueryCountingTest {

    @Autowired OrderHistoryService service;

    @Test
    void batchFetching_sameCode_threeQueries() {
        List<OrderView> page = measure("batch fetch", () -> service.naive(CUSTOMER_ID));
        assertThat(page).hasSize(20);
        assertThat(queries()).isEqualTo(3);    // orders + items IN (...) + products IN (...)
    }
}