package com.finsentinel;

import com.finsentinel.ml.dto.MLExplanationResponse;
import com.finsentinel.ml.dto.MLPredictionRequest;
import com.finsentinel.ml.dto.MLPredictionResponse;
import com.finsentinel.ml.service.MLPredictionService;
import com.finsentinel.role.repository.RoleRepository;
import com.finsentinel.role.repository.UserRoleRepository;
import com.finsentinel.role.entity.UserRole;
import com.finsentinel.user.entity.AppUser;
import com.finsentinel.user.entity.UserStatus;
import com.finsentinel.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import com.finsentinel.user.service.VerificationEmailSender;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.transaction.annotation.Propagation;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import com.finsentinel.security.JwtService;

import org.springframework.beans.factory.annotation.Value;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
private UserRepository userRepository;

@Autowired
private RoleRepository roleRepository;

@Autowired
private UserRoleRepository userRoleRepository;

    @Value("${app.security.jwt.secret}")
private String jwtSecret;

    @MockitoBean
    private VerificationEmailSender verificationEmailSender;

    @MockitoBean
private MLPredictionService mlPredictionService;

    @Test
    void shouldRegisterCustomerSuccessfully() throws Exception {

        String email = "customer-" + UUID.randomUUID() + "@example.com";

        String request = """
                {
                    "firstName": "Anurag",
                    "lastName": "Test",
                    "email": "%s",
                    "phoneNumber": null,
                    "password": "StrongPassword123!"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.status").value("PENDING_VERIFICATION"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void shouldRejectInvalidEmail() throws Exception {

        String request = """
                {
                    "firstName": "Anurag",
                    "lastName": "Test",
                    "email": "invalid-email",
                    "phoneNumber": null,
                    "password": "StrongPassword123!"
                }
                """;

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void shouldRejectShortPassword() throws Exception {

        String email = "short-" + UUID.randomUUID() + "@example.com";

        String request = """
                {
                    "firstName": "Anurag",
                    "lastName": "Test",
                    "email": "%s",
                    "phoneNumber": null,
                    "password": "123"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void shouldRotateRefreshTokenSuccessfully() throws Exception {

        String email = "refresh-" + UUID.randomUUID() + "@example.com";
        String password = "StrongPassword123!";

        // 1. Register customer
        String registerRequest = """
                {
                    "firstName": "Refresh",
                    "lastName": "Test",
                    "email": "%s",
                    "phoneNumber": null,
                    "password": "%s"
                }
                """.formatted(email, password);

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerRequest))
                .andExpect(status().isCreated());

        // 2. Capture verification token
        ArgumentCaptor<String> tokenCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(verificationEmailSender)
                .sendVerificationEmail(eq(email), tokenCaptor.capture());

        String verificationToken = tokenCaptor.getValue();

        // 3. Verify email
        String verifyRequest = """
                {
                    "token": "%s"
                }
                """.formatted(verificationToken);

        mockMvc.perform(post("/api/v1/auth/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content(verifyRequest))
                .andExpect(status().isOk());

        // 4. Login
        String loginRequest = """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(email, password);

        MvcResult loginResult = mockMvc.perform(
                post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.refreshToken").exists())
                .andReturn();

        String oldRefreshToken = JsonPath.read(
                loginResult.getResponse().getContentAsString(),
                "$.refreshToken"
        );

        // 5. Rotate refresh token
        String refreshRequest = """
                {
                    "refreshToken": "%s"
                }
                """.formatted(oldRefreshToken);

        MvcResult refreshResult = mockMvc.perform(
                post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.refreshToken").exists())
                .andReturn();

        String newRefreshToken = JsonPath.read(
                refreshResult.getResponse().getContentAsString(),
                "$.refreshToken"
        );

        // 6. Verify new token is different
        assertNotNull(newRefreshToken);
        assertFalse(newRefreshToken.isBlank());
        assertNotEquals(oldRefreshToken, newRefreshToken);
    }
    @Test
void shouldRevokeTokenFamilyWhenOldRefreshTokenIsReused() throws Exception {

    String email = "reuse-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Reuse",
                "lastName": "Test",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    String verificationToken = tokenCaptor.getValue();

    // 3. Verify email
    String verifyRequest = """
            {
                "token": "%s"
            }
            """.formatted(verificationToken);

    mockMvc.perform(post("/api/v1/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content(verifyRequest))
            .andExpect(status().isOk());

    // 4. Login and obtain Token A
    String loginRequest = """
            {
                "email": "%s",
                "password": "%s"
            }
            """.formatted(email, password);

    MvcResult loginResult = mockMvc.perform(
            post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(loginRequest))
            .andExpect(status().isOk())
            .andReturn();

    String tokenA = JsonPath.read(
            loginResult.getResponse().getContentAsString(),
            "$.refreshToken"
    );

    // 5. Rotate Token A and obtain Token B
    String firstRefreshRequest = """
            {
                "refreshToken": "%s"
            }
            """.formatted(tokenA);

    MvcResult firstRefreshResult = mockMvc.perform(
            post("/api/v1/auth/refresh")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(firstRefreshRequest))
            .andExpect(status().isOk())
            .andReturn();

    String tokenB = JsonPath.read(
            firstRefreshResult.getResponse().getContentAsString(),
            "$.refreshToken"
    );

    assertNotEquals(tokenA, tokenB);

    // 6. Reuse Token A - should be rejected
    String reuseRequest = """
            {
                "refreshToken": "%s"
            }
            """.formatted(tokenA);

    mockMvc.perform(post("/api/v1/auth/refresh")
            .contentType(MediaType.APPLICATION_JSON)
            .content(reuseRequest))
            .andExpect(status().isUnauthorized());

    // 7. Token B should also be rejected
    String replacementRequest = """
            {
                "refreshToken": "%s"
            }
            """.formatted(tokenB);

    mockMvc.perform(post("/api/v1/auth/refresh")
            .contentType(MediaType.APPLICATION_JSON)
            .content(replacementRequest))
            .andExpect(status().isUnauthorized());
}

@Test
@Transactional(propagation = Propagation.NOT_SUPPORTED)
void shouldAllowOnlyOneConcurrentRefreshRequest() throws Exception {

    String email = "concurrent-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Concurrent",
                "lastName": "Test",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    String verificationToken = tokenCaptor.getValue();

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"token": "%s"}
                    """.formatted(verificationToken)))
            .andExpect(status().isOk());

    // 4. Login
    String loginRequest = """
            {
                "email": "%s",
                "password": "%s"
            }
            """.formatted(email, password);

    MvcResult loginResult = mockMvc.perform(
            post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(loginRequest))
            .andExpect(status().isOk())
            .andReturn();

    String tokenA = JsonPath.read(
            loginResult.getResponse().getContentAsString(),
            "$.refreshToken"
    );

    // 5. Prepare two simultaneous requests
    String refreshRequest = """
            {"refreshToken": "%s"}
            """.formatted(tokenA);

    ExecutorService executor = Executors.newFixedThreadPool(2);

    CountDownLatch ready = new CountDownLatch(2);
    CountDownLatch start = new CountDownLatch(1);

    try {
        CompletableFuture<MvcResult> requestOne =
                CompletableFuture.supplyAsync(() -> {
                    ready.countDown();

                    try {
                        if (!start.await(10, TimeUnit.SECONDS)) {
                            throw new IllegalStateException(
                                    "Concurrent test timed out"
                            );
                        }

                        return mockMvc.perform(
                                post("/api/v1/auth/refresh")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(refreshRequest)
                        ).andReturn();

                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }, executor);

        CompletableFuture<MvcResult> requestTwo =
                CompletableFuture.supplyAsync(() -> {
                    ready.countDown();

                    try {
                        if (!start.await(10, TimeUnit.SECONDS)) {
                            throw new IllegalStateException(
                                    "Concurrent test timed out"
                            );
                        }

                        return mockMvc.perform(
                                post("/api/v1/auth/refresh")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(refreshRequest)
                        ).andReturn();

                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }, executor);

        // 6. Release both requests together
        assertTrue(
                ready.await(10, TimeUnit.SECONDS),
                "Both requests should be ready"
        );

        start.countDown();

        MvcResult resultOne = requestOne.get(30, TimeUnit.SECONDS);
        MvcResult resultTwo = requestTwo.get(30, TimeUnit.SECONDS);

        int statusOne = resultOne.getResponse().getStatus();
        int statusTwo = resultTwo.getResponse().getStatus();

        // 7. Exactly one request should succeed
        assertTrue(
                (statusOne == 200 && statusTwo == 401)
                        || (statusOne == 401 && statusTwo == 200),
                "Expected exactly one successful refresh and one rejection. "
                        + "Actual statuses: " + statusOne + ", " + statusTwo
        );

        // 8. Get the replacement token
        MvcResult successfulResult =
                statusOne == 200 ? resultOne : resultTwo;

        String tokenB = JsonPath.read(
                successfulResult.getResponse().getContentAsString(),
                "$.refreshToken"
        );

        // 9. Reuse detection should invalidate Token B
        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"refreshToken": "%s"}
                        """.formatted(tokenB)))
                .andExpect(status().isUnauthorized());

    } finally {
        executor.shutdownNow();
    }
}

@Test
void shouldRejectExpiredAccessToken() throws Exception {

    SecretKey key = Keys.hmacShaKeyFor(
            Decoders.BASE64.decode(jwtSecret)
    );

    Instant now = Instant.now();

    String expiredToken = Jwts.builder()
            .subject("expired@example.com")
            .claim("userId", java.util.UUID.randomUUID().toString())
            .claim("roles", List.of("CUSTOMER"))
            .issuedAt(Date.from(now.minusSeconds(3600)))
            .expiration(Date.from(now.minusSeconds(1800)))
            .signWith(key)
            .compact();

    mockMvc.perform(get("/api/v1/accounts")
                    .header("Authorization", "Bearer " + expiredToken))
            .andExpect(status().isUnauthorized());
}

@Test
void shouldRejectTamperedAccessToken() throws Exception {

    SecretKey key = Keys.hmacShaKeyFor(
            Decoders.BASE64.decode(jwtSecret)
    );

    Instant now = Instant.now();

    String validToken = Jwts.builder()
            .subject("tampered@example.com")
            .claim("userId", UUID.randomUUID().toString())
            .claim("roles", List.of("CUSTOMER"))
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plusSeconds(900)))
            .signWith(key)
            .compact();

    String[] tokenParts = validToken.split("\\.");

    String signature = tokenParts[2];

    String modifiedSignature =
            (signature.charAt(0) == 'A' ? "B" : "A")
                    + signature.substring(1);

    String tamperedToken = tokenParts[0] + "."
            + tokenParts[1] + "."
            + modifiedSignature;

    mockMvc.perform(get("/api/v1/accounts")
                    .header("Authorization", "Bearer " + tamperedToken))
            .andExpect(status().isUnauthorized());
}

@Test
void shouldRejectAccessTokenAfterLogout() throws Exception {

    String email = "logout-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Logout",
                "lastName": "Test",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"token": "%s"}
                    """.formatted(tokenCaptor.getValue())))
            .andExpect(status().isOk());

    // 4. Login
    MvcResult loginResult = mockMvc.perform(
            post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                                "email": "%s",
                                "password": "%s"
                            }
                            """.formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn();

    String response = loginResult.getResponse().getContentAsString();

    String accessToken = JsonPath.read(response, "$.accessToken");
    String refreshToken = JsonPath.read(response, "$.refreshToken");

    // 5. Logout
    mockMvc.perform(post("/api/v1/auth/logout")
            .header("Authorization", "Bearer " + accessToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"refreshToken": "%s"}
                    """.formatted(refreshToken)))
            .andExpect(status().isOk());

    // 6. Try using the same access token after logout
    mockMvc.perform(get("/api/v1/accounts")
            .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isUnauthorized());
}
@Test
void shouldRejectAccessForSuspendedUser() throws Exception {

    String email = "suspended-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Suspended",
                "lastName": "Test",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"token": "%s"}
                    """.formatted(tokenCaptor.getValue())))
            .andExpect(status().isOk());

    // 4. Login
    MvcResult loginResult = mockMvc.perform(
            post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                                "email": "%s",
                                "password": "%s"
                            }
                            """.formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn();

    String accessToken = JsonPath.read(
            loginResult.getResponse().getContentAsString(),
            "$.accessToken"
    );

    // 5. Change account status to SUSPENDED
    AppUser user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow();

    user.setStatus(UserStatus.SUSPENDED);
    userRepository.saveAndFlush(user);

    // 6. Try accessing protected API
    mockMvc.perform(get("/api/v1/accounts")
            .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isUnauthorized());
}

