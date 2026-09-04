package com.sbibank.enterprise.service;

import com.sbibank.enterprise.dto.CardDtos;
import com.sbibank.enterprise.exception.ResourceNotFoundException;
import com.sbibank.enterprise.exception.UnauthorizedOperationException;
import com.sbibank.enterprise.model.*;
import com.sbibank.enterprise.repository.CardRepository;
import com.sbibank.enterprise.repository.CustomerRepository;
import com.sbibank.enterprise.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class CardService {

    private final CardRepository cardRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public CardService(
            CardRepository cardRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository,
            AuditService auditService,
            NotificationService notificationService) {
        this.cardRepository = cardRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<CardDtos.CardDto> getMyCards(String username) {
        Customer customer = getCustomer(username);
        return cardRepository.findByCustomerId(customer.getId()).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public CardDtos.CardDto toggleCardStatus(Long cardId, CardDtos.ToggleCardStatusRequest request, String username, String ipAddress) {
        Customer customer = getCustomer(username);
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found: " + cardId));

        if (!card.getAccount().getCustomer().getId().equals(customer.getId())) {
            throw new UnauthorizedOperationException("Unauthorized: You do not own this card.");
        }

        CardStatus newStatus = CardStatus.ACTIVE;
        if (request.getStatus() != null) {
            newStatus = CardStatus.valueOf(request.getStatus().toUpperCase());
        } else {
            newStatus = card.getStatus() == CardStatus.ACTIVE ? CardStatus.BLOCKED : CardStatus.ACTIVE;
        }

        card.setStatus(newStatus);
        card = cardRepository.save(card);

        auditService.log(username, "CARD_STATUS_UPDATE", "Card " + card.getCardNumberMasked() + " status updated to " + newStatus, ipAddress, "SUCCESS");
        notificationService.createNotification(customer.getUser(), "Card Status Changed",
                "Your card " + card.getCardNumberMasked() + " is now " + newStatus, NotificationType.SECURITY);

        return mapToDto(card);
    }

    @Transactional
    public CardDtos.CardDto updateCardLimits(Long cardId, CardDtos.UpdateCardLimitsRequest request, String username, String ipAddress) {
        Customer customer = getCustomer(username);
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found: " + cardId));

        if (!card.getAccount().getCustomer().getId().equals(customer.getId())) {
            throw new UnauthorizedOperationException("Unauthorized: You do not own this card.");
        }

        if (request.getDailyAtmLimit() != null) card.setDailyAtmLimit(request.getDailyAtmLimit());
        if (request.getDailyPosLimit() != null) card.setDailyPosLimit(request.getDailyPosLimit());
        if (request.getDomesticEnabled() != null) card.setDomesticEnabled(request.getDomesticEnabled());
        if (request.getInternationalEnabled() != null) card.setInternationalEnabled(request.getInternationalEnabled());
        if (request.getContactlessEnabled() != null) card.setContactlessEnabled(request.getContactlessEnabled());

        card = cardRepository.save(card);

        auditService.log(username, "CARD_LIMITS_UPDATE", "Updated controls/limits for card " + card.getCardNumberMasked(), ipAddress, "SUCCESS");

        return mapToDto(card);
    }

    private Customer getCustomer(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        return customerRepository.findByUser(user)
                .orElseThrow(() -> new UnauthorizedOperationException("Customer profile not found"));
    }

    private CardDtos.CardDto mapToDto(Card c) {
        CardDtos.CardDto dto = new CardDtos.CardDto();
        dto.setId(c.getId());
        dto.setAccountNumber(c.getAccount().getAccountNumber());
        dto.setCardNumberMasked(c.getCardNumberMasked());
        dto.setCardHolderName(c.getCardHolderName());
        dto.setCardType(c.getCardType().name());
        dto.setCardNetwork(c.getCardNetwork().name());
        dto.setExpiryDate(c.getExpiryDate());
        dto.setStatus(c.getStatus().name());
        dto.setDailyAtmLimit(c.getDailyAtmLimit());
        dto.setDailyPosLimit(c.getDailyPosLimit());
        dto.setDomesticEnabled(c.isDomesticEnabled());
        dto.setInternationalEnabled(c.isInternationalEnabled());
        dto.setContactlessEnabled(c.isContactlessEnabled());
        dto.setCreatedAt(c.getCreatedAt());
        return dto;
    }
}
