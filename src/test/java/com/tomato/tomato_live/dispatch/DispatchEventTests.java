package com.tomato.tomato_live.dispatch;

import com.tomato.tomato_live.dispatch.event.DispatchEventConsumer;
import com.tomato.tomato_live.dispatch.event.OrderReadyEvent;
import com.tomato.tomato_live.dispatch.service.DispatchEventPublisher;
import com.tomato.tomato_live.dispatch.service.DispatchOfferService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class DispatchEventTests {

    private final DispatchOfferService offers = mock(DispatchOfferService.class);
    private final DispatchEventConsumer consumer = new DispatchEventConsumer(offers);
    private final RabbitTemplate rabbit = mock(RabbitTemplate.class);
    private final DispatchEventPublisher publisher = new DispatchEventPublisher(rabbit);

    @AfterEach
    void clearTransaction() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"NOT_FOUND", "CONFLICT", "BAD_REQUEST", "SERVICE_UNAVAILABLE"})
    void expectedDispatchFailuresAreNotRetried(HttpStatus status) {
        when(offers.createOfferForOrder(1L)).thenThrow(new ResponseStatusException(status));
        assertDoesNotThrow(() -> consumer.handleOrderReady(1L));
    }

    @Test
    void unexpectedFailuresAreRetried() {
        when(offers.createOfferForOrder(1L)).thenThrow(new IllegalStateException("database down"));
        assertThrows(IllegalStateException.class, () -> consumer.handleOrderReady(1L));
    }

    @Test
    void publishesOnlyAfterTheTransactionCommits() {
        TransactionSynchronizationManager.initSynchronization();
        publisher.publishOrderReadyEvent(new OrderReadyEvent(1L));
        verifyNoInteractions(rabbit);

        TransactionSynchronizationManager.getSynchronizations()
                .forEach(TransactionSynchronization::afterCommit);
        verify(rabbit).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    void publishesImmediatelyWithoutATransaction() {
        publisher.publishOrderReadyEvent(new OrderReadyEvent(1L));
        verify(rabbit).convertAndSend(anyString(), anyString(), any(Object.class));
    }
}
