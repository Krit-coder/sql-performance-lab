package com.krit.nplusone;

import com.krit.nplusone.view.OrderView;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.function.Supplier;

/** Resets Hibernate's counters before each test and reports queries + time for a call. */
abstract class QueryCountingTest {

    static final long CUSTOMER_ID = 12345L;   // 27 orders, same customer as Q1

    @Autowired EntityManagerFactory emf;
    Statistics stats;

    @BeforeEach
    void resetCounters() {
        stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();
    }

    List<OrderView> measure(String label, Supplier<List<OrderView>> call) {
        long start = System.nanoTime();
        List<OrderView> page = call.get();
        long ms = (System.nanoTime() - start) / 1_000_000;
        int items = page.stream().mapToInt(o -> o.items().size()).sum();
        System.out.printf("%n>>> %-14s %2d orders, %2d items, %3d SQL queries, %4d ms%n%n",
                label + ":", page.size(), items, queries(), ms);
        return page;
    }

    long queries() {
        return stats.getPrepareStatementCount();
    }
}