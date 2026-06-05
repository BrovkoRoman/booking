package com.brovko.booking.consumer;

import com.brovko.booking.config.RabbitMQConfig;
import com.brovko.booking.event.BookingEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class BookingEventConsumer {
    private static final Logger logger = LoggerFactory.getLogger(BookingEventConsumer.class);

    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void consumeBookingEvent(BookingEvent event) {
        logger.info("Получено событие бронирования: {}", event);
    }
}