@Test
void shouldRejectAccessForLockedUser() throws Exception {

    String email = "locked-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Locked",
                "lastName": "Test",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"token": "%s"}
                    """.formatted(tokenCaptor.getValue())))
            .andExpect(status().isOk());

    // 4. Login
    MvcResult loginResult = mockMvc.perform(
            post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                                "email": "%s",
                                "password": "%s"
                            }
                            """.formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn();

    String accessToken = JsonPath.read(
            loginResult.getResponse().getContentAsString(),
            "$.accessToken"
    );

    // 5. Change account status to LOCKED
    AppUser user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow();

    user.setStatus(UserStatus.LOCKED);
    userRepository.saveAndFlush(user);

    // 6. Try accessing protected API
    mockMvc.perform(get("/api/v1/accounts")
            .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isUnauthorized());
}

@Test
void shouldDenyCustomerAccessToFraudDashboard() throws Exception {

    String email = "customer-fraud-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Fraud",
                "lastName": "Test",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"token": "%s"}
                    """.formatted(tokenCaptor.getValue())))
            .andExpect(status().isOk());

    // 4. Login as customer
    MvcResult loginResult = mockMvc.perform(
            post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                                "email": "%s",
                                "password": "%s"
                            }
                            """.formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn();

    String accessToken = JsonPath.read(
            loginResult.getResponse().getContentAsString(),
            "$.accessToken"
    );

    // 5. Customer tries to access fraud dashboard
    mockMvc.perform(get("/api/v1/fraud/dashboard/summary")
            .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isForbidden());
}

