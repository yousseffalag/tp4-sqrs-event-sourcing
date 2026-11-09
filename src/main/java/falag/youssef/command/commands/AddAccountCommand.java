package falag.youssef.command.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;
import java.math.BigDecimal;
import java.util.UUID;

public record AddAccountCommand(@TargetAggregateIdentifier UUID accountId, BigDecimal initialBalance, String currency) {}
