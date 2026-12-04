package com.sbibank.enterprise.controller;

import com.sbibank.enterprise.dto.BillDtos;
import com.sbibank.enterprise.model.BillCategory;
import com.sbibank.enterprise.service.BillPaymentService;
import com.sbibank.enterprise.service.FinancialRequests;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/bills")
public class BillPaymentController {

    private final BillPaymentService billPaymentService;

    private final FinancialRequests financialRequests;
    public BillPaymentController(FinancialRequests financialRequests, BillPaymentService billPaymentService) {
        this.financialRequests = financialRequests;
        this.billPaymentService = billPaymentService;
    }

    @PostMapping("/pay")
    public ResponseEntity<BillDtos.BillPaymentDto> payBill(
            @RequestHeader(value = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody BillDtos.BillPaymentRequest request,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest httpRequest) {
        return new ResponseEntity<>(
                financialRequests.execute(userDetails.getUsername(), "bill", key, request, BillDtos.BillPaymentDto.class,
                () -> billPaymentService.payBill(request, userDetails.getUsername(), httpRequest.getRemoteAddr())),
                HttpStatus.CREATED
        );
    }

    @GetMapping("/my-history")
    public ResponseEntity<List<BillDtos.BillPaymentDto>> getMyBillPayments(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(billPaymentService.getMyBillPayments(userDetails.getUsername()));
    }

    @GetMapping("/categories")
    public ResponseEntity<List<String>> getCategories() {
        List<String> categories = Arrays.stream(BillCategory.values())
                .map(Enum::name)
                .collect(Collectors.toList());
        return ResponseEntity.ok(categories);
    }
}
