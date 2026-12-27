package com.tomato.tomato_live.dispatch.service;

import com.tomato.tomato_live.dispatch.entity.DispatchOffer;
import com.tomato.tomato_live.dispatch.entity.DispatchOfferStatus;
import com.tomato.tomato_live.dispatch.repository.DispatchOfferRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DispatchOfferExpiryScheduler {

    private final DispatchOfferRepository dispatchOfferRepository;
    private final DispatchOfferService dispatchOfferService;

    public DispatchOfferExpiryScheduler(
            DispatchOfferRepository dispatchOfferRepository,
            DispatchOfferService dispatchOfferService) {
        this.dispatchOfferRepository = dispatchOfferRepository;
        this.dispatchOfferService = dispatchOfferService;
    }

    @Scheduled(fixedDelay = 5000)
    public void processExpiredOffers() {

        List<DispatchOffer> expiredOffers =
                dispatchOfferRepository.findByStatusAndExpiresAtLessThanEqual(
                        DispatchOfferStatus.PENDING,
                        LocalDateTime.now()
                );

        for (DispatchOffer offer : expiredOffers) {

            if (offer.getStatus() != DispatchOfferStatus.PENDING) {
                continue;
            }

            Long orderId = offer.getOrder().getId();

            offer.setStatus(DispatchOfferStatus.EXPIRED);
            offer.setRespondedAt(LocalDateTime.now());

            dispatchOfferRepository.save(offer);

            try {
                dispatchOfferService.createOfferForOrder(orderId);

                System.out.println(
                        "Expired offer " + offer.getId()
                                + ". Trying next rider for order " + orderId
                );

            } catch (Exception exception) {
                System.out.println(
                        "Could not dispatch order " + orderId
                                + ": " + exception.getMessage()
                );
            }
        }
    }
}