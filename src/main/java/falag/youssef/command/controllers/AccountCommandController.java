package falag.youssef.command.controllers;

import falag.youssef.command.commands.*;
import falag.youssef.domain.AccountStatus;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/commands/accounts")
@Tag(name = "Commandes")
public class AccountCommandController {
    public record OpenAccount(BigDecimal initialBalance, String currency) {}
    public record Transfer(BigDecimal amount) {}
    public record ChangeStatus(AccountStatus status) {}
    public record CreatedAccount(UUID accountId) {}

    private final CommandGateway commands;

    public AccountCommandController(CommandGateway commands) {
        this.commands = commands;
    }

    @PostMapping
    public ResponseEntity<CreatedAccount> open(@RequestBody OpenAccount request) {
        UUID id = UUID.randomUUID();
        commands.sendAndWait(new AddAccountCommand(id, request.initialBalance(), request.currency()));
        return ResponseEntity.created(URI.create("/query/account/" + id + "/statement"))
                .body(new CreatedAccount(id));
    }

    @PostMapping("/{id}/credit")
    public ResponseEntity<Void> credit(@PathVariable UUID id, @RequestBody Transfer request) {
        commands.sendAndWait(new CreditAccountCommand(id, request.amount()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/debit")
    public ResponseEntity<Void> debit(@PathVariable UUID id, @RequestBody Transfer request) {
        commands.sendAndWait(new DebitAccountCommand(id, request.amount()));
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<Void> changeStatus(@PathVariable UUID id, @RequestBody ChangeStatus request) {
        commands.sendAndWait(new UpdateAccountStatusCommand(id, request.status()));
        return ResponseEntity.noContent().build();
    }
}
