package falag.youssef.command.commands;

import falag.youssef.domain.AccountStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import java.util.UUID;

public record UpdateAccountStatusCommand(@TargetAggregateIdentifier UUID accountId, AccountStatus status) {}
