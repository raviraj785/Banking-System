package com.sbibank.enterprise.service;

import com.sbibank.enterprise.config.JwtTokenProvider;
import com.sbibank.enterprise.dto.AccountDtos;
import com.sbibank.enterprise.dto.AuthDtos;
import com.sbibank.enterprise.exception.BankingException;
import com.sbibank.enterprise.exception.ResourceNotFoundException;
import com.sbibank.enterprise.model.*;
import com.sbibank.enterprise.repository.AccountRepository;
import com.sbibank.enterprise.repository.CustomerRepository;
import com.sbibank.enterprise.repository.EmployeeRepository;
import com.sbibank.enterprise.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final EmployeeRepository employeeRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final AuthenticationManager authenticationManager;
    private final AuditService auditService;
    private final NotificationService notificationService;

    private final SecureRandom random = new SecureRandom();

    public AuthService(
            UserRepository userRepository,
            CustomerRepository customerRepository,
            EmployeeRepository employeeRepository,
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider tokenProvider,
            AuthenticationManager authenticationManager,
            AuditService auditService,
            NotificationService notificationService) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.employeeRepository = employeeRepository;
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.authenticationManager = authenticationManager;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request, String ipAddress) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BankingException("USERNAME_EXISTS", "Username is already taken: " + request.getUsername());
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BankingException("EMAIL_EXISTS", "Email is already registered: " + request.getEmail());
        }
        if (userRepository.existsByPhone(request.getPhone())) {
            throw new BankingException("PHONE_EXISTS", "Phone number is already registered: " + request.getPhone());
        }

        // 1. Create User
        User user = new User(
                request.getUsername(),
                request.getEmail(),
                request.getPhone(),
                passwordEncoder.encode(request.getPassword()),
                Role.ROLE_CUSTOMER
        );
        user = userRepository.save(user);

        // 2. Generate Customer CIF ID (e.g. CIF + 8 digits)
        String customerCif = "CIF" + (10000000 + random.nextInt(90000000));
        String maskedAadhaar = "XXXX-XXXX-" + request.getAadhaarNumber().substring(8);

        Customer customer = new Customer();
        customer.setUser(user);
        customer.setCustomerId(customerCif);
        customer.setFirstName(request.getFirstName());
        customer.setLastName(request.getLastName());
        customer.setDateOfBirth(request.getDateOfBirth());
        customer.setGender(request.getGender());
        customer.setPanNumber(request.getPanNumber().toUpperCase());
        customer.setAadhaarMasked(maskedAadhaar);
        customer.setAddress(request.getAddress());
        customer.setCity(request.getCity());
        customer.setState(request.getState());
        customer.setPostalCode(request.getPostalCode());
        customer.setOccupation(request.getOccupation());
        customer.setAnnualIncome(request.getAnnualIncome());
        customer.setKycStatus("VERIFIED");
        customer = customerRepository.save(customer);

        // 3. Create initial Savings Account (11 digits e.g. 38 + 9 digits)
        String accountNumber = "38" + (100000000L + (long)(random.nextDouble() * 900000000L));
        AccountType accType = "CURRENT".equalsIgnoreCase(request.getAccountType()) ? AccountType.CURRENT : AccountType.SAVINGS;

        Account account = new Account(
                customer,
                accountNumber,
                accType,
                request.getInitialDeposit() != null ? request.getInitialDeposit() : new BigDecimal("1000.00"),
                request.getBranchIfsc() != null ? request.getBranchIfsc() : "SBIN0001234",
                "SBI Main Branch"
        );
        account = accountRepository.save(account);

        // Audit & Notification
        auditService.log(user.getUsername(), "REGISTER", "New customer registered with CIF: " + customerCif + ", Account: " + accountNumber, ipAddress, "SUCCESS");
        notificationService.createNotification(user, "Welcome to SBI Enterprise Banking",
                "Your account " + accountNumber + " (CIF: " + customerCif + ") has been opened successfully.",
                NotificationType.ACCOUNT);

        // Generate tokens
        Map<String, Object> claims = new HashMap<>();
        claims.put("cif", customerCif);
        claims.put("name", customer.getFirstName() + " " + customer.getLastName());
        String accessToken = tokenProvider.generateAccessToken(user.getUsername(), user.getRole().name(), claims);
        String refreshToken = tokenProvider.generateRefreshToken(user.getUsername());

        return buildAuthResponse(user, customer, accessToken, refreshToken);
    }

    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request, String ipAddress) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        User user = userRepository.findByUsername(request.getUsername())
                .or(() -> userRepository.findByEmail(request.getUsername()))
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.getUsername()));

        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        Customer customer = customerRepository.findByUser(user).orElse(null);

        Map<String, Object> claims = new HashMap<>();
        if (customer != null) {
            claims.put("cif", customer.getCustomerId());
            claims.put("name", customer.getFirstName() + " " + customer.getLastName());
        }

        String accessToken = tokenProvider.generateAccessToken(user.getUsername(), user.getRole().name(), claims);
        String refreshToken = tokenProvider.generateRefreshToken(user.getUsername());

        auditService.log(user.getUsername(), "LOGIN", "Successful login from IP: " + ipAddress, ipAddress, "SUCCESS");
        notificationService.createNotification(user, "Security Alert: New Login",
                "Successful login to your banking account on " + LocalDateTime.now(), NotificationType.SECURITY);

        return buildAuthResponse(user, customer, accessToken, refreshToken);
    }

    public AuthDtos.AuthResponse refreshToken(AuthDtos.RefreshTokenRequest request) {
        if (!tokenProvider.validateToken(request.getRefreshToken())) {
            throw new BankingException("INVALID_REFRESH_TOKEN", "Refresh token is invalid or expired.");
        }

        String username = tokenProvider.getUsernameFromToken(request.getRefreshToken());
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found for token: " + username));

        Customer customer = customerRepository.findByUser(user).orElse(null);
        Map<String, Object> claims = new HashMap<>();
        if (customer != null) {
            claims.put("cif", customer.getCustomerId());
            claims.put("name", customer.getFirstName() + " " + customer.getLastName());
        }

        String newAccessToken = tokenProvider.generateAccessToken(user.getUsername(), user.getRole().name(), claims);
        return buildAuthResponse(user, customer, newAccessToken, request.getRefreshToken());
    }

    @Transactional
    public void changePassword(String username, AuthDtos.ChangePasswordRequest request, String ipAddress) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            auditService.log(username, "CHANGE_PASSWORD", "Failed password change - incorrect current password", ipAddress, "FAILURE");
            throw new BankingException("INVALID_PASSWORD", "Current password does not match.");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        auditService.log(username, "CHANGE_PASSWORD", "Password successfully changed", ipAddress, "SUCCESS");
        notificationService.createNotification(user, "Security Alert: Password Changed",
                "Your internet banking password was changed successfully.", NotificationType.SECURITY);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getProfile(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        Map<String, Object> profile = new HashMap<>();
        profile.put("id", user.getId());
        profile.put("username", user.getUsername());
        profile.put("email", user.getEmail());
        profile.put("phone", user.getPhone());
        profile.put("role", user.getRole().name());
        profile.put("lastLoginAt", user.getLastLoginAt());
        profile.put("createdAt", user.getCreatedAt());

        Customer customer = customerRepository.findByUser(user).orElse(null);
        if (customer != null) {
            profile.put("customerId", customer.getCustomerId());
            profile.put("firstName", customer.getFirstName());
            profile.put("lastName", customer.getLastName());
            profile.put("fullName", customer.getFirstName() + " " + customer.getLastName());
            profile.put("panNumber", customer.getPanNumber());
            profile.put("aadhaarMasked", customer.getAadhaarMasked());
            profile.put("dateOfBirth", customer.getDateOfBirth());
            profile.put("gender", customer.getGender());
            profile.put("address", customer.getAddress());
            profile.put("city", customer.getCity());
            profile.put("state", customer.getState());
            profile.put("postalCode", customer.getPostalCode());
            profile.put("occupation", customer.getOccupation());
            profile.put("annualIncome", customer.getAnnualIncome());
            profile.put("kycStatus", customer.getKycStatus());
        }

        Employee employee = employeeRepository.findByUser(user).orElse(null);
        if (employee != null) {
            profile.put("employeeCode", employee.getEmployeeCode());
            profile.put("department", employee.getDepartment());
            profile.put("designation", employee.getDesignation());
            profile.put("branchCode", employee.getBranchCode());
        }

        return profile;
    }

    private AuthDtos.AuthResponse buildAuthResponse(User user, Customer customer, String accessToken, String refreshToken) {
        List<AccountDtos.AccountDto> accountDtos = null;
        String customerId = null;
        String fullName = user.getUsername();

        if (customer != null) {
            customerId = customer.getCustomerId();
            fullName = customer.getFirstName() + " " + customer.getLastName();
            accountDtos = accountRepository.findByCustomer(customer).stream()
                    .map(this::mapToAccountDto)
                    .collect(Collectors.toList());
        }

        return new AuthDtos.AuthResponse(
                accessToken,
                refreshToken,
                user.getUsername(),
                user.getEmail(),
                user.getRole().name(),
                customerId,
                fullName,
                accountDtos
        );
    }

    private AccountDtos.AccountDto mapToAccountDto(Account a) {
        AccountDtos.AccountDto dto = new AccountDtos.AccountDto();
        dto.setId(a.getId());
        dto.setAccountNumber(a.getAccountNumber());
        dto.setAccountType(a.getAccountType().name());
        dto.setBalance(a.getBalance());
        dto.setCurrency(a.getCurrency());
        dto.setIfscCode(a.getIfscCode());
        dto.setBranchName(a.getBranchName());
        dto.setStatus(a.getStatus().name());
        dto.setDailyTransferLimit(a.getDailyTransferLimit());
        dto.setCreatedAt(a.getCreatedAt());
        if (a.getCustomer() != null) {
            dto.setCustomerName(a.getCustomer().getFirstName() + " " + a.getCustomer().getLastName());
            dto.setCustomerId(a.getCustomer().getCustomerId());
        }
        return dto;
    }
}
