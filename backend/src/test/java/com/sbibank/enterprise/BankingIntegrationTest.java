package com.sbibank.enterprise;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.sbibank.enterprise.repository.AccountRepository;
import com.sbibank.enterprise.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "jwt.secret=dGVzdC1vbmx5LXJ1bnRpbWUtazUzLTIxY2E2NnJhZDU=")
@AutoConfigureMockMvc
class BankingIntegrationTest {

    private static final String PASSWORD = "FictionalDemo123!";
    private static final AtomicLong PHONE = new AtomicLong(6600000000L
            + java.util.concurrent.ThreadLocalRandom.current().nextLong(100_000_000L));

    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired AccountRepository accounts;
    @Autowired TransactionRepository transactions;
    @Autowired com.sbibank.enterprise.repository.UserRepository users;
    @Autowired org.springframework.security.crypto.password.PasswordEncoder passwords;
    @Autowired com.sbibank.enterprise.config.JwtTokenProvider tokenProvider;

    @Test
    void registrationCreatesAnEmptyPendingAccountAndProtectsStaffEndpoints() throws Exception {
        JsonNode account = register();
        String access = account.get("accessToken").asText();
        String number = account.get("accounts").get(0).get("accountNumber").asText();
        assertThat(balance(number)).isEqualByComparingTo(BigDecimal.ZERO);
        mvc.perform(get("/auth/me").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk()).andExpect(jsonPath("$.kycStatus").value("PENDING"));
        mvc.perform(get("/accounts/summary").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalBalance").value(0));
        mvc.perform(get("/employees/kyc/pending").header("Authorization", "Bearer " + access)).andExpect(status().isForbidden());
        mvc.perform(get("/admin/stats").header("Authorization", "Bearer " + access)).andExpect(status().isForbidden());
    }

    @Test
    void rotatesRefreshAndRevokesTheFamilyOnReplayOrLogout() throws Exception {
        JsonNode registration = register();
        String username = registration.get("username").asText();
        postJson("/auth/login", Map.of("username", username, "password", "IncorrectPassword"), null, null)
                .andExpect(status().isUnauthorized());
        JsonNode login = parse(postJson("/auth/login", Map.of("username", username, "password", PASSWORD), null, null)
                .andExpect(status().isOk()));
        String refresh = login.get("refreshToken").asText();
        String access = login.get("accessToken").asText();
        mvc.perform(get("/auth/me").header("Authorization", "Bearer " + refresh)).andExpect(status().isUnauthorized());
        postJson("/auth/refresh", Map.of("refreshToken", access), null, null).andExpect(status().isUnauthorized());
        var claims = tokenProvider.parse(access, "ACCESS");
        String expired = tokenProvider.issue(username, tokenProvider.sessionId(claims), "ACCESS",
                java.time.Instant.now().minusSeconds(60));
        mvc.perform(get("/auth/me").header("Authorization", "Bearer " + expired)).andExpect(status().isUnauthorized());
        JsonNode rotation = parse(postJson("/auth/refresh", Map.of("refreshToken", refresh), null, null)
                .andExpect(status().isOk()));
        assertThat(rotation.get("refreshToken").asText()).isNotEqualTo(refresh);
        postJson("/auth/refresh", Map.of("refreshToken", refresh), null, null).andExpect(status().isUnauthorized());
        mvc.perform(get("/auth/me").header("Authorization", "Bearer " + access)).andExpect(status().isUnauthorized());
        postJson("/auth/logout", Map.of(), registration.get("accessToken").asText(), null).andExpect(status().isNoContent());
        postJson("/auth/refresh", Map.of("refreshToken", registration.get("refreshToken").asText()), null, null)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void transferIsIdempotentAndConservesBalances() throws Exception {
        JsonNode sender = register();
        String source = accountNumber(sender);
        String destination = accountNumber(register());
        fund(source, "1000.00", "500.00");
        String access = sender.get("accessToken").asText();
        String key = UUID.randomUUID().toString();
        long count = transactions.count();
        JsonNode first = parse(transfer(access, source, destination, "250.00", key).andExpect(status().isOk()));
        JsonNode replay = parse(transfer(access, source, destination, "250.00", key).andExpect(status().isOk()));
        assertThat(first).isEqualTo(replay);
        assertThat(transactions.count()).isEqualTo(count + 1);
        assertThat(balance(source)).isEqualByComparingTo("750.00");
        assertThat(balance(destination)).isEqualByComparingTo("250.00");
        assertThat(balance(source).add(balance(destination))).isEqualByComparingTo("1000.00");
        transfer(access, source, destination, "249.00", key).andExpect(status().isConflict());
        transfer(access, source, destination, "251.00", UUID.randomUUID().toString()).andExpect(status().isBadRequest());
        assertThat(balance(source)).isEqualByComparingTo("750.00");
    }

    @Test
    void rejectsInvalidFrozenAndUnownedTransfersWithoutChangingBalances() throws Exception {
        JsonNode sender = register();
        String source = accountNumber(sender);
        String destination = accountNumber(register());
        String access = sender.get("accessToken").asText();
        fund(source, "200.00", "500.00");
        for (String amount : new String[] { "0.00", "-1.00", "201.00", "1.001" }) {
            transfer(access, source, destination, amount, UUID.randomUUID().toString()).andExpect(status().isBadRequest());
        }
        transfer(access, source, source, "1.00", UUID.randomUUID().toString()).andExpect(status().isBadRequest());
        transfer(access, destination, source, "1.00", UUID.randomUUID().toString()).andExpect(status().isForbidden());
        var frozen = accounts.findByAccountNumber(destination).orElseThrow();
        frozen.setStatus(com.sbibank.enterprise.model.AccountStatus.FROZEN);
        accounts.saveAndFlush(frozen);
        transfer(access, source, destination, "1.00", UUID.randomUUID().toString()).andExpect(status().isForbidden());
        assertThat(balance(source)).isEqualByComparingTo("200.00");
        assertThat(balance(destination)).isEqualByComparingTo("0.00");
    }

    @Test
    void simultaneousDebitsCannotOverdraw() throws Exception {
        JsonNode sender = register();
        String source = accountNumber(sender);
        String destination = accountNumber(register());
        String access = sender.get("accessToken").asText();
        fund(source, "100.00", "500.00");
        var executor = Executors.newFixedThreadPool(2);
        try {
            var one = executor.submit(() -> transfer(access, source, destination, "75.00", UUID.randomUUID().toString())
                    .andReturn().getResponse().getStatus());
            var two = executor.submit(() -> transfer(access, source, destination, "75.00", UUID.randomUUID().toString())
                    .andReturn().getResponse().getStatus());
            assertThat(new int[] { one.get(15, TimeUnit.SECONDS), two.get(15, TimeUnit.SECONDS) }).containsExactlyInAnyOrder(200, 400);
        } finally {
            executor.shutdownNow();
        }
        assertThat(balance(source)).isEqualByComparingTo("25.00");
        assertThat(balance(destination)).isEqualByComparingTo("75.00");
    }

    @Test
    void customerCanManageSimulatedBankingTools() throws Exception {
        JsonNode auth = register();
        String access = auth.get("accessToken").asText();
        String sender = accountNumber(auth);
        String recipient = accountNumber(register());
        fund(sender, "1000.00", "500.00");

        JsonNode beneficiary = parse(postJson("/beneficiaries", Map.of("beneficiaryName", "Demo Receiver",
                "accountNumber", recipient, "confirmAccountNumber", recipient, "bankName", "Alder Banking",
                "ifscCode", "ALDR0000001"), access, null).andExpect(status().isCreated()));
        mvc.perform(patch("/beneficiaries/" + beneficiary.get("id").asLong() + "/toggle")
                        .header("Authorization", "Bearer " + access))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));

        var bill = Map.of("sourceAccountNumber", sender, "category", "ELECTRICITY", "billerName",
                "Fictional Utility", "consumerNumber", "SIM-100", "amount", new BigDecimal("100.00"));
        String key = UUID.randomUUID().toString();
        var invalidBill = new java.util.HashMap<>(bill);
        invalidBill.put("category", "INVALID");
        long transactionsBefore = transactions.count();
        postJson("/bills/pay", invalidBill, access, key).andExpect(status().isBadRequest());
        assertThat(balance(sender)).isEqualByComparingTo("1000.00");
        assertThat(transactions.count()).isEqualTo(transactionsBefore);
        JsonNode payment = parse(postJson("/bills/pay", bill, access, key).andExpect(status().isCreated()));
        assertThat(parse(postJson("/bills/pay", bill, access, key).andExpect(status().isCreated()))).isEqualTo(payment);
        assertThat(balance(sender)).isEqualByComparingTo("900.00");

        JsonNode cards = parse(mvc.perform(get("/cards/my-cards").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk()));
        long cardId = cards.get(0).get("id").asLong();
        mvc.perform(patch("/cards/" + cardId + "/status").header("Authorization", "Bearer " + access)
                .contentType("application/json").content("{\"status\":\"FROZEN\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FROZEN"));

        mvc.perform(get("/notifications/unread-count").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk()).andExpect(jsonPath("$.unreadCount").isNumber());
        postJson("/notifications/read-all", Map.of(), access, null).andExpect(status().is2xxSuccessful());
        mvc.perform(get("/notifications/unread-count").header("Authorization", "Bearer " + access))
                .andExpect(status().isOk()).andExpect(jsonPath("$.unreadCount").value(0));

        postJson("/statements/download/pdf", Map.of("accountNumber", sender), access, null)
                .andExpect(status().isOk()).andExpect(content().contentType("application/pdf"));
        postJson("/statements/download/csv", Map.of("accountNumber", sender), access, null)
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Fictional Utility")));
    }

