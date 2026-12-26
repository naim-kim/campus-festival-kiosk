package com.csee.hgu.menu;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Shared request helpers; each test starts with a fresh in-memory database. */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
abstract class ApiTestSupport {

    protected static final String ADE = "{\"menuCode\":\"ade_green\",\"menuName\":\"청포도 에이드\",\"unitPrice\":1800,\"quantity\":1}";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    protected long createOrder(String item) throws Exception {
        return createOrderBody(item).get("orderId").asLong();
    }

    protected JsonNode createOrderBody(String item) throws Exception {
        String res = mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content("{\"items\":[" + item + "]}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(res);
    }

    protected long newTicket() throws Exception {
        String res = mvc.perform(post("/api/orders/{id}/paid", createOrder(ADE))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("waitingTicketId").asLong();
    }

    protected void expectOk(String url) throws Exception {
        mvc.perform(post(url)).andExpect(status().isOk());
    }

    protected void expectConflict(String url) throws Exception {
        mvc.perform(post(url)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.exception").isNotEmpty());
    }
}
