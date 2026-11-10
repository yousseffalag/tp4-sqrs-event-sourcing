package falag.youssef.query.controllers;

import falag.youssef.query.dto.AccountStatement;
import falag.youssef.query.dto.AccountView;
import falag.youssef.query.queries.GetAccountStatementQuery;
import falag.youssef.query.queries.GetAllAccountsQuery;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/query")
@RequiredArgsConstructor
@Tag(name = "Consultation")
public class AccountQueryController {
    private final QueryGateway queries;

    @GetMapping("/accounts")
    public CompletableFuture<List<AccountView>> accounts() {
        return queries.query(new GetAllAccountsQuery(), ResponseTypes.multipleInstancesOf(AccountView.class));
    }

    @GetMapping("/account/{id}/statement")
    public CompletableFuture<ResponseEntity<AccountStatement>> statement(@PathVariable UUID id) {
        return queries.query(new GetAccountStatementQuery(id), AccountStatement.class)
                .thenApply(ResponseEntity::ofNullable);
    }
}
