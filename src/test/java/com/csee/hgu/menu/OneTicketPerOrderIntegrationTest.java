package com.csee.hgu.menu;

import com.csee.hgu.menu.waiting.domain.WaitingTicketEntity;
import com.csee.hgu.menu.waiting.repo.WaitingTicketRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** An order gets exactly one waiting ticket. */
class OneTicketPerOrderIntegrationTest extends ApiTestSupport {

    @Autowired
    WaitingTicketRepository tickets;

    @Test
    @DisplayName("Marking an order paid twice returns 409 and keeps one ticket")
    void payingTwiceKeepsOneTicket() throws Exception {
        long orderId = createOrder(ADE);
        expectOk("/api/orders/" + orderId + "/paid");
        expectConflict("/api/orders/" + orderId + "/paid");
        assertThat(tickets.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("Simultaneous paid requests for one order: one 200, the rest 409, one ticket")
    void payingAtTheSameTimeKeepsOneTicket() throws Exception {
        long orderId = createOrder(ADE);
        int requests = 8;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(requests);
        List<Integer> statuses = new ArrayList<>();
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < requests; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    return mvc.perform(post("/api/orders/{id}/paid", orderId)).andReturn().getResponse().getStatus();
                }));
            }
            start.countDown();
            for (Future<Integer> r : results) statuses.add(r.get());
        } finally {
            pool.shutdownNow();
        }

        assertThat(tickets.count()).isEqualTo(1);
        assertThat(Collections.frequency(statuses, 200)).isEqualTo(1);
        assertThat(Collections.frequency(statuses, 409)).isEqualTo(requests - 1);
    }

    @Test
    @DisplayName("The database itself refuses a second ticket for the same order")
    void databaseRefusesSecondTicketForOrder() {
        tickets.saveAndFlush(ticket(1L, 1));
        assertThatThrownBy(() -> tickets.saveAndFlush(ticket(1L, 2)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private static WaitingTicketEntity ticket(long orderId, int number) {
        WaitingTicketEntity t = new WaitingTicketEntity();
        t.orderId = orderId;
        t.businessDate = LocalDate.now(ZoneId.of("Asia/Seoul"));
        t.waitingNumber = number;
        return t;
    }
}
