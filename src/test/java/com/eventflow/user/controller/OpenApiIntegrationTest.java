package com.eventflow.user.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet
  .request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "API_DOCS_ENABLED=true")
@AutoConfigureMockMvc
class OpenApiIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

  @Test
  void shouldExposeOpenApiDocumentation()
    throws Exception {

    mockMvc.perform(get("/v3/api-docs"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.info.title")
        .value("EventFlow User Service API"))
      .andExpect(jsonPath(
        "$.paths['/api/auth/register'].post"
      ).exists())
      .andExpect(jsonPath(
        "$.paths['/api/auth/login'].post"
      ).exists())
      .andExpect(jsonPath(
        "$.paths['/api/users/me'].get"
      ).exists())
      .andExpect(jsonPath(
        "$.paths['/api/users/me'].patch"
      ).exists())
      .andExpect(jsonPath(
        "$.paths['/.well-known/jwks.json'].get"
      ).exists());
  }

  @Test
  void shouldDocumentBearerAuthentication()
    throws Exception {

    mockMvc.perform(get("/v3/api-docs"))
      .andExpect(status().isOk())
      .andExpect(jsonPath(
        "$.components.securitySchemes.bearerAuth.type"
      ).value("http"))
      .andExpect(jsonPath(
        "$.components.securitySchemes.bearerAuth.scheme"
      ).value("bearer"))
      .andExpect(jsonPath(
        "$.paths['/api/users/me'].get.security[0].bearerAuth"
      ).isArray())
      .andExpect(jsonPath(
        "$.paths['/api/users/me'].patch.security[0].bearerAuth"
      ).isArray())
      .andExpect(jsonPath(
        "$.paths['/api/auth/login'].post.security[0]"
      ).doesNotExist())
      .andExpect(jsonPath(
        "$.paths['/api/auth/register'].post.security[0]"
      ).doesNotExist());
  }
}