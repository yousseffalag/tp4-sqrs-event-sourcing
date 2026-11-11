package falag.youssef.query.controllers;

import falag.youssef.query.dto.OperationView;
import falag.youssef.query.queries.WatchAccountQuery;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.axonframework.queryhandling.SubscriptionQueryResult;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Tag(name = "Consultation")
public class AccountStreamController {
    private final QueryGateway queries;

    @GetMapping(value = "/query/account/watch/{accountId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<OperationView>> watch(@PathVariable UUID accountId) {
        return Flux.using(
                () -> queries.subscriptionQuery(new WatchAccountQuery(accountId),
                        ResponseTypes.instanceOf(Boolean.class), ResponseTypes.instanceOf(OperationView.class)),
                subscription -> subscription.initialResult().flatMapMany(exists -> {
                    if (!exists) {
                        return Flux.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown account"));
                    }
                    var updates = subscription.updates().map(operation -> ServerSentEvent.builder(operation)
                            .event("operation").id(operation.eventId()).build());
                    var keepAlive = Flux.interval(Duration.ofSeconds(15)).map(tick -> comment("heartbeat"));
                    return updates.mergeWith(keepAlive).startWith(comment("connected"));
                }), SubscriptionQueryResult::close);
    }

    private ServerSentEvent<OperationView> comment(String text) {
        return ServerSentEvent.<OperationView>builder().comment(text).build();
    }
}
