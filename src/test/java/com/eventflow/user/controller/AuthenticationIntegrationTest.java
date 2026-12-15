package com.eventflow.user.controller;

import com.eventflow.user.config.JwtConfig;
import com.eventflow.user.entity.User;
import com.eventflow.user.repository.UserRepository;
import com.eventflow.user.security.JwtService;
import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match
  .MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response
  .MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest
@AutoConfigureMockMvc
class AuthenticationIntegrationTest {

  private static final String PASSWORD =
    "MyExamplePassword123";
  @Autowired
  private MockMvc mockMvc;
  @Autowired
  private UserRepository userRepository;
  @Autowired
  private PasswordEncoder passwordEncoder;
  @Autowired
  private JwtService jwtService;
  @Autowired
  private JwtEncoder jwtEncoder;
  @Autowired
  private JwtDecoder jwtDecoder;
  @Value("${app.jwt.issuer}")
  private String issuer;
  @Value("${app.jwt.audience}")
  private String audience;
  private String testEmail;
  private User testUser;

  @BeforeEach
  void setUp() {

    testEmail = "auth-test-" + UUID.randomUUID()
      + "@example.com";

    testUser = userRepository.saveAndFlush(
      new User(
        testEmail,
        passwordEncoder.encode(PASSWORD),
        "Test",
        "User"
      )
    );
  }

  @AfterEach
  void cleanUp() {

    if (testEmail != null) {
      userRepository.findByEmail(testEmail)
        .ifPresent(userRepository::delete);
    }
  }

  private String loginJson(
    String email,
    String password) {

    return """
      {
          "email": "%s",
          "password": "%s"
      }
      """.formatted(email, password);
  }

