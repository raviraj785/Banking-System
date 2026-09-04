package com.sbibank.enterprise.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "cards")
public class Card {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(nullable = false, length = 25)
    private String cardNumberMasked; // e.g. 4532 **** **** 9081

    @Column(nullable = false, length = 100)
    private String cardHolderName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CardType cardType = CardType.DEBIT;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CardNetwork cardNetwork = CardNetwork.RUPAY;

    @Column(nullable = false, length = 10)
    private String expiryDate; // MM/YY

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CardStatus status = CardStatus.ACTIVE;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal dailyAtmLimit = new BigDecimal("40000.00");

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal dailyPosLimit = new BigDecimal("75000.00");

    @Column(nullable = false)
    private boolean domesticEnabled = true;

    @Column(nullable = false)
    private boolean internationalEnabled = false;

    @Column(nullable = false)
    private boolean contactlessEnabled = true;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (cardType == null) cardType = CardType.DEBIT;
        if (cardNetwork == null) cardNetwork = CardNetwork.RUPAY;
        if (status == null) status = CardStatus.ACTIVE;
        if (dailyAtmLimit == null) dailyAtmLimit = new BigDecimal("40000.00");
        if (dailyPosLimit == null) dailyPosLimit = new BigDecimal("75000.00");
    }

    public Card() {}

    public Card(Account account, String cardNumberMasked, String cardHolderName, CardType cardType, CardNetwork cardNetwork, String expiryDate) {
        this.account = account;
        this.cardNumberMasked = cardNumberMasked;
        this.cardHolderName = cardHolderName;
        this.cardType = cardType;
        this.cardNetwork = cardNetwork;
        this.expiryDate = expiryDate;
        this.status = CardStatus.ACTIVE;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Account getAccount() { return account; }
    public void setAccount(Account account) { this.account = account; }

    public String getCardNumberMasked() { return cardNumberMasked; }
    public void setCardNumberMasked(String cardNumberMasked) { this.cardNumberMasked = cardNumberMasked; }

    public String getCardHolderName() { return cardHolderName; }
    public void setCardHolderName(String cardHolderName) { this.cardHolderName = cardHolderName; }

    public CardType getCardType() { return cardType; }
    public void setCardType(CardType cardType) { this.cardType = cardType; }

    public CardNetwork getCardNetwork() { return cardNetwork; }
    public void setCardNetwork(CardNetwork cardNetwork) { this.cardNetwork = cardNetwork; }

    public String getExpiryDate() { return expiryDate; }
    public void setExpiryDate(String expiryDate) { this.expiryDate = expiryDate; }

    public CardStatus getStatus() { return status; }
    public void setStatus(CardStatus status) { this.status = status; }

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