@Test
void shouldAllowFraudAnalystAccessToFraudDashboard() throws Exception {

    String email = "analyst-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Analyst",
                "lastName": "Test",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"token": "%s"}
                    """.formatted(tokenCaptor.getValue())))
            .andExpect(status().isOk());

    // 4. Assign FRAUD_ANALYST role
    AppUser user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow();

    var analystRole = roleRepository.findByName("FRAUD_ANALYST")
            .orElseThrow(() -> new IllegalStateException(
                    "FRAUD_ANALYST role not found"));

    userRoleRepository.saveAndFlush(new UserRole(user, analystRole));

    // 5. Login
    MvcResult loginResult = mockMvc.perform(
            post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                                "email": "%s",
                                "password": "%s"
                            }
                            """.formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn();

    String accessToken = JsonPath.read(
            loginResult.getResponse().getContentAsString(),
            "$.accessToken"
    );

    // 6. Access fraud dashboard
    mockMvc.perform(get("/api/v1/fraud/dashboard/summary")
            .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk());
}

@Test
void shouldAllowFraudAnalystAccessToMLPrediction() throws Exception {

    String email = "analyst-ml-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Analyst",
                "lastName": "Test",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"token": "%s"}
                    """.formatted(tokenCaptor.getValue())))
            .andExpect(status().isOk());

    // 4. Assign FRAUD_ANALYST role
    AppUser user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow();

    var analystRole = roleRepository.findByName("FRAUD_ANALYST")
            .orElseThrow(() -> new IllegalStateException(
                    "FRAUD_ANALYST role not found"));

    userRoleRepository.saveAndFlush(new UserRole(user, analystRole));

    // 5. Login
    MvcResult loginResult = mockMvc.perform(
            post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                                "email": "%s",
                                "password": "%s"
                            }
                            """.formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn();

    String accessToken = JsonPath.read(
        loginResult.getResponse().getContentAsString(),
        "$.accessToken"
);