  @Test
  void shouldLoginAndAccessOwnProfile() throws Exception {

    String response = mockMvc.perform(
        post("/api/auth/login")
          .contentType(MediaType.APPLICATION_JSON)
          .content(loginJson(testEmail, PASSWORD))
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.accessToken").isNotEmpty())
      .andExpect(jsonPath("$.tokenType").value("Bearer"))
      .andExpect(jsonPath("$.expiresIn").isNumber())
      .andReturn()
      .getResponse()
      .getContentAsString();

    String token = JsonPath.read(
      response,
      "$.accessToken"
    );

    Jwt jwt = jwtDecoder.decode(token);

    assertEquals(
      testUser.getId().toString(),
      jwt.getSubject()
    );

    assertEquals(
      jwt.getIssuedAt()
        .plusSeconds(jwtService.getExpirationSeconds()),
      jwt.getExpiresAt()
    );

    mockMvc.perform(
        get("/api/users/me")
          .header(
            HttpHeaders.AUTHORIZATION,
            "Bearer " + token
          )
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.id")
        .value(testUser.getId().toString()))
      .andExpect(jsonPath("$.email").value(testEmail))
      .andExpect(jsonPath("$.firstName").value("Test"))
      .andExpect(jsonPath("$.lastName").value("User"))
      .andExpect(jsonPath("$.password").doesNotExist())
      .andExpect(jsonPath("$.passwordHash").doesNotExist());
  }

  @Test
  void shouldLoginWithUppercaseEmail() throws Exception {

    mockMvc.perform(
        post("/api/auth/login")
          .contentType(MediaType.APPLICATION_JSON)
          .content(loginJson(
            testEmail.toUpperCase(Locale.ROOT),
            PASSWORD
          ))
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.accessToken").isNotEmpty());
  }

  @Test
  void shouldRejectIncorrectPassword() throws Exception {

    mockMvc.perform(
        post("/api/auth/login")
          .contentType(MediaType.APPLICATION_JSON)
          .content(loginJson(
            testEmail,
            "WrongPassword123"
          ))
      )
      .andExpect(status().isUnauthorized())
      .andExpect(jsonPath("$.detail")
        .value("Invalid email or password"))
      .andExpect(jsonPath("$.accessToken").doesNotExist());
  }

  @Test
  void shouldRejectNonexistentAccount() throws Exception {

    String unknownEmail =
      UUID.randomUUID() + "@example.com";

    mockMvc.perform(
        post("/api/auth/login")
          .contentType(MediaType.APPLICATION_JSON)
          .content(loginJson(
            unknownEmail,
            PASSWORD
          ))
      )
      .andExpect(status().isUnauthorized())
      .andExpect(jsonPath("$.detail")
        .value("Invalid email or password"))
      .andExpect(jsonPath("$.accessToken").doesNotExist());
  }

  @Test
  void shouldRejectInvalidLoginRequest() throws Exception {

    mockMvc.perform(
        post("/api/auth/login")
          .contentType(MediaType.APPLICATION_JSON)
          .content(loginJson("invalid-email", ""))
      )
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.errors.email").exists())
      .andExpect(jsonPath("$.errors.password").exists());
  }

  @Test
  void shouldRejectMissingToken() throws Exception {

    mockMvc.perform(get("/api/users/me"))
      .andExpect(status().isUnauthorized())
      .andExpect(header().exists(
        HttpHeaders.WWW_AUTHENTICATE
      ));
  }

  @Test
  void shouldRejectMalformedToken() throws Exception {

    mockMvc.perform(
        get("/api/users/me")
          .header(
            HttpHeaders.AUTHORIZATION,
            "Bearer invalid-token"
          )
      )
      .andExpect(status().isUnauthorized());
  }

  @Test
  void shouldRejectTamperedToken() throws Exception {

    String token = jwtService.generateToken(
      testUser.getId()
    );

    String[] parts = token.split("\\.");

    String replacement = parts[2].startsWith("A")
      ? "B"
      : "A";

    parts[2] = replacement + parts[2].substring(1);

    String tamperedToken = String.join(".", parts);

    mockMvc.perform(
        get("/api/users/me")
          .header(
            HttpHeaders.AUTHORIZATION,
            "Bearer " + tamperedToken
          )
      )
      .andExpect(status().isUnauthorized());
  }

  @Test
  void shouldRejectExpiredToken() throws Exception {

    Instant now = Instant.now();

    JwtClaimsSet claims = JwtClaimsSet.builder()
      .issuer(issuer)
      .subject(testUser.getId().toString())
      .audience(List.of(audience))
      .issuedAt(now.minusSeconds(1800))
      .expiresAt(now.minusSeconds(300))
      .id(UUID.randomUUID().toString())
      .build();

    String token = jwtEncoder.encode(
      JwtEncoderParameters.from(
        JwsHeader.with(SignatureAlgorithm.RS256)
          .build(),
        claims
      )
    ).getTokenValue();

    mockMvc.perform(
        get("/api/users/me")
          .header(
            HttpHeaders.AUTHORIZATION,
            "Bearer " + token
          )
      )
      .andExpect(status().isUnauthorized());
  }

  @Test
  void shouldRejectInvalidSubject() throws Exception {

    Instant now = Instant.now();

    JwtClaimsSet claims = JwtClaimsSet.builder()
      .issuer(issuer)
      .subject("not-a-valid-uuid")
      .audience(List.of(audience))
      .issuedAt(now)
      .expiresAt(now.plusSeconds(900))
      .id(UUID.randomUUID().toString())
      .build();

    String token = jwtEncoder.encode(
      JwtEncoderParameters.from(
        JwsHeader.with(SignatureAlgorithm.RS256)
          .build(),
        claims
      )
    ).getTokenValue();

    mockMvc.perform(
        get("/api/users/me")
          .header(
            HttpHeaders.AUTHORIZATION,
            "Bearer " + token
          )
      )
      .andExpect(status().isUnauthorized());
  }

  @Test
  void shouldRejectForbiddenEndpoint() throws Exception {

    String token = jwtService.generateToken(
      testUser.getId()
    );

    mockMvc.perform(
        get("/api/users")
          .header(
            HttpHeaders.AUTHORIZATION,
            "Bearer " + token
          )
      )
      .andExpect(status().isForbidden());
  }

  @Test
  void shouldPublishPublicJwks() throws Exception {

    String response = mockMvc.perform(
        get("/.well-known/jwks.json")
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.keys.length()").value(1))
      .andExpect(jsonPath("$.keys[0].kty").value("RSA"))
      .andExpect(jsonPath("$.keys[0].alg").value("RS256"))
      .andExpect(jsonPath("$.keys[0].use").value("sig"))
      .andExpect(jsonPath("$.keys[0].kid").isNotEmpty())
      .andExpect(jsonPath("$.keys[0].n").isNotEmpty())
      .andExpect(jsonPath("$.keys[0].e").isNotEmpty())
      .andReturn()
      .getResponse()
      .getContentAsString();

    Map<String, Object> fields =
      JsonPath.read(response, "$.keys[0]");

    assertEquals(
      Set.of("kty", "alg", "use", "kid", "n", "e"),
      fields.keySet()
    );

    JWKSet jwkSet = JWKSet.parse(response);

    RSAKey key = (RSAKey) jwkSet.getKeys().getFirst();

    assertFalse(key.isPrivate());

    assertEquals(
      key.computeThumbprint().toString(),
      key.getKeyID()
    );
  }

  @Test
  void shouldVerifyTokenUsingPublishedJwks()
    throws Exception {

    String jwksResponse = mockMvc.perform(
        get("/.well-known/jwks.json")
      )
      .andExpect(status().isOk())
      .andReturn()
      .getResponse()
      .getContentAsString();

    String jwksUri =
      "http://user-service/.well-known/jwks.json";

    RestTemplate restTemplate = new RestTemplate();

    MockRestServiceServer server =
      MockRestServiceServer
        .bindTo(restTemplate)
        .build();

    server.expect(requestTo(jwksUri))
      .andRespond(
        withSuccess(
          jwksResponse,
          MediaType.APPLICATION_JSON
        )
      );

    NimbusJwtDecoder independentDecoder =
      NimbusJwtDecoder
        .withJwkSetUri(jwksUri)
        .jwsAlgorithm(SignatureAlgorithm.RS256)
        .restOperations(restTemplate)
        .build();

    independentDecoder.setJwtValidator(
      JwtConfig.tokenValidator(issuer, audience)
    );

    String token = jwtService.generateToken(
      testUser.getId()
    );

    Jwt jwt = independentDecoder.decode(token);

    assertEquals(
      testUser.getId().toString(),
      jwt.getSubject()
    );

    JWKSet jwkSet = JWKSet.parse(jwksResponse);

    assertEquals(
      jwkSet.getKeys().getFirst().getKeyID(),
      jwt.getHeaders().get("kid")
    );

    assertNotNull(jwt.getClaimAsString("scope"));

    server.verify();
  }

  private String createTokenWithScope(String scope) {

    Instant now = Instant.now();

    JwtClaimsSet.Builder builder = JwtClaimsSet.builder()
      .issuer(issuer)
      .subject(testUser.getId().toString())
      .audience(List.of(audience))
      .issuedAt(now)
      .expiresAt(now.plusSeconds(900))
      .id(UUID.randomUUID().toString());

    if (scope != null) {
      builder.claim("scope", scope);
    }

    return jwtEncoder.encode(
      JwtEncoderParameters.from(
        JwsHeader.with(SignatureAlgorithm.RS256)
          .build(),
        builder.build()
      )
    ).getTokenValue();
  }

  @Test
  void shouldRejectTokenWithoutScope() throws Exception {

    String token = createTokenWithScope(null);

    mockMvc.perform(
        get("/api/users/me")
          .header(
            HttpHeaders.AUTHORIZATION,
            "Bearer " + token
          )
      )
      .andExpect(status().isForbidden());
  }

  @Test
  void shouldRejectTokenWithWrongScope() throws Exception {

    String token = createTokenWithScope("events:read");

    mockMvc.perform(
        get("/api/users/me")
          .header(
            HttpHeaders.AUTHORIZATION,
            "Bearer " + token
          )
      )
      .andExpect(status().isForbidden());
  }

  private ResultActions patchProfile(
    String token,
    String json
  ) throws Exception {

    return mockMvc.perform(
      patch("/api/users/me")
        .header(
          HttpHeaders.AUTHORIZATION,
          "Bearer " + token
        )
        .contentType(MediaType.APPLICATION_JSON)
        .content(json)
    );
  }

  @Test
  void shouldUpdateUserProfile() throws Exception {

    String token = jwtService.generateToken(
      testUser.getId()
    );

    patchProfile(token, """
      {
          "firstName": "Updated",
          "lastName": "Name"
      }
      """)
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.id")
        .value(testUser.getId().toString()))
      .andExpect(jsonPath("$.firstName")
        .value("Updated"))
      .andExpect(jsonPath("$.lastName")
        .value("Name"))
      .andExpect(jsonPath("$.email")
        .value(testEmail))
      .andExpect(jsonPath("$.passwordHash")
        .doesNotExist());

    User updatedUser = userRepository
      .findById(testUser.getId())
      .orElseThrow();

    assertEquals("Updated", updatedUser.getFirstName());
    assertEquals("Name", updatedUser.getLastName());
    assertEquals(testEmail, updatedUser.getEmail());

    assertEquals(
      testUser.getPasswordHash(),
      updatedUser.getPasswordHash()
    );
  }

  @Test
  void shouldPartiallyUpdateUserProfile() throws Exception {

    String token = jwtService.generateToken(
      testUser.getId()
    );

    patchProfile(token, """
      {
          "firstName": "  Updated  "
      }
      """)
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.firstName")
        .value("Updated"))
      .andExpect(jsonPath("$.lastName")
        .value(testUser.getLastName()));

    User updatedUser = userRepository
      .findById(testUser.getId())
      .orElseThrow();

    assertEquals("Updated", updatedUser.getFirstName());

    assertEquals(
      testUser.getLastName(),
      updatedUser.getLastName()
    );
  }

  @Test
  void shouldRejectBlankProfileName() throws Exception {

    String token = jwtService.generateToken(
      testUser.getId()
    );

    patchProfile(token, """
      {
          "firstName": "   "
      }
      """)
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.errors.firstName")
        .exists());

    User unchangedUser = userRepository
      .findById(testUser.getId())
      .orElseThrow();

    assertEquals(
      testUser.getFirstName(),
      unchangedUser.getFirstName()
    );
  }

