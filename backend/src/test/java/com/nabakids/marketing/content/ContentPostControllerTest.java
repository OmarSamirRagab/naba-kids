package com.nabakids.marketing.content;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ContentPostController.class)
class ContentPostControllerTest {

    private static final String BASE = "/api/v1/content/posts";

    @Autowired MockMvc mvc;
    @MockitoBean ContentPostService service;

    @Test
    void createRejectsBlankTitleAndBody() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{\"title\":\" \",\"body\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.body").exists());
        verifyNoInteractions(service);
    }

    @Test
    void createRejectsTooLongTitle() throws Exception {
        String title = "ا".repeat(181);
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + title + "\",\"body\":\"نص\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content("{not-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Malformed or missing request body"));
    }

    @Test
    void approveRequiresActor() throws Exception {
        mvc.perform(post(BASE + "/" + UUID.randomUUID() + "/approve")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"ok\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.actor").exists());
        verifyNoInteractions(service);
    }

    @Test
    void approveWithoutBodyReturns400() throws Exception {
        mvc.perform(post(BASE + "/" + UUID.randomUUID() + "/approve"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void invalidUuidReturns400() throws Exception {
        mvc.perform(post(BASE + "/not-a-uuid/submit"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid value for parameter 'id'"));
    }

    @Test
    void invalidStatusFilterReturns400() throws Exception {
        mvc.perform(get(BASE).param("status", "NOT_A_STATUS"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void illegalTransitionReturns409() throws Exception {
        when(service.submit(any())).thenThrow(new IllegalStateException("Only draft or rejected posts can be submitted for approval"));
        mvc.perform(post(BASE + "/" + UUID.randomUUID() + "/submit"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }
}
