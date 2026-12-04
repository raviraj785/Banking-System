package com.sbibank.enterprise.controller;

import com.sbibank.enterprise.dto.StatementDtos;
import com.sbibank.enterprise.service.StatementService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/statements")
public class StatementController {

    private final StatementService statementService;

    public StatementController(StatementService statementService) {
        this.statementService = statementService;
    }

    @PostMapping("/generate")
    public ResponseEntity<StatementDtos.StatementResponse> generateStatement(
            @RequestBody StatementDtos.StatementRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(statementService.generateStatement(request, userDetails.getUsername()));
    }

    @PostMapping("/download/pdf")
    public ResponseEntity<byte[]> downloadPdfStatement(
            @RequestBody StatementDtos.StatementRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        StatementDtos.StatementResponse statement = statementService.generateStatement(request, userDetails.getUsername());
        byte[] pdfBytes = statementService.generatePdfStatement(statement);

        String filename = "Alder_Simulation_Statement_" + statement.getAccountNumber() + ".pdf";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @PostMapping("/download/csv")
    public ResponseEntity<String> downloadCsvStatement(
            @RequestBody StatementDtos.StatementRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        StatementDtos.StatementResponse statement = statementService.generateStatement(request, userDetails.getUsername());
        String csvContent = statementService.generateCsvStatement(statement);

        String filename = "Alder_Simulation_Statement_" + statement.getAccountNumber() + ".csv";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .header(HttpHeaders.CONTENT_TYPE, "text/csv; charset=UTF-8")
                .body(csvContent);
    }
}
