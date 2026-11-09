package falag.youssef.events;

import java.math.BigDecimal;
import java.util.UUID;

public record AccountDebitedEvent(UUID accountId, BigDecimal amount) {}
