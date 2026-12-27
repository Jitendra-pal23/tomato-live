package com.tomato.tomato_live;

import com.tomato.tomato_live.dispatch.config.DispatchRabbitConfig;
import com.tomato.tomato_live.dispatch.service.DispatchOfferService;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.junit.jupiter.api.extension.ExtendWith;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestContainersConfig.class)
@ExtendWith(OutputCaptureExtension.class)
class OrderFlowIntegrationTests {

    @LocalServerPort
    int port;

    @Autowired
    RabbitTemplate rabbitTemplate;

    @Autowired
    StringRedisTemplate redis;

    @MockitoSpyBean
    DispatchOfferService dispatchOfferService;

    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    private String customer;
    private String restaurant;
    private String rider;
    private long restaurantId;
    private long riderId;

    @BeforeEach
    void createActors() throws Exception {
        // Riders left over from another test must not receive this test's offers.
        redis.delete("riders:locations");
        JsonNode actors = json.readTree(send("POST", "/api/eval/actors", null, """
                {"riders":1,"restaurants":1,"customers":1,
                 "near":{"lat":12.97,"lng":77.59},"rider_capacity":2}
                """).body());
        customer = actors.path("customers").get(0).path("token").asString();
        restaurant = actors.path("restaurants").get(0).path("token").asString();
        restaurantId = actors.path("restaurants").get(0).path("userId").asLong();
        rider = actors.path("riders").get(0).path("token").asString();
        riderId = actors.path("riders").get(0).path("userId").asLong();
    }

    @Test
    void trackingWorksFromPlacedToDeliveredIncludingAfterRiderAccepts() throws Exception {
        long orderId = createOrder();
        assertTrue(firstTrackingEvent(orderId).path("riderLatitude").isNull());

        setStatus(orderId, restaurant, "ACCEPTED");
        setStatus(orderId, restaurant, "READY");
        long offerId = awaitOffer();
        assertEquals(200, send("POST",
                "/api/riders/" + riderId + "/offers/" + offerId + "/accept",
                rider, null).statusCode());

        JsonNode tracking = firstTrackingEvent(orderId);
        assertEquals(12.97, tracking.path("riderLatitude").asDouble(), 0.001);
        assertEquals(77.59, tracking.path("riderLongitude").asDouble(), 0.001);
        assertTrue(tracking.path("etaMinutes").asInt() > 0);

        setStatus(orderId, rider, "PICKED_UP");
        setStatus(orderId, rider, "DELIVERED");
        assertEquals("DELIVERED", firstTrackingEvent(orderId).path("status").asString());
    }

    @Test
    void outdatedDispatchMessagesAreDroppedOnce(CapturedOutput output) throws Exception {
        long orderId = createOrder(); // PLACED, so dispatching it is invalid
        long missingId = 987654321L;

        publishDispatch(orderId);
        publishDispatch(missingId);
        Thread.sleep(3000);

        assertEquals(1, count(output, "Processing dispatch for Order ID: " + orderId + "\n"));
        assertEquals(1, count(output, "Processing dispatch for Order ID: " + missingId));
        assertEquals(1, count(output, "Dropping dispatch for order " + orderId + ":"));
        assertEquals(1, count(output, "Dropping dispatch for order " + missingId + ":"));
    }

    @Test
    void unexpectedlyFailingMessageIsRetriedFiveTimesThenDiscarded() throws Exception {
        long orderId = 555555L;
        doThrow(new IllegalStateException("simulated outage"))
                .when(dispatchOfferService).createOfferForOrder(orderId);

        publishDispatch(orderId);

        // Pauses are 1, 2, 4 and 8 seconds; a sixth attempt would follow by 25s.
        Thread.sleep(27_000);
        verify(dispatchOfferService, times(5)).createOfferForOrder(orderId);
    }

    @Test
    void missingOrdersReturn404() throws Exception {
        assertEquals(404, send("GET", "/api/orders/999999", customer, null).statusCode());
        assertEquals(404, send("GET", "/api/orders/999999/track", customer, null).statusCode());
        assertEquals(404, send("POST", "/api/orders/999999/status", customer,
                "{\"status\":\"CANCELLED\"}").statusCode());
    }

    @Test
    void anotherCustomersOrderCannotBeTracked() throws Exception {
        long orderId = createOrder();
        createActors();
        assertEquals(404, send("GET", "/api/orders/" + orderId + "/track", customer, null).statusCode());
    }

    @Test
    void trackingStillRequiresLogin() throws Exception {
        assertEquals(401, send("GET", "/api/orders/1/track", null, null).statusCode());
    }

    private void publishDispatch(long orderId) {
        rabbitTemplate.convertAndSend(DispatchRabbitConfig.DISPATCH_EXCHANGE,
                DispatchRabbitConfig.DISPATCH_ROUTING_KEY, orderId);
    }

    private static int count(CapturedOutput output, String text) {
        return output.getOut().split(java.util.regex.Pattern.quote(text), -1).length - 1;
    }

    private long createOrder() throws Exception {
        var request = request("POST", "/api/orders", customer, """
                {"restaurantId":%d,"total":250,"pickupLatitude":12.97,"pickupLongitude":77.59,
                 "deliveryLatitude":12.98,"deliveryLongitude":77.60}
                """.formatted(restaurantId))
                .header("Idempotency-Key", UUID.randomUUID().toString());
        var response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(201, response.statusCode(), response.body());
        return json.readTree(response.body()).path("id").asLong();
    }

    private void setStatus(long orderId, String token, String status) throws Exception {
        var response = send("POST", "/api/orders/" + orderId + "/status", token,
                "{\"status\":\"" + status + "\"}");
        assertEquals(200, response.statusCode(), response.body());
    }

    private long awaitOffer() throws Exception {
        for (int i = 0; i < 100; i++) {
            JsonNode offers = json.readTree(
                    send("GET", "/api/riders/" + riderId + "/offers", rider, null).body());
            if (!offers.isEmpty()) {
                return offers.get(0).path("offerId").asLong();
            }
            Thread.sleep(100);
        }
        throw new AssertionError("No dispatch offer arrived");
    }

    /** Reads the first event of the live stream, then disconnects. */
    private JsonNode firstTrackingEvent(long orderId) throws Exception {
        HttpResponse<InputStream> response = http.send(
                request("GET", "/api/orders/" + orderId + "/track", customer, null).build(),
                HttpResponse.BodyHandlers.ofInputStream());
        assertEquals(200, response.statusCode());
        try (var reader = new BufferedReader(new InputStreamReader(response.body()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("data:")) {
                    return json.readTree(line.substring(5));
                }
            }
        }
        throw new AssertionError("Tracking stream ended without an event");
    }

    private HttpRequest.Builder request(String method, String path, String token, String body) {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }

    private HttpResponse<String> send(String method, String path, String token, String body) throws Exception {
        return http.send(request(method, path, token, body).build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
