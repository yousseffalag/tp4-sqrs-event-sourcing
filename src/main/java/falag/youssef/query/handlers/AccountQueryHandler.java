package falag.youssef.query.handlers;

import falag.youssef.query.dto.*;
import falag.youssef.query.queries.*;
import falag.youssef.query.repositories.AccountOperationRepository;
import falag.youssef.query.repositories.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class AccountQueryHandler {
    private final AccountRepository accounts;
    private final AccountOperationRepository operations;

    @QueryHandler
    public Boolean handle(WatchAccountQuery query) {
        return accounts.existsById(query.accountId());
    }

    @QueryHandler
    public List<AccountView> handle(GetAllAccountsQuery query) {
        return accounts.findAll(Sort.by("id")).stream().map(AccountView::from).toList();
    }

    @QueryHandler
    public AccountStatement handle(GetAccountStatementQuery query) {
        return accounts.findById(query.accountId()).map(account -> new AccountStatement(AccountView.from(account),
                operations.findByAccountIdOrderBySequenceAsc(account.getId()).stream()
                        .map(OperationView::from).toList())).orElse(null);
    }
}
