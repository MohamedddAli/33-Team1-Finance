package com.team33.financetracker.user.messaging;

import com.team33.financetracker.user.config.RabbitMQConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class TransactionEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(TransactionEventConsumer.class);

    @RabbitListener(queues = RabbitMQConfig.TRANSACTION_USER_QUEUE, ackMode = "AUTO")
    public void handleTransactionEvent(Map<String, Object> event) {
        log.info("Received transaction event: {}", event);
        
        try {
            // Process the event
            // The actual logic would go here, e.g., updating user-related data
            // based on transaction completion or voiding.
            
        } catch (Exception e) {
            log.error("Error processing transaction event: {}", event, e);
            // Re-throwing will cause the message to be sent to DLQ if max attempts reached 
            // or if configured to not requeue on failure.
            throw e; 
        }
    }
}
