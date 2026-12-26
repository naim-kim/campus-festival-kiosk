package com.csee.hgu.menu;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Source check on /cook: customer values must not be written through innerHTML. */
class CookPageIntegrationTest extends ApiTestSupport {

    private static final Pattern INNER_HTML = Pattern.compile("innerHTML\\s*=\\s*(.*?);\\s*\\n", Pattern.DOTALL);

    @Test
    @DisplayName("No innerHTML on the staff page contains a customer value")
    void customerValuesAreNotWrittenAsHtml() throws Exception {
        String page = mvc.perform(get("/cook")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Matcher m = INNER_HTML.matcher(page);
        int found = 0;
        while (m.find()) {
            found++;
            assertThat(m.group(1)).doesNotContain("phoneNumber", "buildItemLines", "adeChoice", "toppings", ".name");
        }
        assertThat(found).isPositive();
    }
}
