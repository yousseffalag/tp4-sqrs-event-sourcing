package falag.youssef.query.handlers;

import org.axonframework.config.EventProcessingConfigurer;
import org.axonframework.eventhandling.PropagatingErrorHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProjectionConfiguration {
    @Autowired
    void retryFailedEvents(EventProcessingConfigurer processors) {
        processors.registerListenerInvocationErrorHandler("account-projection",
                configuration -> PropagatingErrorHandler.instance());
    }
}