    @Test
    void staffReviewUsesSafeDtoAndAuditEndpointRequiresAdmin() throws Exception {
        JsonNode customer = register();
        String employee = signInStaff(com.sbibank.enterprise.model.Role.ROLE_BANK_EMPLOYEE);
        String admin = signInStaff(com.sbibank.enterprise.model.Role.ROLE_ADMIN);
        JsonNode applications = parse(mvc.perform(get("/employees/kyc/pending").header("Authorization", "Bearer " + employee))
                .andExpect(status().isOk()));
        long applicantId = 0;
        for (JsonNode candidate : applications) {
            if (candidate.get("customerId").asText().equals(customer.get("customerId").asText())) {
                assertThat(candidate.get("user")).isNull();
                applicantId = candidate.get("id").asLong();
                break;
            }
        }
        assertThat(applicantId).isPositive();
        postJson("/employees/kyc/" + applicantId + "/verify", Map.of("status", "VERIFIED"), employee, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.kycStatus").value("VERIFIED"));
        mvc.perform(get("/admin/audit-logs").header("Authorization", "Bearer " + employee)).andExpect(status().isForbidden());
        mvc.perform(get("/admin/audit-logs").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray());
    }

    private String signInStaff(com.sbibank.enterprise.model.Role role) throws Exception {
        String username = "staff-" + UUID.randomUUID().toString().substring(0, 19);
        users.saveAndFlush(new com.sbibank.enterprise.model.User(username, username + "@example.invalid",
                Long.toString(PHONE.getAndIncrement()), passwords.encode(PASSWORD), role));
        return parse(postJson("/auth/login", Map.of("username", username, "password", PASSWORD), null, null)
                .andExpect(status().isOk())).get("accessToken").asText();
    }

    private JsonNode register() throws Exception {
        String username = "test-" + UUID.randomUUID().toString().substring(0, 19);
        return parse(postJson("/auth/register", Map.of("username", username, "email", username + "@example.invalid",
                "phone", Long.toString(PHONE.getAndIncrement()), "password", PASSWORD, "firstName", "Fictional",
                "lastName", "Customer", "initialDeposit", 10000), null, null).andExpect(status().isCreated()));
    }

    private ResultActions transfer(String access, String source, String destination, String amount, String key) throws Exception {
        return postJson("/transactions/transfer", Map.of("sourceAccountNumber", source, "destinationAccountNumber", destination,
                "amount", new BigDecimal(amount), "transferType", "INTERNAL"), access, key);
    }

    private ResultActions postJson(String path, Object body, String access, String key) throws Exception {
        var request = post(path).contentType("application/json").content(json.writeValueAsString(body));
        if (access != null) request.header("Authorization", "Bearer " + access);
        if (key != null) request.header("Idempotency-Key", key);
        return mvc.perform(request);
    }

    private JsonNode parse(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsString());
    }

    private String accountNumber(JsonNode auth) {
        return auth.get("accounts").get(0).get("accountNumber").asText();
    }

    private BigDecimal balance(String number) {
        return accounts.findByAccountNumber(number).orElseThrow().getBalance();
    }

    private void fund(String number, String balance, String limit) {
        var account = accounts.findByAccountNumber(number).orElseThrow();
        account.setBalance(new BigDecimal(balance));
        account.setDailyTransferLimit(new BigDecimal(limit));
        accounts.saveAndFlush(account);
    }
}
