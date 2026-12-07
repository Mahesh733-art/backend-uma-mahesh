package com.chubb.claims_management.security;

import com.chubb.claims_management.claim.api.ClaimSubmissionRequest;
import com.chubb.claims_management.claim.application.ClaimService;
import com.chubb.claims_management.claim.domain.ClaimType;
import com.chubb.claims_management.claim.domain.Market;
import com.chubb.claims_management.claim.persistence.ClaimActivityRepository;
import com.chubb.claims_management.claim.persistence.ClaimRepository;
import com.chubb.claims_management.events.OutboxEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "CLAIMANT_PASSWORD=test-claimant-password",
        "OFFICER_PASSWORD=test-officer-password",
        "MANAGER_PASSWORD=test-manager-password"
})
class ClaimSecurityIntegrationTest {
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final Pattern CLAIM_ID = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"");

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private ClaimService claimService;

    @Autowired
    private ClaimRepository claims;

    @Autowired
    private ClaimActivityRepository activities;

    @Autowired
    private OutboxEventRepository outboxEvents;

    @BeforeEach
    void clearDatabase() {
        outboxEvents.deleteAll();
        activities.deleteAll();
        claims.deleteAll();
    }

    @Test
    void claimantCanOnlyReadClaimsOwnedByTheirAuthenticatedIdentity() throws Exception {
        UUID otherClaimId = claimService.submit(submission(), "other@example.com").getId();

        assertEquals(401, send("GET", "/api/v1/workload", null, null).statusCode());
        assertEquals(403, send("GET", "/api/v1/workload", null,
                "claimant@example.com:test-claimant-password").statusCode());
        assertEquals(403, send("GET", "/api/v1/claims/" + otherClaimId, null,
                "claimant@example.com:test-claimant-password").statusCode());
        assertEquals(403, send("POST", "/api/v1/claims/" + otherClaimId + "/information",
                "{\"details\":\"Claim information\"}",
                "claimant@example.com:test-claimant-password").statusCode());
        assertEquals(403, send("GET", "/api/v1/claims/" + otherClaimId, null,
                "officer@example.com:test-officer-password").statusCode());
        assertEquals(200, send("GET", "/api/v1/claims/" + otherClaimId, null,
                "manager@example.com:test-manager-password").statusCode());

        HttpResponse<String> submitted = send("POST", "/api/v1/claims", submissionJson(),
                "claimant@example.com:test-claimant-password");
        assertEquals(201, submitted.statusCode());
        assertTrue(submitted.body().contains("\"claimantEmail\":\"claimant@example.com\""));

        UUID ownClaimId = extractId(submitted.body());
        assertEquals(200, send("GET", "/api/v1/claims/" + ownClaimId, null,
                "claimant@example.com:test-claimant-password").statusCode());
        assertEquals(200, send("GET", "/api/v1/claims/" + ownClaimId + "/activities", null,
                "claimant@example.com:test-claimant-password").statusCode());
    }

    @Test
    void authenticatedStaffIdentityControlsWorkflowAndWorkloadScope() throws Exception {
        UUID claimId = claimService.submit(submission(), "claimant@example.com").getId();

        assertEquals(403, send("POST", "/api/v1/claims/" + claimId + "/assignment",
                "{\"officerId\":\"officer@example.com\"}",
                "officer@example.com:test-officer-password").statusCode());

        assertEquals(200, send("POST", "/api/v1/claims/" + claimId + "/assignment",
                "{\"officerId\":\"officer@example.com\"}",
                "manager@example.com:test-manager-password").statusCode());
        assertEquals(200, send("GET", "/api/v1/claims/" + claimId, null,
                "officer@example.com:test-officer-password").statusCode());

        HttpResponse<String> review = send("POST", "/api/v1/claims/" + claimId + "/review",
                "{\"details\":\"Review started\"}",
                "officer@example.com:test-officer-password");
        assertEquals(200, review.statusCode());
        assertTrue(review.body().contains("\"status\":\"IN_REVIEW\""));
        HttpResponse<String> workload = send("GET", "/api/v1/workload", null,
                "officer@example.com:test-officer-password");
        assertEquals(200, workload.statusCode());
        assertTrue(workload.body().contains("\"assignedOfficer\":\"officer@example.com\""));

        assertEquals(403, send("GET", "/api/v1/claims", null,
                "claimant@example.com:test-claimant-password").statusCode());
    }

    @Test
    void claimsOfficerCanPickUpAnUnassignedClaimOnlyOnce() throws Exception {
        UUID claimId = claimService.submit(submission(), "claimant@example.com").getId();

        HttpResponse<String> pickedUp = send("POST", "/api/v1/claims/" + claimId + "/pickup", null,
                "officer@example.com:test-officer-password");
        assertEquals(200, pickedUp.statusCode());
        assertTrue(pickedUp.body().contains("\"assignedOfficer\":\"officer@example.com\""));

        assertEquals(409, send("POST", "/api/v1/claims/" + claimId + "/pickup", null,
                "officer@example.com:test-officer-password").statusCode());
        assertEquals(403, send("POST", "/api/v1/claims/" + UUID.randomUUID() + "/pickup", null,
                "manager@example.com:test-manager-password").statusCode());
    }

    private ClaimSubmissionRequest submission() {
        return new ClaimSubmissionRequest(
                "Test claimant", Market.SG, ClaimType.MOTOR, LocalDate.now().minusDays(1),
                "Vehicle damage", "SGD", new java.math.BigDecimal("1500.00")
        );
    }

    private String submissionJson() {
        return """
                {
                  "claimantName": "Test claimant",
                  "market": "SG",
                  "type": "MOTOR",
                  "incidentDate": "%s",
                  "incidentDescription": "Vehicle damage",
                  "currency": "SGD",
                  "estimatedLiability": 1500.00
                }
                """.formatted(LocalDate.now().minusDays(1));
    }

    private HttpResponse<String> send(String method, String path, String body, String credentials)
            throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:" + port + path));
        if (credentials != null) {
            String encoded = Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
            request.header("Authorization", "Basic " + encoded);
        }
        if (body == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            request.header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(body));
        }
        return HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private UUID extractId(String responseBody) {
        Matcher matcher = CLAIM_ID.matcher(responseBody);
        if (!matcher.find()) {
            throw new AssertionError("Response did not contain a claim ID: " + responseBody);
        }
        return UUID.fromString(matcher.group(1));
    }
}
