package org.n3gd0r.crm.gym.adapters.ports.in.message;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class RabbitMQConfig {
    @Bean
    MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    TopicExchange requestsExchange(@Value("${gym.crm.messaging.exchanges.security}") String securityExchange) {
        return ExchangeBuilder.topicExchange(securityExchange).durable(true).build();
    }

    @Bean
    Queue matchQueue(@Value("${gym.crm.messaging.queues.match}") String queue) {
        return QueueBuilder.durable(queue).build();
    }

    @Bean
    Queue changeQueue(@Value("${gym.crm.messaging.queues.change}") String queue) {
        return QueueBuilder.durable(queue).build();
    }

    @Bean
    Binding matchBinding(Queue matchQueue, TopicExchange requestsExchange, @Value("${gym.crm.messaging.routing-keys.user-match}") String routingKey) {
        return BindingBuilder.bind(matchQueue).to(requestsExchange).with(routingKey);
    }

    @Bean
    Binding changeBinding(Queue changeQueue, TopicExchange requestsExchange, @Value("${gym.crm.messaging.routing-keys.user-change}") String routingKey) {
        return BindingBuilder.bind(changeQueue).to(requestsExchange).with(routingKey);
    }
}
