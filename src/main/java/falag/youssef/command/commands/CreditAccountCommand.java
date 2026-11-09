package falag.youssef.command.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;
import java.math.BigDecimal;
import java.util.UUID;

public record CreditAccountCommand(@TargetAggregateIdentifier UUID accountId, BigDecimal amount) {}
