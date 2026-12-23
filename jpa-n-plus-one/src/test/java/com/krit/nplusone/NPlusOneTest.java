package com.krit.nplusone;

import com.krit.nplusone.service.OrderHistoryService;
import com.krit.nplusone.view.OrderView;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class NPlusOneTest extends QueryCountingTest {

    @Autowired OrderHistoryService service;

    @Test
    void naiveLazyLoading_causesNPlusOne() {
        List<OrderView> page = measure("naive", () -> service.naive(CUSTOMER_ID));
        assertThat(page).hasSize(20);
        assertThat(queries()).isGreaterThan(21);          // 1 + 20 orders + products
    }

    @Test
    void joinFetch_oneQuery_butPaginatesInMemory() {
        List<OrderView> page = measure("join fetch", () -> service.joinFetch(CUSTOMER_ID));
        assertThat(page).hasSize(20);
        assertThat(queries()).isEqualTo(1);
    }

    @Test
    void entityGraph_oneQuery_butPaginatesInMemory() {
        List<OrderView> page = measure("entity graph", () -> service.entityGraph(CUSTOMER_ID));
        assertThat(page).hasSize(20);
        assertThat(queries()).isEqualTo(1);
    }

    @Test
    void twoStep_idsThenFetchJoin_twoQueries() {
        List<OrderView> page = measure("two-step", () -> service.twoStep(CUSTOMER_ID));
        assertThat(page).hasSize(20);
        assertThat(queries()).isEqualTo(2);
    }

    @Test
    void dtoProjection_oneQuery_noEntities() {
        List<OrderView> page = measure("dto", () -> service.dtoProjection(CUSTOMER_ID));
        assertThat(page).hasSize(20);
        assertThat(queries()).isEqualTo(1);
    }
}