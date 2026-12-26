package com.csee.hgu.menu;

import com.csee.hgu.menu.waiting.domain.WaitingStatus;
import com.csee.hgu.menu.waiting.repo.WaitingTicketRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Only the listed ticket status changes are accepted; the rest return 409. */
class StatusTransitionIntegrationTest extends ApiTestSupport {

    @Autowired
    WaitingTicketRepository tickets;

    @Test
    @DisplayName("A confirmed ticket cannot be picked up or reopened before it is cooked")
    void confirmedTicketCannotSkipCooking() throws Exception {
        long id = newTicket();
        expectConflict("/api/cook/tickets/" + id + "/picked-up");
        expectConflict("/api/cook/tickets/" + id + "/reopen");
        assertThat(statusOf(id)).isEqualTo(WaitingStatus.CONFIRMED);
    }

    @Test
    @DisplayName("A cooked ticket cannot be cooked again, and saving the phone number does not undo cooking")
    void cookedTicketOnlyMovesToPickedUpOrReopen() throws Exception {
        long id = newTicket();
        expectOk("/api/cook/tickets/" + id + "/cooked");
        expectConflict("/api/cook/tickets/" + id + "/cooked");
        expectConflict("/api/waiting/" + id + "/confirm");
        assertThat(statusOf(id)).isEqualTo(WaitingStatus.COOKED);
    }

    @Test
    @DisplayName("A picked-up ticket only accepts reopen")
    void pickedUpTicketOnlyReopens() throws Exception {
        long id = newTicket();
        expectOk("/api/cook/tickets/" + id + "/cooked");
        expectOk("/api/cook/tickets/" + id + "/picked-up");
        expectConflict("/api/cook/tickets/" + id + "/picked-up");
        expectConflict("/api/cook/tickets/" + id + "/cooked");
        expectConflict("/api/waiting/" + id + "/confirm");
        expectOk("/api/cook/tickets/" + id + "/reopen");
        assertThat(statusOf(id)).isEqualTo(WaitingStatus.CONFIRMED);
    }

    @Test
    @DisplayName("A cooked ticket can be reopened and cooked again")
    void cookedTicketCanBeReopened() throws Exception {
        long id = newTicket();
        expectOk("/api/cook/tickets/" + id + "/cooked");
        expectOk("/api/cook/tickets/" + id + "/reopen");
        expectOk("/api/cook/tickets/" + id + "/cooked");
    }

    @Test
    @DisplayName("Saving the phone number keeps a confirmed ticket confirmed")
    void phoneNumberCanBeSavedOnConfirmedTicket() throws Exception {
        long id = newTicket();
        mvc.perform(post("/api/waiting/{id}/confirm", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phoneNumber\":\"010-0000-0000\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.phoneNumber").value("010-0000-0000"));
    }

    private WaitingStatus statusOf(long ticketId) {
        return tickets.findById(ticketId).get().status;
    }
}
