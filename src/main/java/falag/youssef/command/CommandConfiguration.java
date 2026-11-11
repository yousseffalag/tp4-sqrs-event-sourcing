package falag.youssef.command;

import org.axonframework.commandhandling.CommandBus;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CommandConfiguration {
    @Autowired
    void preserveMissingAccountError(CommandBus commandBus) {
        commandBus.registerHandlerInterceptor((unit, chain) -> {
            try {
                return chain.proceed();
            } catch (AggregateNotFoundException missing) {
                // Axon transports structured details across the remote command bus.
                throw new CommandExecutionException("ACCOUNT_NOT_FOUND", missing, "ACCOUNT_NOT_FOUND");
            }
        });
    }
}
