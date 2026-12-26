package com.csee.hgu.menu;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** What the kitchen board API returns. */
class KitchenBoardIntegrationTest extends ApiTestSupport {

    @Test
    @DisplayName("An item with two options appears once on the kitchen board")
    void itemWithTwoOptionsIsListedOnce() throws Exception {
        long orderId = createOrder("{\"menuCode\":\"set_basic\",\"menuName\":\"기본 세트\",\"unitPrice\":6000,\"quantity\":1,"
                + "\"toppings\":[\"연유\",\"까르보불닭\"]}");
        expectOk("/api/orders/" + orderId + "/paid");
        mvc.perform(get("/api/cook/tickets").param("status", "CONFIRMED")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].items.length()").value(1))
                .andExpect(jsonPath("$[0].items[0].toppings.length()").value(2));
    }
}