org.mockito.Mockito.when(
        mlPredictionService.predict(
                org.mockito.ArgumentMatchers.any(MLPredictionRequest.class)
        )
).thenReturn(new MLPredictionResponse(
        true,
        "RandomForest",
        0.15,
        15.0,
        0.5,
        false,
        "LOW",
        "Prediction successful",
        "For demonstration purposes only"
));

    // 6. Access ML Prediction API
mockMvc.perform(post("/api/v1/ml/predict")
        .header("Authorization", "Bearer " + accessToken)
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
                {
                    "amount": 5000.00,
                    "transaction_hour": 14,
                    "is_weekend": 0,
                    "transactions_last_1h": 2,
                    "failed_txns_24h": 0,
                    "new_device": 0,
                    "new_payee": 0,
                    "geo_distance_km": 5.5,
                    "account_age_days": 365,
                    "is_international": 0,
                    "average_amount_30d": 3000.00,
                    "amount_to_average_ratio": 1.67
                }
                """))
        .andExpect(status().isOk());
}

@Test
void shouldAllowAdminAccessToMLPrediction() throws Exception {

    String email = "admin-ml-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Admin",
                "lastName": "Test",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"token": "%s"}
                    """.formatted(tokenCaptor.getValue())))
            .andExpect(status().isOk());

    // 4. Assign ADMIN role
    AppUser user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow();

    var adminRole = roleRepository.findByName("ADMIN")
            .orElseThrow(() -> new IllegalStateException(
                    "ADMIN role not found"));

    userRoleRepository.saveAndFlush(new UserRole(user, adminRole));

    // 5. Login
    MvcResult loginResult = mockMvc.perform(
            post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                                "email": "%s",
                                "password": "%s"
                            }
                            """.formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn();

    String accessToken = JsonPath.read(
            loginResult.getResponse().getContentAsString(),
            "$.accessToken"
    );

    // 6. Mock ML service
    org.mockito.Mockito.when(
            mlPredictionService.predict(
                    org.mockito.ArgumentMatchers.any(MLPredictionRequest.class)
            )
    ).thenReturn(new MLPredictionResponse(
            true,
            "RandomForest",
            0.15,
            15.0,
            0.5,
            false,
            "LOW",
            "Prediction successful",
            "For demonstration purposes only"
    ));

    // 7. Access ML Prediction API
    mockMvc.perform(post("/api/v1/ml/predict")
            .header("Authorization", "Bearer " + accessToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {
                        "amount": 5000.00,
                        "transaction_hour": 14,
                        "is_weekend": 0,
                        "transactions_last_1h": 2,
                        "failed_txns_24h": 0,
                        "new_device": 0,
                        "new_payee": 0,
                        "geo_distance_km": 5.5,
                        "account_age_days": 365,
                        "is_international": 0,
                        "average_amount_30d": 3000.00,
                        "amount_to_average_ratio": 1.67
                    }
                    """))
            .andExpect(status().isOk());
}

