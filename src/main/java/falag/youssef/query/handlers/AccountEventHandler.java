package falag.youssef.query.handlers;

import falag.youssef.domain.AccountStatus;
import falag.youssef.events.*;
import falag.youssef.query.dto.OperationView;
import falag.youssef.query.queries.WatchAccountQuery;
import falag.youssef.query.model.Account;
import falag.youssef.query.model.AccountOperation;
import falag.youssef.query.model.OperationType;
import falag.youssef.query.repositories.AccountOperationRepository;
import falag.youssef.query.repositories.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.DomainEventMessage;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.ReplayToken;
import org.axonframework.queryhandling.QueryUpdateEmitter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Component
@ProcessingGroup("account-projection")
@RequiredArgsConstructor
@Transactional
public class AccountEventHandler {
    private final AccountRepository accounts;
    private final AccountOperationRepository operations;
    private final QueryUpdateEmitter updates;

    @EventHandler
    public void on(AccountCreatedEvent event) {
        accounts.save(new Account(event.accountId(), event.currency(), event.initialBalance()));
    }

    @EventHandler
    public void on(AccountActivatedEvent event) {
        accounts.getReferenceById(event.accountId()).changeStatus(AccountStatus.ACTIVATED);
    }

    @EventHandler
    public void on(AccountStatusUpdatedEvent event) {
        accounts.getReferenceById(event.accountId()).changeStatus(event.status());
    }

    @EventHandler
    public void on(AccountCreditedEvent event, DomainEventMessage<?> message) {
        record(event.accountId(), event.amount(), OperationType.CREDIT, message);
    }

    @EventHandler
    public void on(AccountDebitedEvent event, DomainEventMessage<?> message) {
        record(event.accountId(), event.amount(), OperationType.DEBIT, message);
    }

    private void record(UUID id, BigDecimal amount, OperationType type, DomainEventMessage<?> message) {
        Account account = accounts.getReferenceById(id);
        account.post(type == OperationType.CREDIT ? amount : amount.negate());
        AccountOperation operation = new AccountOperation(message.getIdentifier(), account,
                message.getSequenceNumber(), message.getTimestamp(), type, amount);
        operations.save(operation);
        if (!ReplayToken.isReplay(message)) {
            updates.emit(WatchAccountQuery.class, query -> id.equals(query.accountId()), OperationView.from(operation));
        }
    }
}
