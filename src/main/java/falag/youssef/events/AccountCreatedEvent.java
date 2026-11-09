package falag.youssef.events;

import java.math.BigDecimal;
import java.util.UUID;

public record AccountCreatedEvent(UUID accountId, BigDecimal initialBalance, String currency) {}