@Test
void shouldDenyFraudAnalystAccessToAdminUserManagement() throws Exception {

    String email = "analyst-admin-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Analyst",
                "lastName": "Test",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"token": "%s"}
                    """.formatted(tokenCaptor.getValue())))
            .andExpect(status().isOk());

    // 4. Assign FRAUD_ANALYST role
    AppUser user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow();

    var analystRole = roleRepository.findByName("FRAUD_ANALYST")
            .orElseThrow();

    userRoleRepository.saveAndFlush(new UserRole(user, analystRole));

    // 5. Login
    MvcResult loginResult = mockMvc.perform(
            post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                                "email": "%s",
                                "password": "%s"
                            }
                            """.formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn();

    String accessToken = JsonPath.read(
            loginResult.getResponse().getContentAsString(),
            "$.accessToken"
    );

    // 6. Analyst tries to access ADMIN API
    mockMvc.perform(get("/api/v1/admin/users")
            .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isForbidden());
}

@Test
void shouldDenyCustomerAccessToAdminUserManagement() throws Exception {

    String email = "customer-admin-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Customer",
                "lastName": "AdminTest",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"token": "%s"}
                    """.formatted(tokenCaptor.getValue())))
            .andExpect(status().isOk());

    // 4. Login as customer
    MvcResult loginResult = mockMvc.perform(
            post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                                "email": "%s",
                                "password": "%s"
                            }
                            """.formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn();

    String accessToken = JsonPath.read(
            loginResult.getResponse().getContentAsString(),
            "$.accessToken"
    );

    // 5. Customer tries to access admin API
    mockMvc.perform(get("/api/v1/admin/users")
            .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isForbidden());
}

