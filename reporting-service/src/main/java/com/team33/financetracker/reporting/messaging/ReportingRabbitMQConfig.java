package com.team33.financetracker.reporting.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ReportingRabbitMQConfig {

    public static final String REPORTING_EVENTS_EXCHANGE = "reporting.events.exchange";
    public static final String REPORTING_EVENTS_QUEUE = "reporting.events.queue";

    public static final String REPORT_GENERATED_ROUTING_KEY = "report.generated";
    public static final String REPORT_REGENERATED_ROUTING_KEY = "report.regenerated";
    public static final String REPORT_REGENERATION_DENIED_ROUTING_KEY = "report.regeneration.denied";

    @Bean
    public TopicExchange reportingEventsExchange() {
        return new TopicExchange(REPORTING_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public Queue reportingEventsQueue() {
        return new Queue(REPORTING_EVENTS_QUEUE, true);
    }

    @Bean
    public Binding reportingEventsBinding(Queue reportingEventsQueue, TopicExchange reportingEventsExchange) {
        return BindingBuilder
                .bind(reportingEventsQueue)
                .to(reportingEventsExchange)
                .with("report.#");
    }
}