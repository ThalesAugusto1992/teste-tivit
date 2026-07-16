package com.tivit.votacao.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Bean
    public TopicExchange votacaoExchange(MensageriaProperties properties) {
        return new TopicExchange(properties.exchange(), true, false);
    }

    @Bean
    public Queue votacaoResultadoQueue(MensageriaProperties properties) {
        return new Queue(properties.queue(), true);
    }

    @Bean
    public Binding votacaoResultadoBinding(Queue votacaoResultadoQueue, TopicExchange votacaoExchange, MensageriaProperties properties) {
        return BindingBuilder.bind(votacaoResultadoQueue).to(votacaoExchange).with(properties.routingKey());
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
