package com.sbibank.enterprise.config;

import com.sbibank.enterprise.model.*;
import com.sbibank.enterprise.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final EmployeeRepository employeeRepository;
    private final BranchRepository branchRepository;
    private final AccountRepository accountRepository;
    private final BeneficiaryRepository beneficiaryRepository;
    private final TransactionRepository transactionRepository;
    private final CardRepository cardRepository;
    private final BillPaymentRepository billPaymentRepository;
    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UserRepository userRepository,
            CustomerRepository customerRepository,
            EmployeeRepository employeeRepository,
            BranchRepository branchRepository,
            AccountRepository accountRepository,
            BeneficiaryRepository beneficiaryRepository,
            TransactionRepository transactionRepository,
            CardRepository cardRepository,
            BillPaymentRepository billPaymentRepository,
            NotificationRepository notificationRepository,
            AuditLogRepository auditLogRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.employeeRepository = employeeRepository;
        this.branchRepository = branchRepository;
        this.accountRepository = accountRepository;
        this.beneficiaryRepository = beneficiaryRepository;
        this.transactionRepository = transactionRepository;
        this.cardRepository = cardRepository;
        this.billPaymentRepository = billPaymentRepository;
        this.notificationRepository = notificationRepository;
        this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            logger.info("Database already seeded. Skipping initial data generation.");
            return;
        }

        logger.info("==========================================================");
        logger.info("Seeding Indian Enterprise Banking initial seed data...");
        logger.info("==========================================================");

        // 1. Branches
        Branch cpBranch = branchRepository.save(new Branch(
                "SBI Connaught Place Main Branch", "SBIN0001234", "110002001",
                "11, Parliament Street, Connaught Place", "New Delhi", "Delhi", "011-23374821"
        ));
        Branch narimanBranch = branchRepository.save(new Branch(
                "SBI Nariman Point Branch", "SBIN0000300", "400002005",
                "Air India Building, Nariman Point", "Mumbai", "Maharashtra", "022-22024501"
        ));
        Branch blrBranch = branchRepository.save(new Branch(
                "SBI Brigade Road Branch", "SBIN0000814", "560002010",
                "65, Brigade Road, Ashok Nagar", "Bengaluru", "Karnataka", "080-25584912"
        ));

        // 2. Admin User
        User adminUser = new User(
                "admin", "admin@sbi.co.in", "9810012345",
                passwordEncoder.encode("Admin@123"), Role.ROLE_ADMIN
        );
        userRepository.save(adminUser);

        // 3. Employee User
        User employeeUser = new User(
                "employee1", "staff.cp@sbi.co.in", "9810054321",
                passwordEncoder.encode("Employee@123"), Role.ROLE_BANK_EMPLOYEE
        );
        userRepository.save(employeeUser);
        employeeRepository.save(new Employee(employeeUser, "EMP8402", "Operations & KYC Desk", "Senior Branch Officer", "SBIN0001234"));

        // 4. Customer 1: Rahul Sharma (Primary Demo Account)
        User rahulUser = new User(
                "rahul.sharma", "rahul.sharma@example.com", "9876543210",
                passwordEncoder.encode("Password@123"), Role.ROLE_CUSTOMER
        );
        userRepository.save(rahulUser);

        Customer rahulCustomer = new Customer();
        rahulCustomer.setUser(rahulUser);
        rahulCustomer.setCustomerId("CIF48291048");
        rahulCustomer.setFirstName("Rahul");
        rahulCustomer.setLastName("Sharma");
        rahulCustomer.setDateOfBirth(LocalDate.of(1992, 5, 14));
        rahulCustomer.setGender("MALE");
        rahulCustomer.setPanNumber("ABCDE1234F");
        rahulCustomer.setAadhaarMasked("XXXX-XXXX-8921");
        rahulCustomer.setAddress("B-402, Green Valley Apartments, Dwarka Sector 12");
        rahulCustomer.setCity("New Delhi");
        rahulCustomer.setState("Delhi");
        rahulCustomer.setPostalCode("110075");
        rahulCustomer.setOccupation("Senior Software Engineer");
        rahulCustomer.setAnnualIncome("₹18,00,000");
        rahulCustomer.setKycStatus("VERIFIED");
        customerRepository.save(rahulCustomer);

        Account rahulSavings = new Account(
                rahulCustomer, "38291048291", AccountType.SAVINGS,
                new BigDecimal("185450.00"), cpBranch.getIfscCode(), cpBranch.getBranchName()
        );
        rahulSavings = accountRepository.save(rahulSavings);

        Account rahulCurrent = new Account(
                rahulCustomer, "38291048299", AccountType.CURRENT,
                new BigDecimal("45000.00"), cpBranch.getIfscCode(), cpBranch.getBranchName()
        );
        rahulCurrent = accountRepository.save(rahulCurrent);

        // Cards for Rahul
        cardRepository.save(new Card(
                rahulSavings, "4532 8901 2345 8492", "RAHUL SHARMA",
                CardType.DEBIT, CardNetwork.RUPAY, "08/29"
        ));
        cardRepository.save(new Card(
                rahulCurrent, "5241 6789 0123 3921", "RAHUL SHARMA",
                CardType.CREDIT, CardNetwork.VISA, "11/28"
        ));

        // 5. Customer 2: Priya Patel
        User priyaUser = new User(
                "priya.patel", "priya.patel@example.com", "9876543211",
                passwordEncoder.encode("Password@123"), Role.ROLE_CUSTOMER
        );
        userRepository.save(priyaUser);

        Customer priyaCustomer = new Customer();
        priyaCustomer.setUser(priyaUser);
        priyaCustomer.setCustomerId("CIF48291049");
        priyaCustomer.setFirstName("Priya");
        priyaCustomer.setLastName("Patel");
        priyaCustomer.setDateOfBirth(LocalDate.of(1995, 8, 22));
        priyaCustomer.setGender("FEMALE");
        priyaCustomer.setPanNumber("BPKPP9876Q");
        priyaCustomer.setAadhaarMasked("XXXX-XXXX-4512");
        priyaCustomer.setAddress("401, Sea View Residency, Bandra West");
        priyaCustomer.setCity("Mumbai");
        priyaCustomer.setState("Maharashtra");
        priyaCustomer.setPostalCode("400050");
        priyaCustomer.setOccupation("Product Designer");
        priyaCustomer.setAnnualIncome("₹14,50,000");
        priyaCustomer.setKycStatus("VERIFIED");
        customerRepository.save(priyaCustomer);

        Account priyaSavings = new Account(
                priyaCustomer, "38291048292", AccountType.SAVINGS,
                new BigDecimal("92300.00"), narimanBranch.getIfscCode(), narimanBranch.getBranchName()
        );
        priyaSavings = accountRepository.save(priyaSavings);

        cardRepository.save(new Card(
                priyaSavings, "4111 2345 6789 1294", "PRIYA PATEL",
                CardType.DEBIT, CardNetwork.VISA, "03/30"
        ));

        // 6. Customer 3: Amit Verma
        User amitUser = new User(
                "amit.verma", "amit.verma@example.com", "9876543212",
                passwordEncoder.encode("Password@123"), Role.ROLE_CUSTOMER
        );
        userRepository.save(amitUser);

        Customer amitCustomer = new Customer();
        amitCustomer.setUser(amitUser);
        amitCustomer.setCustomerId("CIF48291050");
        amitCustomer.setFirstName("Amit");
        amitCustomer.setLastName("Verma");
        amitCustomer.setDateOfBirth(LocalDate.of(1989, 12, 3));
        amitCustomer.setGender("MALE");
        amitCustomer.setPanNumber("CKLPV5432M");
        amitCustomer.setAadhaarMasked("XXXX-XXXX-9901");
        amitCustomer.setAddress("12, Indiranagar 100 Feet Road");
        amitCustomer.setCity("Bengaluru");
        amitCustomer.setState("Karnataka");
        amitCustomer.setPostalCode("560038");
        amitCustomer.setOccupation("Chartered Accountant");
        amitCustomer.setAnnualIncome("₹22,00,000");
        amitCustomer.setKycStatus("VERIFIED");
        customerRepository.save(amitCustomer);

        Account amitSavings = new Account(
                amitCustomer, "38291048293", AccountType.SAVINGS,
                new BigDecimal("45000.00"), blrBranch.getIfscCode(), blrBranch.getBranchName()
        );
        accountRepository.save(amitSavings);

        // 7. Customer 4: Vikram Singh (Pending KYC for Employee queue testing)
        User vikramUser = new User(
                "vikram.singh", "vikram.singh@example.com", "9876543213",
                passwordEncoder.encode("Password@123"), Role.ROLE_CUSTOMER
        );
        userRepository.save(vikramUser);

        Customer vikramCustomer = new Customer();
        vikramCustomer.setUser(vikramUser);
        vikramCustomer.setCustomerId("CIF48291051");
        vikramCustomer.setFirstName("Vikram");
        vikramCustomer.setLastName("Singh");
        vikramCustomer.setDateOfBirth(LocalDate.of(1996, 2, 18));
        vikramCustomer.setGender("MALE");
        vikramCustomer.setPanNumber("DPASV1122R");
        vikramCustomer.setAadhaarMasked("XXXX-XXXX-3344");
        vikramCustomer.setAddress("Flat 10, Civil Lines");
        vikramCustomer.setCity("Jaipur");
        vikramCustomer.setState("Rajasthan");
        vikramCustomer.setPostalCode("302006");
        vikramCustomer.setOccupation("Business Analyst");
        vikramCustomer.setAnnualIncome("₹9,00,000");
        vikramCustomer.setKycStatus("PENDING");
        customerRepository.save(vikramCustomer);

        Account vikramSavings = new Account(
                vikramCustomer, "38291048294", AccountType.SAVINGS,
                new BigDecimal("5000.00"), cpBranch.getIfscCode(), cpBranch.getBranchName()
        );
        accountRepository.save(vikramSavings);

        // 8. Beneficiaries for Rahul
        beneficiaryRepository.save(new Beneficiary(
                rahulCustomer, "Priya Patel", priyaSavings.getAccountNumber(),
                priyaSavings.getIfscCode(), "State Bank of India", "Priya Mumbai", new BigDecimal("50000.00")
        ));
        beneficiaryRepository.save(new Beneficiary(
                rahulCustomer, "Amit Verma", amitSavings.getAccountNumber(),
                amitSavings.getIfscCode(), "State Bank of India", "Amit CA", new BigDecimal("100000.00")
        ));
        beneficiaryRepository.save(new Beneficiary(
                rahulCustomer, "Suresh Kumar", "20194820194",
                "HDFC0000128", "HDFC Bank Ltd", "Landlord Rent", new BigDecimal("75000.00")
        ));

        // 9. Realistic Sample Transactions for Rahul
        LocalDateTime now = LocalDateTime.now();

        // Salary Credit
        Transaction t1 = new Transaction();
        t1.setTransactionId("TXN20260901001");
        t1.setReferenceNumber("UTR20260901001");
        t1.setDestinationAccount(rahulSavings);
        t1.setAmount(new BigDecimal("150000.00"));
        t1.setType(TransactionType.NEFT);
        t1.setCategory(TransactionCategory.SALARY);
        t1.setStatus(TransactionStatus.SUCCESS);
        t1.setDescription("Monthly Salary Credit from TechCorp India Pvt Ltd");
        t1.setDestinationBalanceAfter(new BigDecimal("210000.00"));
        t1.setBeneficiaryName("TechCorp India");
        transactionRepository.save(t1);

        // Electricity Bill Payment
        Transaction t2 = new Transaction();
        t2.setTransactionId("TXN20260902002");
        t2.setReferenceNumber("UTR20260902002");
        t2.setSourceAccount(rahulSavings);
        t2.setAmount(new BigDecimal("2450.00"));
        t2.setType(TransactionType.BILL_PAY);
        t2.setCategory(TransactionCategory.UTILITIES);
        t2.setStatus(TransactionStatus.SUCCESS);
        t2.setDescription("Electricity Bill to Tata Power Delhi Distribution");
        t2.setSourceBalanceAfter(new BigDecimal("207550.00"));
        t2 = transactionRepository.save(t2);

        billPaymentRepository.save(new BillPayment(
                rahulCustomer, rahulSavings, BillCategory.ELECTRICITY,
                "Tata Power DDL", "CA-982104921", new BigDecimal("2450.00"), t2, "BBPS982104921"
        ));

        // Transfer to Priya
        Transaction t3 = new Transaction();
        t3.setTransactionId("TXN20260903003");
        t3.setReferenceNumber("UTR20260903003");
        t3.setSourceAccount(rahulSavings);
        t3.setDestinationAccount(priyaSavings);
        t3.setAmount(new BigDecimal("15000.00"));
        t3.setType(TransactionType.IMPS);
        t3.setCategory(TransactionCategory.TRANSFER);
        t3.setStatus(TransactionStatus.SUCCESS);
        t3.setDescription("Transfer to Priya Patel for Project Collaboration");
        t3.setSourceBalanceAfter(new BigDecimal("192550.00"));
        t3.setDestinationBalanceAfter(new BigDecimal("92300.00"));
        t3.setBeneficiaryName("Priya Patel");
        transactionRepository.save(t3);

        // Broadband Internet Bill
        Transaction t4 = new Transaction();
        t4.setTransactionId("TXN20260903004");
        t4.setReferenceNumber("UTR20260903004");
        t4.setSourceAccount(rahulSavings);
        t4.setAmount(new BigDecimal("1179.00"));
        t4.setType(TransactionType.BILL_PAY);
        t4.setCategory(TransactionCategory.UTILITIES);
        t4.setStatus(TransactionStatus.SUCCESS);
        t4.setDescription("JioFiber Ultra Broadband Monthly Bill");
        t4.setSourceBalanceAfter(new BigDecimal("185450.00"));
        t4 = transactionRepository.save(t4);

        billPaymentRepository.save(new BillPayment(
                rahulCustomer, rahulSavings, BillCategory.INTERNET,
                "JioFiber Broadband", "JIO-011-892102", new BigDecimal("1179.00"), t4, "BBPS110294821"
        ));

        // 10. Notifications
        notificationRepository.save(new Notification(
                rahulUser, "Welcome to SBI Enterprise Banking",
                "Your account 38291048291 is active. Explore IMPS/NEFT transfers, bill payments, and cards.",
                NotificationType.ACCOUNT
        ));
        notificationRepository.save(new Notification(
                rahulUser, "Salary Credited",
                "₹1,50,000.00 credited to account 38291048291 from TechCorp India Pvt Ltd.",
                NotificationType.TRANSFER
        ));
        notificationRepository.save(new Notification(
                rahulUser, "Bill Payment Success",
                "Electricity bill of ₹2,450.00 paid successfully to Tata Power DDL.",
                NotificationType.BILL_PAY
        ));

        // 11. Initial Audit Logs
        auditLogRepository.save(new AuditLog("system", "SYSTEM_STARTUP", "Core Banking Initialized successfully", "127.0.0.1", "SUCCESS"));
        auditLogRepository.save(new AuditLog("rahul.sharma", "LOGIN", "Login via Web Portal", "127.0.0.1", "SUCCESS"));

        logger.info("==========================================================");
        logger.info("SBI Enterprise Banking Seed Completed successfully!");
        logger.info("Credentials:");
        logger.info("  Admin:    admin / Admin@123");
        logger.info("  Employee: employee1 / Employee@123");
        logger.info("  Customer: rahul.sharma / Password@123 (A/C: 38291048291)");
        logger.info("  Customer: priya.patel / Password@123  (A/C: 38291048292)");
        logger.info("==========================================================");
    }
}
