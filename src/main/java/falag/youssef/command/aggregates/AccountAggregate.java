package falag.youssef.command.aggregates;

import falag.youssef.command.commands.*;
import falag.youssef.domain.AccountStatus;
import falag.youssef.events.*;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

@Aggregate
public class AccountAggregate {
    private static final BigDecimal MAX_BALANCE = new BigDecimal("99999999999999999.99");

    @AggregateIdentifier
    private UUID accountId;
    private BigDecimal balance;
    private AccountStatus status;

    protected AccountAggregate() {
        // Axon reconstructs this instance by replaying the account's events.
    }

    @CommandHandler
    public AccountAggregate(AddAccountCommand command) {
        requireAmount(command.initialBalance());
        if (command.currency() == null || !Currency.getAvailableCurrencies().stream()
                .anyMatch(currency -> currency.getCurrencyCode().equals(command.currency()))) {
            throw rejected("INVALID_CURRENCY");
        }
        apply(new AccountCreatedEvent(command.accountId(), command.initialBalance(), command.currency()));
        apply(new AccountActivatedEvent(command.accountId()));
    }

    @CommandHandler
    public void handle(CreditAccountCommand command) {
        requireActive();
        requireAmount(command.amount());
        if (balance.add(command.amount()).compareTo(MAX_BALANCE) > 0) {
            throw rejected("BALANCE_LIMIT");
        }
        apply(new AccountCreditedEvent(accountId, command.amount()));
    }

    @CommandHandler
    public void handle(DebitAccountCommand command) {
        requireActive();
        requireAmount(command.amount());
        if (command.amount().compareTo(balance) > 0) {
            throw rejected("INSUFFICIENT_FUNDS");
        }
        apply(new AccountDebitedEvent(accountId, command.amount()));
    }

    @CommandHandler
    public void handle(UpdateAccountStatusCommand command) {
        if (command.status() == null || command.status() == AccountStatus.CREATED) {
            throw rejected("INVALID_STATUS");
        }
        if (command.status() != status) {
            apply(new AccountStatusUpdatedEvent(accountId, command.status()));
        }
    }

    private static void requireAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2
                || amount.compareTo(MAX_BALANCE) > 0) {
            throw rejected("INVALID_AMOUNT");
        }
    }

    private void requireActive() {
        if (status != AccountStatus.ACTIVATED) {
            throw rejected("ACCOUNT_SUSPENDED");
        }
    }

    private static CommandExecutionException rejected(String code) {
        return new CommandExecutionException(code, null, code);
    }

    @EventSourcingHandler
    public void on(AccountCreatedEvent event) {
        accountId = event.accountId();
        balance = event.initialBalance();
        status = AccountStatus.CREATED;
    }

    @EventSourcingHandler
    public void on(AccountActivatedEvent event) {
        status = AccountStatus.ACTIVATED;
    }

    @EventSourcingHandler
    public void on(AccountCreditedEvent event) {
        balance = balance.add(event.amount());
    }

    @EventSourcingHandler
    public void on(AccountDebitedEvent event) {
        balance = balance.subtract(event.amount());
    }

    @EventSourcingHandler
    public void on(AccountStatusUpdatedEvent event) {
        status = event.status();
    }
}
