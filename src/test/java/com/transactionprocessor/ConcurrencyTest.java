package com.transactionprocessor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.transactionprocessor.model.PaymentRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
public class ConcurrencyTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    public void testRaceCondition() throws InterruptedException {
        int numberOfThreads = 20;
        ExecutorService executorService = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch latch = new CountDownLatch(numberOfThreads);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 0; i < numberOfThreads; i++) {
            executorService.execute(() -> {
                try {
                    PaymentRequest request = new PaymentRequest(
                            1L,
                            new BigDecimal("100.00"),
                            "PEN",
                            500L,
                            UUID.randomUUID()
                    );

                    String json = objectMapper.writeValueAsString(request);

                    mockMvc.perform(post("/payment")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(json))
                            .andDo(result -> {
                                String response = result.getResponse().getContentAsString();
                                if (response.contains("SUCCESS")) {
                                    successCount.incrementAndGet();
                                }
                            });
                } catch (Exception e) {
                    System.err.println("Error en hilo: " + e.getMessage());
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executorService.shutdown();

        System.out.println("Pagos exitosos finales: " + successCount.get());

        assert (successCount.get() == 10);
    }
}
