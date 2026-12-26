package com.csee.hgu.menu;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Prices and options come from the server's menu, not from the client. */
class MenuOrderIntegrationTest extends ApiTestSupport {

    @Test
    @DisplayName("The client's price and name are ignored; the menu's are used")
    void clientPriceIsIgnored() throws Exception {
        long orderId = createOrder("{\"menuCode\":\"set_big\",\"menuName\":\"공짜\",\"unitPrice\":1,\"quantity\":2}");
        mvc.perform(get("/api/orders/{id}", orderId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPrice").value(13000))
                .andExpect(jsonPath("$.items[0].unitPrice").value(6500))
                .andExpect(jsonPath("$.items[0].menuName").value("빅 세트"));
    }

    @Test
    @DisplayName("Flavours cost more on big items; toppings cost the same on both")
    void optionsArePricedByTheServer() throws Exception {
        assertThat(totalOf("jeon_basic", "치즈맛", "연유")).isEqualTo(3500 + 500 + 500);
        assertThat(totalOf("jeon_big", "치즈맛", "연유")).isEqualTo(5000 + 1000 + 500);
        assertThat(totalOf("set_basic", "허니버터맛", "까르보불닭")).isEqualTo(5000 + 500 + 500);
    }

    @Test
    @DisplayName("Unknown menu codes and options, and totals that overflow, are rejected with 400")
    void unknownMenuDataIsRejected() throws Exception {
        expectBadOrder("{\"menuCode\":\"nope\",\"menuName\":\"X\",\"unitPrice\":1000,\"quantity\":1}");
        expectBadOrder("{\"menuCode\":\"set_basic\",\"menuName\":\"X\",\"unitPrice\":1000,\"quantity\":1,\"toppings\":[\"금가루\"]}");
        expectBadOrder("{\"menuCode\":\"ade_green\",\"menuName\":\"X\",\"unitPrice\":1000,\"quantity\":1,\"toppings\":[\"연유\"]}");
        expectBadOrder("{\"menuCode\":\"set_basic\",\"menuName\":\"X\",\"unitPrice\":1000,\"quantity\":2000000000}");
    }

    @Test
    @DisplayName("Only an ade on the menu is accepted, and only with a set")
    void unknownAdeChoiceIsRejected() throws Exception {
        expectBadOrder("{\"menuCode\":\"set_basic\",\"menuName\":\"X\",\"unitPrice\":5000,\"quantity\":1,\"adeChoice\":\"<img src=x onerror=alert(1)>\"}");
        expectBadOrder("{\"menuCode\":\"jeon_basic\",\"menuName\":\"X\",\"unitPrice\":3500,\"quantity\":1,\"adeChoice\":\"청포도 에이드\"}");

        long orderId = createOrder("{\"menuCode\":\"set_basic\",\"menuName\":\"X\",\"unitPrice\":5000,\"quantity\":1,\"adeChoice\":\"자몽 에이드\"}");
        mvc.perform(get("/api/orders/{id}", orderId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].adeChoice").value("자몽 에이드"));
    }

    private int totalOf(String menuCode, String flavor, String topping) throws Exception {
        return createOrderBody("{\"menuCode\":\"" + menuCode + "\",\"menuName\":\"X\",\"unitPrice\":1,\"quantity\":1,"
                + "\"toppings\":[\"" + flavor + "\",\"" + topping + "\"]}").get("totalPrice").asInt();
    }

    private void expectBadOrder(String item) throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content("{\"items\":[" + item + "]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.exception").isNotEmpty());
    }
}
