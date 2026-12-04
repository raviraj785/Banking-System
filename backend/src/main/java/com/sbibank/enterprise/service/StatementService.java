package com.sbibank.enterprise.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.sbibank.enterprise.dto.StatementDtos;
import com.sbibank.enterprise.exception.ResourceNotFoundException;
import com.sbibank.enterprise.exception.UnauthorizedOperationException;
import com.sbibank.enterprise.model.Account;
import com.sbibank.enterprise.model.Customer;
import com.sbibank.enterprise.model.Transaction;
import com.sbibank.enterprise.model.User;
import com.sbibank.enterprise.repository.AccountRepository;
import com.sbibank.enterprise.repository.CustomerRepository;
import com.sbibank.enterprise.repository.TransactionRepository;
import com.sbibank.enterprise.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class StatementService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm");

    public StatementService(
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public StatementDtos.StatementResponse generateStatement(StatementDtos.StatementRequest request, String username) {
        Account account = accountRepository.findByAccountNumber(request.getAccountNumber())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + request.getAccountNumber()));

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        Customer customer = customerRepository.findByUser(user)
                .orElseThrow(() -> new UnauthorizedOperationException("A customer account is required."));
        if (!account.getCustomer().getId().equals(customer.getId())) {
            throw new UnauthorizedOperationException("Unauthorized to view statement for account: " + request.getAccountNumber());
        }

        LocalDate startDate = request.getStartDate() != null ? request.getStartDate() : LocalDate.now(java.time.ZoneOffset.UTC).minusMonths(1);
        LocalDate endDate = request.getEndDate() != null ? request.getEndDate() : LocalDate.now(java.time.ZoneOffset.UTC);

        LocalDateTime startDateTime = startDate.atStartOfDay();
        if (endDate.isBefore(startDate) || endDate.isAfter(LocalDate.now(java.time.ZoneOffset.UTC)) || endDate.isAfter(startDate.plusYears(1))) {
            throw new com.sbibank.enterprise.exception.BankingException("INVALID_DATES", "Select a past or current period of at most one year.");
        }
        LocalDateTime endDateTime = endDate.plusDays(1).atStartOfDay();

        List<Transaction> txns = transactionRepository.findStatementTransactions(account.getId(), startDateTime, endDateTime);

        StatementDtos.StatementResponse response = new StatementDtos.StatementResponse();
        response.setBankName("ALDER BANKING SIMULATOR");
        response.setBranchName(account.getBranchName());
        response.setIfscCode(account.getIfscCode());
        response.setAccountNumber(account.getAccountNumber());
        response.setAccountType(account.getAccountType().name());
        response.setCustomerName(account.getCustomer().getFirstName() + " " + account.getCustomer().getLastName());
        response.setCustomerCif(account.getCustomer().getCustomerId());
        response.setStartDate(startDate);
        response.setEndDate(endDate);

        BigDecimal totalCredits = BigDecimal.ZERO;
        BigDecimal totalDebits = BigDecimal.ZERO;
        List<StatementDtos.StatementItemDto> items = new ArrayList<>();

        for (Transaction t : txns) {
            boolean isCredit = t.getDestinationAccount() != null && t.getDestinationAccount().getId().equals(account.getId());
            BigDecimal debit = isCredit ? null : t.getAmount();
            BigDecimal credit = isCredit ? t.getAmount() : null;
            BigDecimal runningBal = isCredit ? t.getDestinationBalanceAfter() : t.getSourceBalanceAfter();

            if (credit != null) totalCredits = totalCredits.add(credit);
            if (debit != null) totalDebits = totalDebits.add(debit);

            items.add(new StatementDtos.StatementItemDto(
                    t.getCreatedAt(),
                    t.getTransactionId(),
                    t.getReferenceNumber(),
                    t.getDescription(),
                    debit,
                    credit,
                    runningBal != null ? runningBal : account.getBalance()
            ));
        }

        BigDecimal closing = transactionRepository.findLatestBefore(account.getId(), endDateTime,
                        org.springframework.data.domain.PageRequest.of(0, 1)).stream()
                .findFirst().map(transaction -> transaction.getDestinationAccount() != null
                        && transaction.getDestinationAccount().getId().equals(account.getId())
                        ? transaction.getDestinationBalanceAfter() : transaction.getSourceBalanceAfter())
                .orElse(BigDecimal.ZERO);
        response.setClosingBalance(closing);
        response.setOpeningBalance(closing.subtract(totalCredits).add(totalDebits));
        response.setTotalDebits(totalDebits);
        response.setTotalCredits(totalCredits);
        response.setTransactions(items);

        return response;
    }

    public byte[] generatePdfStatement(StatementDtos.StatementResponse statement) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            // Colors
            Color sbiBlue = new Color(0, 51, 102);
            Color headerBg = new Color(240, 244, 248);

            // Fonts
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, sbiBlue);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.DARK_GRAY);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
            Font tableHeaderFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
            Font tableCellFont = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.BLACK);

            // Header
            Paragraph title = new Paragraph("ALDER BANKING SIMULATOR", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Paragraph subtitle = new Paragraph("SIMULATED ACCOUNT STATEMENT", subtitleFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(15);
            document.add(subtitle);

            // Details Table
            PdfPTable detailsTable = new PdfPTable(2);
            detailsTable.setWidthPercentage(100);
            detailsTable.setSpacingAfter(15);

            detailsTable.addCell(createCell("Customer Name: " + statement.getCustomerName(), boldFont, headerBg));
            detailsTable.addCell(createCell("Account Number: " + statement.getAccountNumber(), boldFont, headerBg));
            detailsTable.addCell(createCell("Customer CIF: " + statement.getCustomerCif(), normalFont, Color.WHITE));
            detailsTable.addCell(createCell("Account Type: " + statement.getAccountType(), normalFont, Color.WHITE));
            detailsTable.addCell(createCell("Branch: " + statement.getBranchName(), normalFont, Color.WHITE));
            detailsTable.addCell(createCell("IFSC Code: " + statement.getIfscCode(), normalFont, Color.WHITE));
            detailsTable.addCell(createCell("Statement Period: " + statement.getStartDate() + " to " + statement.getEndDate(), normalFont, Color.WHITE));
            detailsTable.addCell(createCell("Generated On: " + LocalDateTime.now().format(DATE_FORMATTER), normalFont, Color.WHITE));

            document.add(detailsTable);

            // Summary Table
            PdfPTable summaryTable = new PdfPTable(4);
            summaryTable.setWidthPercentage(100);
            summaryTable.setSpacingAfter(15);

            summaryTable.addCell(createCell("Opening Balance\nRs. " + statement.getOpeningBalance(), boldFont, headerBg));
            summaryTable.addCell(createCell("Total Credits\nRs. " + statement.getTotalCredits(), boldFont, new Color(230, 245, 230)));
            summaryTable.addCell(createCell("Total Debits\nRs. " + statement.getTotalDebits(), boldFont, new Color(255, 235, 235)));
            summaryTable.addCell(createCell("Closing Balance\nRs. " + statement.getClosingBalance(), boldFont, headerBg));

            document.add(summaryTable);

            // Transactions Table
            PdfPTable txnTable = new PdfPTable(6);
            txnTable.setWidthPercentage(100);
            txnTable.setWidths(new float[]{16, 16, 32, 12, 12, 12});

            // Table Headers
            String[] headers = {"Date & Time", "Txn / UTR ID", "Description", "Debit (Rs.)", "Credit (Rs.)", "Balance (Rs.)"};
            for (String h : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(h, tableHeaderFont));
                cell.setBackgroundColor(sbiBlue);
                cell.setPadding(5);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                txnTable.addCell(cell);
            }

            for (StatementDtos.StatementItemDto item : statement.getTransactions()) {
                txnTable.addCell(createTableCell(item.getDate().format(DATE_FORMATTER), tableCellFont, Element.ALIGN_CENTER));
                txnTable.addCell(createTableCell(item.getReferenceNumber() != null ? item.getReferenceNumber() : item.getTransactionId(), tableCellFont, Element.ALIGN_CENTER));
                txnTable.addCell(createTableCell(item.getDescription(), tableCellFont, Element.ALIGN_LEFT));
                txnTable.addCell(createTableCell(item.getDebit() != null ? String.format("%.2f", item.getDebit()) : "-", tableCellFont, Element.ALIGN_RIGHT));
                txnTable.addCell(createTableCell(item.getCredit() != null ? String.format("%.2f", item.getCredit()) : "-", tableCellFont, Element.ALIGN_RIGHT));
                txnTable.addCell(createTableCell(String.format("%.2f", item.getBalance()), tableCellFont, Element.ALIGN_RIGHT));
            }

            document.add(txnTable);

            Paragraph footer = new Paragraph("\nThis is a computer-generated bank statement and requires no physical signature.\nEducational banking simulator. No real bank affiliation or real-money transactions.", normalFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error generating PDF statement: " + e.getMessage(), e);
        }
    }

    public String generateCsvStatement(StatementDtos.StatementResponse statement) {
        StringBuilder sb = new StringBuilder();
        sb.append("ALDER BANKING SIMULATOR - ACCOUNT STATEMENT\n");
        sb.append("Educational banking simulator. No real bank affiliation or real-money transactions.\n");
        sb.append("Account Number:,").append(csvCell(statement.getAccountNumber())).append("\n");
        sb.append("Customer Name:,").append(csvCell(statement.getCustomerName())).append("\n");
        sb.append("CIF:,").append(csvCell(statement.getCustomerCif())).append("\n");
        sb.append("Branch:,").append(csvCell(statement.getBranchName())).append("\n");
        sb.append("IFSC:,").append(csvCell(statement.getIfscCode())).append("\n");
        sb.append("Period:,").append(statement.getStartDate()).append(" to ").append(statement.getEndDate()).append("\n");
        sb.append("Opening Balance:,").append(statement.getOpeningBalance()).append("\n");
        sb.append("Closing Balance:,").append(statement.getClosingBalance()).append("\n\n");

        sb.append("Date,Transaction ID,Reference (UTR),Description,Debit (INR),Credit (INR),Balance (INR)\n");
        for (StatementDtos.StatementItemDto item : statement.getTransactions()) {
            sb.append("\"").append(item.getDate().format(DATE_FORMATTER)).append("\",");
            sb.append("\"").append(item.getTransactionId()).append("\",");
            sb.append("\"").append(item.getReferenceNumber()).append("\",");
            sb.append(csvCell(item.getDescription())).append(",");
            sb.append(item.getDebit() != null ? item.getDebit() : "").append(",");
            sb.append(item.getCredit() != null ? item.getCredit() : "").append(",");
            sb.append(item.getBalance()).append("\n");
        }

        return sb.toString();
    }

    private String csvCell(String value) {
        String text = value == null ? "" : value;
        String trimmed = text.stripLeading();
        if (!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0) {
            text = "'" + text;
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private PdfPCell createCell(String text, Font font, Color bgColor) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bgColor);
        cell.setPadding(6);
        return cell;
    }

    private PdfPCell createTableCell(String text, Font font, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "", font));
        cell.setPadding(4);
        cell.setHorizontalAlignment(alignment);
        return cell;
    }
}
