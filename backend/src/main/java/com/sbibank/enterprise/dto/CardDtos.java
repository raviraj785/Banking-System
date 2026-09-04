package com.sbibank.enterprise.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CardDtos {

    public static class CardDto {
        private Long id;
        private String accountNumber;
        private String cardNumberMasked;
        private String cardHolderName;
        private String cardType;
        private String cardNetwork;
        private String expiryDate;
        private String status;
        private BigDecimal dailyAtmLimit;
        private BigDecimal dailyPosLimit;
        private boolean domesticEnabled;
        private boolean internationalEnabled;
        private boolean contactlessEnabled;
        private LocalDateTime createdAt;

        public CardDto() {}

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String getAccountNumber() { return accountNumber; }
        public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

        public String getCardNumberMasked() { return cardNumberMasked; }
        public void setCardNumberMasked(String cardNumberMasked) { this.cardNumberMasked = cardNumberMasked; }

        public String getCardHolderName() { return cardHolderName; }
        public void setCardHolderName(String cardHolderName) { this.cardHolderName = cardHolderName; }

        public String getCardType() { return cardType; }
        public void setCardType(String cardType) { this.cardType = cardType; }

        public String getCardNetwork() { return cardNetwork; }
        public void setCardNetwork(String cardNetwork) { this.cardNetwork = cardNetwork; }

        public String getExpiryDate() { return expiryDate; }
        public void setExpiryDate(String expiryDate) { this.expiryDate = expiryDate; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public BigDecimal getDailyAtmLimit() { return dailyAtmLimit; }
        public void setDailyAtmLimit(BigDecimal dailyAtmLimit) { this.dailyAtmLimit = dailyAtmLimit; }

        public BigDecimal getDailyPosLimit() { return dailyPosLimit; }
        public void setDailyPosLimit(BigDecimal dailyPosLimit) { this.dailyPosLimit = dailyPosLimit; }

        public boolean isDomesticEnabled() { return domesticEnabled; }
        public void setDomesticEnabled(boolean domesticEnabled) { this.domesticEnabled = domesticEnabled; }

        public boolean isInternationalEnabled() { return internationalEnabled; }
        public void setInternationalEnabled(boolean internationalEnabled) { this.internationalEnabled = internationalEnabled; }

        public boolean isContactlessEnabled() { return contactlessEnabled; }
        public void setContactlessEnabled(boolean contactlessEnabled) { this.contactlessEnabled = contactlessEnabled; }

        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class UpdateCardLimitsRequest {
        private BigDecimal dailyAtmLimit;
        private BigDecimal dailyPosLimit;
        private Boolean domesticEnabled;
        private Boolean internationalEnabled;
        private Boolean contactlessEnabled;

        public UpdateCardLimitsRequest() {}

        public BigDecimal getDailyAtmLimit() { return dailyAtmLimit; }
        public void setDailyAtmLimit(BigDecimal dailyAtmLimit) { this.dailyAtmLimit = dailyAtmLimit; }

        public BigDecimal getDailyPosLimit() { return dailyPosLimit; }
        public void setDailyPosLimit(BigDecimal dailyPosLimit) { this.dailyPosLimit = dailyPosLimit; }

        public Boolean getDomesticEnabled() { return domesticEnabled; }
        public void setDomesticEnabled(Boolean domesticEnabled) { this.domesticEnabled = domesticEnabled; }

        public Boolean getInternationalEnabled() { return internationalEnabled; }
        public void setInternationalEnabled(Boolean internationalEnabled) { this.internationalEnabled = internationalEnabled; }

        public Boolean getContactlessEnabled() { return contactlessEnabled; }
        public void setContactlessEnabled(Boolean contactlessEnabled) { this.contactlessEnabled = contactlessEnabled; }
    }

    public static class ToggleCardStatusRequest {
        private String status; // ACTIVE, BLOCKED

        public ToggleCardStatusRequest() {}
        public ToggleCardStatusRequest(String status) { this.status = status; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }
}
