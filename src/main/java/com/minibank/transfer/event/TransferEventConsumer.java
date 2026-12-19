package com.minibank.transfer.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

@Slf4j
@Component
@ConditionalOnProperty(name = "minibank.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class TransferEventConsumer {

    private final ObjectMapper mapper;
    private final String servers;
    private final TransferEventProducer producer;
    private final Set<UUID> processedIds = new HashSet<>();
    private volatile boolean running = true;
    private Thread worker;

    public TransferEventConsumer(@Value("${minibank.kafka.bootstrap-servers}") String servers,
                                 ObjectMapper mapper, TransferEventProducer producer) {
        this.servers = servers;
        this.mapper = mapper;
        this.producer = producer;
    }

    @PostConstruct
    void start() {
        worker = Thread.ofPlatform().name("transfer-notifications")
                .uncaughtExceptionHandler((thread, error) -> log.error("Consumer остановлен", error))
                .start(this::consume);
    }

    private void consume() {
        Map<String, Object> config = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, servers,
                ConsumerConfig.GROUP_ID_CONFIG, "minibank-notifications",
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false,
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest"
        );
        try (var consumer = new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of(TransferEvent.TOPIC));
            while (running) {
                var records = consumer.poll(Duration.ofMillis(500));
                if (records.isEmpty()) {
                    continue;
                }
                for (var record : records) {
                    process(record);
                }
                consumer.commitSync();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
            log.error("Consumer остановлен: DLQ недоступна, смещения не подтверждены", e);
        }
    }

    private void process(ConsumerRecord<String, String> record) throws InterruptedException, ExecutionException {
        TransferEvent event;
        try {
            event = mapper.readValue(record.value(), TransferEvent.class);
            if (event == null || event.eventId() == null || event.fromAccountId() == null
                    || event.toAccountId() == null || event.amount() == null || event.amount().signum() <= 0) {
                throw new IllegalArgumentException("Некорректные поля перевода");
            }
        } catch (JsonProcessingException | IllegalArgumentException e) {
            log.warn("Битое сообщение partition={} offset={} причина={}, отправка в {}",
                    record.partition(), record.offset(), e.getClass().getSimpleName(), TransferEvent.DLQ);
            // Confirm the DLQ write before committing the source batch.
            producer.send(TransferEvent.DLQ, record.key(), record.value()).get();
            return;
        }
        if (!processedIds.add(event.eventId())) {
            log.info("Дубликат пропущен eventId={} partition={} offset={}",
                    event.eventId(), record.partition(), record.offset());
            return;
        }
        log.info("уведомление отправлено eventId={} partition={} offset={}",
                event.eventId(), record.partition(), record.offset());
    }

    @PreDestroy
    void stop() throws InterruptedException {
        running = false;
        worker.join();
    }
}
