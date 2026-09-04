package com.sbibank.enterprise.service;

import com.sbibank.enterprise.dto.BeneficiaryDtos;
import com.sbibank.enterprise.exception.BankingException;
import com.sbibank.enterprise.exception.ResourceNotFoundException;
import com.sbibank.enterprise.model.Beneficiary;
import com.sbibank.enterprise.model.Customer;
import com.sbibank.enterprise.model.User;
import com.sbibank.enterprise.repository.BeneficiaryRepository;
import com.sbibank.enterprise.repository.CustomerRepository;
import com.sbibank.enterprise.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class BeneficiaryService {

    private final BeneficiaryRepository beneficiaryRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public BeneficiaryService(
            BeneficiaryRepository beneficiaryRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository,
            AuditService auditService) {
        this.beneficiaryRepository = beneficiaryRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<BeneficiaryDtos.BeneficiaryDto> getMyBeneficiaries(String username) {
        Customer customer = getCustomer(username);
        return beneficiaryRepository.findByCustomer(customer).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public BeneficiaryDtos.BeneficiaryDto addBeneficiary(BeneficiaryDtos.CreateBeneficiaryRequest request, String username, String ipAddress) {
        Customer customer = getCustomer(username);

        if (!request.getAccountNumber().equals(request.getConfirmAccountNumber())) {
            throw new BankingException("ACCOUNT_MISMATCH", "Account numbers do not match.");
        }

        if (beneficiaryRepository.existsByCustomerAndAccountNumber(customer, request.getAccountNumber())) {
            throw new BankingException("DUPLICATE_BENEFICIARY", "A beneficiary with this account number already exists in your records.");
        }

        Beneficiary beneficiary = new Beneficiary(
                customer,
                request.getBeneficiaryName(),
                request.getAccountNumber(),
                request.getIfscCode().toUpperCase(),
                request.getBankName(),
                request.getNickname(),
                request.getTransferLimit()
        );

        beneficiary = beneficiaryRepository.save(beneficiary);

        auditService.log(username, "ADD_BENEFICIARY", "Added beneficiary: " + request.getBeneficiaryName() + " (" + request.getAccountNumber() + ")", ipAddress, "SUCCESS");

        return mapToDto(beneficiary);
    }

    @Transactional
    public BeneficiaryDtos.BeneficiaryDto toggleStatus(Long id, String username, String ipAddress) {
        Customer customer = getCustomer(username);
        Beneficiary beneficiary = beneficiaryRepository.findByIdAndCustomer(id, customer)
                .orElseThrow(() -> new ResourceNotFoundException("Beneficiary not found with ID: " + id));

        beneficiary.setActive(!beneficiary.isActive());
        beneficiaryRepository.save(beneficiary);

        auditService.log(username, "TOGGLE_BENEFICIARY", "Updated status of beneficiary " + id + " to " + beneficiary.isActive(), ipAddress, "SUCCESS");

        return mapToDto(beneficiary);
    }

    @Transactional
    public void deleteBeneficiary(Long id, String username, String ipAddress) {
        Customer customer = getCustomer(username);
        Beneficiary beneficiary = beneficiaryRepository.findByIdAndCustomer(id, customer)
                .orElseThrow(() -> new ResourceNotFoundException("Beneficiary not found with ID: " + id));

        beneficiaryRepository.delete(beneficiary);

        auditService.log(username, "DELETE_BENEFICIARY", "Deleted beneficiary ID: " + id, ipAddress, "SUCCESS");
    }

    private Customer getCustomer(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        return customerRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Customer profile not found for: " + username));
    }

    private BeneficiaryDtos.BeneficiaryDto mapToDto(Beneficiary b) {
        BeneficiaryDtos.BeneficiaryDto dto = new BeneficiaryDtos.BeneficiaryDto();
        dto.setId(b.getId());
        dto.setBeneficiaryName(b.getBeneficiaryName());
        dto.setAccountNumber(b.getAccountNumber());
        dto.setIfscCode(b.getIfscCode());
        dto.setBankName(b.getBankName());
        dto.setNickname(b.getNickname());
        dto.setTransferLimit(b.getTransferLimit());
        dto.setActive(b.isActive());
        dto.setCreatedAt(b.getCreatedAt());
        return dto;
    }
}