@Test
void shouldDenyCustomerAccessToMLPrediction() throws Exception {

    String email = "customer-ml-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Customer",
                "lastName": "MLTest",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"token": "%s"}
                    """.formatted(tokenCaptor.getValue())))
            .andExpect(status().isOk());

    // 4. Login
    MvcResult loginResult = mockMvc.perform(
            post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                                "email": "%s",
                                "password": "%s"
                            }
                            """.formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn();

    String accessToken = JsonPath.read(
            loginResult.getResponse().getContentAsString(),
            "$.accessToken"
    );

    // 5. Customer tries to access ML API
    mockMvc.perform(post("/api/v1/ml/predict")
            .header("Authorization", "Bearer " + accessToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{}"))
            .andExpect(status().isForbidden());
}


@Test
void shouldDenyCustomerAccessToMLExplanation() throws Exception {

    String email = "customer-ml-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Customer",
                "lastName": "MLTest",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"token": "%s"}
                    """.formatted(tokenCaptor.getValue())))
            .andExpect(status().isOk());

    // 4. Login
    MvcResult loginResult = mockMvc.perform(
            post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                                "email": "%s",
                                "password": "%s"
                            }
                            """.formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn();

    String accessToken = JsonPath.read(
            loginResult.getResponse().getContentAsString(),
            "$.accessToken"
    );

    // 5. Customer tries to access ML API
    mockMvc.perform(post("/api/v1/ml/explain")
            .header("Authorization", "Bearer " + accessToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content("{}"))
            .andExpect(status().isForbidden());
}


@Test
void shouldAllowAdminAccessToAdminUserManagement() throws Exception {

    String email = "admin-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Admin",
                "lastName": "Test",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"token": "%s"}
                    """.formatted(tokenCaptor.getValue())))
            .andExpect(status().isOk());

    // 4. Assign ADMIN role
    AppUser user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow();

    var adminRole = roleRepository.findByName("ADMIN")
            .orElseThrow(() -> new IllegalStateException(
                    "ADMIN role not found"));

    userRoleRepository.saveAndFlush(new UserRole(user, adminRole));

    // 5. Login
    MvcResult loginResult = mockMvc.perform(
            post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                                "email": "%s",
                                "password": "%s"
                            }
                            """.formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn();

    String accessToken = JsonPath.read(
            loginResult.getResponse().getContentAsString(),
            "$.accessToken"
    );

    // 6. Access admin API
    mockMvc.perform(get("/api/v1/admin/users")
            .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk());
}

@Test
void shouldAllowAdminAccessToFraudDashboard() throws Exception {

    String email = "admin-fraud-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Admin",
                "lastName": "Test",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
            .contentType(MediaType.APPLICATION_JSON)
            .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                    {"token": "%s"}
                    """.formatted(tokenCaptor.getValue())))
            .andExpect(status().isOk());

    // 4. Assign ADMIN role
    AppUser user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow();

    var adminRole = roleRepository.findByName("ADMIN")
            .orElseThrow(() -> new IllegalStateException(
                    "ADMIN role not found"));

    userRoleRepository.saveAndFlush(new UserRole(user, adminRole));

    // 5. Login
    MvcResult loginResult = mockMvc.perform(
            post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                                "email": "%s",
                                "password": "%s"
                            }
                            """.formatted(email, password)))
            .andExpect(status().isOk())
            .andReturn();

    String accessToken = JsonPath.read(
            loginResult.getResponse().getContentAsString(),
            "$.accessToken"
    );

    // 6. Access fraud dashboard
    mockMvc.perform(get("/api/v1/fraud/dashboard/summary")
            .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk());
}

