package com.sbibank.enterprise.controller;

import com.sbibank.enterprise.dto.BeneficiaryDtos;
import com.sbibank.enterprise.service.BeneficiaryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/beneficiaries")
public class BeneficiaryController {

    private final BeneficiaryService beneficiaryService;

    public BeneficiaryController(BeneficiaryService beneficiaryService) {
        this.beneficiaryService = beneficiaryService;
    }

    @GetMapping
    public ResponseEntity<List<BeneficiaryDtos.BeneficiaryDto>> getMyBeneficiaries(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(beneficiaryService.getMyBeneficiaries(userDetails.getUsername()));
    }

    @PostMapping
    public ResponseEntity<BeneficiaryDtos.BeneficiaryDto> addBeneficiary(
            @Valid @RequestBody BeneficiaryDtos.CreateBeneficiaryRequest request,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest httpRequest) {
        return new ResponseEntity<>(
                beneficiaryService.addBeneficiary(request, userDetails.getUsername(), httpRequest.getRemoteAddr()),
                HttpStatus.CREATED
        );
    }

    @PatchMapping("/{id}/toggle")
    public ResponseEntity<BeneficiaryDtos.BeneficiaryDto> toggleStatus(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(beneficiaryService.toggleStatus(id, userDetails.getUsername(), httpRequest.getRemoteAddr()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteBeneficiary(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest httpRequest) {
        beneficiaryService.deleteBeneficiary(id, userDetails.getUsername(), httpRequest.getRemoteAddr());
        return ResponseEntity.ok(Map.of("message", "Beneficiary removed successfully."));
    }
}
