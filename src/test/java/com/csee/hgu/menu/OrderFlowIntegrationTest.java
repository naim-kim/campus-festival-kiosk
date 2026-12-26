package com.csee.hgu.menu;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end tests for the booth flow:
 * order -> paid (waiting number) -> cooked -> picked up, plus reopen and revenue.
 * Runs against an in-memory H2 database (see src/test/resources/application.properties).
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class OrderFlowIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private static final String TWO_ITEM_ORDER = "{\"items\":["
            + "{\"menuCode\":\"set_basic\",\"quantity\":2,\"adeChoice\":\"청포도 에이드\",\"toppings\":[\"연유\",\" \"]},"
            + "{\"menuCode\":\"ade_green\",\"quantity\":1}"
            + "]}";

    private long createOrder(String body) throws Exception {
        String res = mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("orderId").asLong();
    }

    private JsonNode markPaid(long orderId) throws Exception {
        String res = mvc.perform(post("/api/orders/{id}/paid", orderId))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(res);
    }

    @Test
    @DisplayName("Order total is the sum of unit price x quantity, and blank toppings are dropped")
    void createOrderCalculatesTotal() throws Exception {
        String res = mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(TWO_ITEM_ORDER))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode body = json.readTree(res);
        assertThat(body.get("totalPrice").asInt()).isEqualTo((5000 + 500) * 2 + 1800);

        mvc.perform(get("/api/orders/{id}", body.get("orderId").asLong()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.items[0].toppings.length()").value(1));
    }

    @Test
    @DisplayName("Invalid orders are rejected with 400")
    void invalidOrdersAreRejected() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content("{\"items\":[]}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"menuCode\":\"ade_green\",\"quantity\":0}]}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"quantity\":1}]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Paying issues waiting numbers in order, starting at 1")
    void paidOrdersGetSequentialWaitingNumbers() throws Exception {
        JsonNode first = markPaid(createOrder(TWO_ITEM_ORDER));
        JsonNode second = markPaid(createOrder(TWO_ITEM_ORDER));

        assertThat(first.get("waitingNumber").asInt()).isEqualTo(1);
        assertThat(second.get("waitingNumber").asInt()).isEqualTo(2);
        mvc.perform(get("/api/waiting/current")).andExpect(status().isOk())
                .andExpect(jsonPath("$").value(2));
    }

    @Test
    @DisplayName("Ticket moves CONFIRMED -> COOKED -> PICKED_UP, and reopen sends it back")
    void ticketLifecycle() throws Exception {
        long ticketId = markPaid(createOrder(TWO_ITEM_ORDER)).get("waitingTicketId").asLong();

        mvc.perform(post("/api/cook/tickets/{id}/cooked", ticketId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COOKED"))
                .andExpect(jsonPath("$.completedAt").isNotEmpty());

        mvc.perform(post("/api/cook/tickets/{id}/picked-up", ticketId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PICKED_UP"));

        mvc.perform(post("/api/cook/tickets/{id}/reopen", ticketId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.completedAt").isEmpty());
    }

    @Test
    @DisplayName("Revenue counts only picked-up orders")
    void revenueCountsOnlyPickedUpOrders() throws Exception {
        long pickedUp = markPaid(createOrder(TWO_ITEM_ORDER)).get("waitingTicketId").asLong();
        markPaid(createOrder(TWO_ITEM_ORDER)); // paid but still waiting

        mvc.perform(post("/api/cook/tickets/{id}/cooked", pickedUp)).andExpect(status().isOk());
        mvc.perform(post("/api/cook/tickets/{id}/picked-up", pickedUp)).andExpect(status().isOk());

        mvc.perform(get("/api/cook/revenue")).andExpect(status().isOk())
                .andExpect(jsonPath("$.todayRevenue").value(12800))
                .andExpect(jsonPath("$.totalRevenue").value(12800));
    }

    @Test
    @DisplayName("Staff see the unpaid order; the customer gets a ticket only after staff confirm payment")
    void staffConfirmPayment() throws Exception {
        long orderId = createOrder(TWO_ITEM_ORDER);

        mvc.perform(get("/api/orders/{id}/ticket", orderId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/cook/orders/pending")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].orderId").value(orderId))
                .andExpect(jsonPath("$[0].totalPrice").value(12800))
                .andExpect(jsonPath("$[0].items.length()").value(2));

        long ticketId = markPaid(orderId).get("waitingTicketId").asLong();

        mvc.perform(get("/api/orders/{id}/ticket", orderId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.waitingTicketId").value(ticketId))
                .andExpect(jsonPath("$.waitingNumber").value(1));
        mvc.perform(get("/api/cook/orders/pending")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("Unknown orders and tickets return 404")
    void unknownIdsReturn404() throws Exception {
        mvc.perform(post("/api/orders/{id}/paid", 9999)).andExpect(status().isNotFound());
        mvc.perform(post("/api/cook/tickets/{id}/cooked", 9999)).andExpect(status().isNotFound());
    }
}
