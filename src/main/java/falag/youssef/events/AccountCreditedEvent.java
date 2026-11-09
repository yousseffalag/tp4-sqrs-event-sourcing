package falag.youssef.events;

import java.math.BigDecimal;
import java.util.UUID;

public record AccountCreditedEvent(UUID accountId, BigDecimal amount) {}