  @Test
  void shouldRejectTooLongProfileName() throws Exception {

    String token = jwtService.generateToken(
      testUser.getId()
    );

    String json = """
      {
          "firstName": "%s"
      }
      """.formatted("A".repeat(101));

    patchProfile(token, json)
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.errors.firstName")
        .exists());
  }

  @Test
  void shouldRejectEmptyProfileUpdate() throws Exception {

    String token = jwtService.generateToken(
      testUser.getId()
    );

    patchProfile(token, "{}")
      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.title")
        .value("Invalid profile update"))
      .andExpect(jsonPath("$.detail")
        .value(
          "At least one profile field must be provided"
        ));
  }

  @Test
  void shouldRejectUnauthenticatedProfileUpdate()
    throws Exception {

    mockMvc.perform(
        patch("/api/users/me")
          .contentType(MediaType.APPLICATION_JSON)
          .content("""
            {
                "firstName": "Unauthorized"
            }
            """)
      )
      .andExpect(status().isUnauthorized());
  }

  @Test
  void shouldRejectProfileUpdateWithoutWriteScope()
    throws Exception {

    String token = createTokenWithScope("profile:read");

    patchProfile(token, """
      {
          "firstName": "Unauthorized"
      }
      """)
      .andExpect(status().isForbidden());

    User unchangedUser = userRepository
      .findById(testUser.getId())
      .orElseThrow();

    assertEquals(
      testUser.getFirstName(),
      unchangedUser.getFirstName()
    );
  }
}