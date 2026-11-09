package falag.youssef.events;

import falag.youssef.domain.AccountStatus;
import java.util.UUID;

public record AccountStatusUpdatedEvent(UUID accountId, AccountStatus status) {}
