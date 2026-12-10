package com.industrialerp.masters;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;

/** Gives every MockMvc request a CSRF token, for tests that are about something else. */
@TestConfiguration
class CsrfByDefault {

    @Bean
    MockMvcBuilderCustomizer csrfToken() {
        return builder -> builder.defaultRequest(get("/").with(csrf()));
    }
}
