package com.stockflow;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AssistantSecurityTest {

    private static final String ADMIN_EMAIL = "admin@stockflow.test";
    private static final String ADMIN_PASSWORD = "SenhaDeTeste@123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void deveExigirAutenticacaoNoAssistente() throws Exception {
        mockMvc.perform(post("/api/v1/assistant/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("question", "Quais produtos existem?"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void devePermitirConsultaParaAdminEViewer() throws Exception {
        String adminToken = login(ADMIN_EMAIL, ADMIN_PASSWORD);

        Map<String, Object> user = new LinkedHashMap<>();
        user.put("name", "Leitor");
        user.put("email", "viewer@stockflow.test");
        user.put("password", "SenhaViewer@123");
        user.put("role", "VIEWER");

        postJson("/api/v1/users", adminToken, user).andExpect(status().isCreated());
        String viewerToken = login("viewer@stockflow.test", "SenhaViewer@123");

        Map<String, Object> question = Map.of("question", "Quais produtos estão abaixo do estoque mínimo?");

        postJson("/api/v1/assistant/chat", adminToken, question)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").isString())
                .andExpect(jsonPath("$.tool").value("produtos_abaixo_minimo"))
                .andExpect(jsonPath("$.aiUsed").value(false));

        postJson("/api/v1/assistant/chat", viewerToken, question)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").isString());
    }

    @Test
    void deveRejeitarPerguntaVazia() throws Exception {
        String token = login(ADMIN_EMAIL, ADMIN_PASSWORD);

        postJson("/api/v1/assistant/chat", token, Map.of("question", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.question", containsString("Digite uma pergunta")));
    }

    private org.springframework.test.web.servlet.ResultActions postJson(String path, String token,
            Map<String, Object> body) throws Exception {
        return mockMvc.perform(post(path)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString()).path("accessToken").asText();
    }
}
