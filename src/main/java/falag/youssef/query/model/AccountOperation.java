package falag.youssef.query.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "account_operations", uniqueConstraints =
        @UniqueConstraint(columnNames = {"account_id", "event_sequence"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AccountOperation {
    @Id
    private String eventId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id")
    private Account account;

    @Column(name = "event_sequence", nullable = false)
    private long sequence;

    @Column(nullable = false)
    private Instant occurredAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OperationType type;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceAfter;

    public AccountOperation(String eventId, Account account, long sequence, Instant occurredAt,
                            OperationType type, BigDecimal amount) {
        this.eventId = eventId;
        this.account = account;
        this.sequence = sequence;
        this.occurredAt = occurredAt;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = account.getBalance();
    }
}
