package falag.youssef.query.dto;

import falag.youssef.query.model.AccountOperation;
import falag.youssef.query.model.OperationType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OperationView(String eventId, UUID accountId, long sequence, Instant occurredAt,
                            OperationType type, BigDecimal amount, BigDecimal balanceAfter) {
    public static OperationView from(AccountOperation entry) {
        return new OperationView(entry.getEventId(), entry.getAccount().getId(), entry.getSequence(),
                entry.getOccurredAt(), entry.getType(), entry.getAmount(), entry.getBalanceAfter());
    }
}