@Test
void shouldAllowFraudAnalystAccessToMLExplanation() throws Exception {

    String email = "analyst-explain-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Analyst",
                "lastName": "Test",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"token":"%s"}
                            """.formatted(tokenCaptor.getValue())))
            .andExpect(status().isOk());

    // 4. Assign FRAUD_ANALYST role
    AppUser user = userRepository.findByEmailIgnoreCase(email).orElseThrow();

    var role = roleRepository.findByName("FRAUD_ANALYST").orElseThrow();

    userRoleRepository.saveAndFlush(new UserRole(user, role));

    // 5. Login
    String loginRequest = """
            {
                "email": "%s",
                "password": "%s"
            }
            """.formatted(email, password);

    var loginResult = mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(loginRequest))
            .andExpect(status().isOk())
            .andReturn();

    String accessToken = JsonPath.read(
            loginResult.getResponse().getContentAsString(),
            "$.accessToken"
    );

    // 6. Mock ML explanation service
    org.mockito.Mockito.when(
            mlPredictionService.explain(
                    org.mockito.ArgumentMatchers.any(MLPredictionRequest.class)
            )
    ).thenReturn(new MLExplanationResponse(
            true,
            "RandomForest",
            0.15,
            15.0,
            "LOW",
            0.5,
            java.util.List.of(),
            java.util.List.of(),
            java.util.List.of(),
            "For demonstration purposes only",
            java.util.List.of()
    ));

    // 7. Call ML explanation API
    String explanationRequest = """
            {
                "amount": 5000.00,
                "transaction_hour": 14,
                "is_weekend": 0,
                "transactions_last_1h": 2,
                "failed_txns_24h": 0,
                "new_device": 0,
                "new_payee": 0,
                "geo_distance_km": 5.5,
                "account_age_days": 365,
                "is_international": 0,
                "average_amount_30d": 3000.00,
                "amount_to_average_ratio": 1.67
            }
            """;

    mockMvc.perform(post("/api/v1/ml/explain")
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(explanationRequest))
            .andExpect(status().isOk());
}

@Test
void shouldAllowAdminAccessToMLExplanation() throws Exception {

    String email = "admin-explain-" + UUID.randomUUID() + "@example.com";
    String password = "StrongPassword123!";

    // 1. Register customer
    String registerRequest = """
            {
                "firstName": "Analyst",
                "lastName": "Test",
                "email": "%s",
                "phoneNumber": null,
                "password": "%s"
            }
            """.formatted(email, password);

    mockMvc.perform(post("/api/v1/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(registerRequest))
            .andExpect(status().isCreated());

    // 2. Capture verification token
    ArgumentCaptor<String> tokenCaptor =
            ArgumentCaptor.forClass(String.class);

    verify(verificationEmailSender)
            .sendVerificationEmail(eq(email), tokenCaptor.capture());

    // 3. Verify email
    mockMvc.perform(post("/api/v1/auth/verify-email")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"token":"%s"}
                            """.formatted(tokenCaptor.getValue())))
            .andExpect(status().isOk());

    // 4. Assign FRAUD_ANALYST role
    AppUser user = userRepository.findByEmailIgnoreCase(email).orElseThrow();

   var role = roleRepository.findByName("ADMIN").orElseThrow();
    userRoleRepository.saveAndFlush(new UserRole(user, role));

    // 5. Login
    String loginRequest = """
            {
                "email": "%s",
                "password": "%s"
            }
            """.formatted(email, password);

    var loginResult = mockMvc.perform(post("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(loginRequest))
            .andExpect(status().isOk())
            .andReturn();

    String accessToken = JsonPath.read(
            loginResult.getResponse().getContentAsString(),
            "$.accessToken"
    );

    // 6. Mock ML explanation service
    org.mockito.Mockito.when(
            mlPredictionService.explain(
                    org.mockito.ArgumentMatchers.any(MLPredictionRequest.class)
            )
    ).thenReturn(new MLExplanationResponse(
            true,
            "RandomForest",
            0.15,
            15.0,
            "LOW",
            0.5,
            java.util.List.of(),
            java.util.List.of(),
            java.util.List.of(),
            "For demonstration purposes only",
            java.util.List.of()
    ));

    // 7. Call ML explanation API
    String explanationRequest = """
            {
                "amount": 5000.00,
                "transaction_hour": 14,
                "is_weekend": 0,
                "transactions_last_1h": 2,
                "failed_txns_24h": 0,
                "new_device": 0,
                "new_payee": 0,
                "geo_distance_km": 5.5,
                "account_age_days": 365,
                "is_international": 0,
                "average_amount_30d": 3000.00,
                "amount_to_average_ratio": 1.67
            }
            """;

    mockMvc.perform(post("/api/v1/ml/explain")
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(explanationRequest))
            .andExpect(status().isOk());
}

}