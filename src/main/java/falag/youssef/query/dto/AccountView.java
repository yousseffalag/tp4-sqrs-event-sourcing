package falag.youssef.query.dto;

import falag.youssef.domain.AccountStatus;
import falag.youssef.query.model.Account;
import java.math.BigDecimal;
import java.util.UUID;

public record AccountView(UUID id, String currency, BigDecimal balance, AccountStatus status) {
    public static AccountView from(Account account) {
        return new AccountView(account.getId(), account.getCurrency(), account.getBalance(), account.getStatus());
    }
}
