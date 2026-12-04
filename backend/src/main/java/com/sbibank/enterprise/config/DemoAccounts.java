package com.sbibank.enterprise.config;

import com.sbibank.enterprise.model.*;
import com.sbibank.enterprise.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Component
@Profile("demo")
public class DemoAccounts implements CommandLineRunner {

    private final UserRepository users;
    private final CustomerRepository customers;
    private final AccountRepository accounts;
    private final TransactionRepository transactions;
    private final EmployeeRepository employees;
    private final CardRepository cards;
    private final PasswordEncoder passwords;
    private final String customerPassword;
    private final String employeePassword;
    private final String adminPassword;

    public DemoAccounts(UserRepository users, CustomerRepository customers, AccountRepository accounts,
                        TransactionRepository transactions, EmployeeRepository employees, CardRepository cards,
                        PasswordEncoder passwords, @Value("${DEMO_CUSTOMER_PASSWORD}") String customerPassword,
                        @Value("${DEMO_EMPLOYEE_PASSWORD}") String employeePassword,
                        @Value("${DEMO_ADMIN_PASSWORD}") String adminPassword) {
        this.users = users;
        this.customers = customers;
        this.accounts = accounts;
        this.transactions = transactions;
        this.employees = employees;
        this.cards = cards;
        this.passwords = passwords;
        this.customerPassword = customerPassword;
        this.employeePassword = employeePassword;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.existsByUsername("alder-demo-admin")) {
            return;
        }
        createCustomer("alder-demo-sender", "Sender", "6000000001", "90000000001", new BigDecimal("25000.00"));
        createCustomer("alder-demo-receiver", "Receiver", "6000000002", "90000000002", BigDecimal.ZERO);
        User employee = createUser("alder-demo-employee", "6000000003", employeePassword, Role.ROLE_BANK_EMPLOYEE);
        employees.save(new Employee(employee, "DEMO-02", "Simulator", "Demo reviewer", "ALDR0000001"));
        createUser("alder-demo-admin", "6000000004", adminPassword, Role.ROLE_ADMIN);
    }

    private void createCustomer(String username, String lastName, String phone, String number, BigDecimal balance) {
        User user = createUser(username, phone, customerPassword, Role.ROLE_CUSTOMER);
        Customer customer = new Customer();
        customer.setUser(user);
        customer.setFirstName("Demo");
        customer.setLastName(lastName);
        customer.setCustomerId("DEMO-" + lastName);
        customer.setKycStatus("VERIFIED");
        customers.save(customer);
        Account account = accounts.save(new Account(customer, number, AccountType.SAVINGS, balance,
                "ALDR0000001", "Alder Simulation Branch"));
        if (balance.signum() > 0) {
            cards.save(new Card(account, "SIM-0001", "Demo Sender", CardType.DEBIT, CardNetwork.RUPAY, "12/39"));
            Transaction funding = new Transaction();
            funding.setTransactionId(UUID.randomUUID().toString().replace("-", ""));
            funding.setReferenceNumber(UUID.randomUUID().toString().replace("-", ""));
            funding.setDestinationAccount(account);
            funding.setAmount(balance);
            funding.setType(TransactionType.DEPOSIT);
            funding.setDescription("Initial fictional demo funding");
            funding.setDestinationBalanceAfter(balance);
            transactions.save(funding);
        }
    }

    private User createUser(String username, String phone, String password, Role role) {
        if (password.length() < 12 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Demo passwords must be at least 12 characters and at most 72 UTF-8 bytes");
        }
        return users.save(new User(username, username + "@example.invalid", phone, passwords.encode(password), role));
    }
}
