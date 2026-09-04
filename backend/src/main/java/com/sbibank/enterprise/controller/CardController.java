package com.sbibank.enterprise.controller;

import com.sbibank.enterprise.dto.CardDtos;
import com.sbibank.enterprise.service.CardService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/cards")
public class CardController {

    private final CardService cardService;

    public CardController(CardService cardService) {
        this.cardService = cardService;
    }

    @GetMapping("/my-cards")
    public ResponseEntity<List<CardDtos.CardDto>> getMyCards(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(cardService.getMyCards(userDetails.getUsername()));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<CardDtos.CardDto> toggleStatus(
            @PathVariable Long id,
            @RequestBody(required = false) CardDtos.ToggleCardStatusRequest request,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest httpRequest) {
        if (request == null) request = new CardDtos.ToggleCardStatusRequest();
        return ResponseEntity.ok(cardService.toggleCardStatus(id, request, userDetails.getUsername(), httpRequest.getRemoteAddr()));
    }

    @PatchMapping("/{id}/limits")
    public ResponseEntity<CardDtos.CardDto> updateLimits(
            @PathVariable Long id,
            @RequestBody CardDtos.UpdateCardLimitsRequest request,
            @AuthenticationPrincipal UserDetails userDetails,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(cardService.updateCardLimits(id, request, userDetails.getUsername(), httpRequest.getRemoteAddr()));
    }
}
