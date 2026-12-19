package com.minibank.transfer.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Map;
import java.util.concurrent.Future;

@Slf4j
@Component
@ConditionalOnProperty(name = "minibank.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class TransferEventProducer {

    private final KafkaProducer<String, String> producer;
    private final ObjectMapper mapper;

    public TransferEventProducer(@Value("${minibank.kafka.bootstrap-servers}") String servers,
                                 ObjectMapper mapper) {
        this.mapper = mapper;
        Map<String, Object> config = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, servers,
                ProducerConfig.ACKS_CONFIG, "all",
                ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true
        );
        producer = new KafkaProducer<>(config, new StringSerializer(), new StringSerializer());
        log.info("Producer topic={} acks={} enable.idempotence={}", TransferEvent.TOPIC,
                config.get(ProducerConfig.ACKS_CONFIG), config.get(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(TransferEvent event) throws JsonProcessingException {
        String payload = mapper.writeValueAsString(event);
        send(TransferEvent.TOPIC, event.eventId().toString(), payload);
    }

    Future<RecordMetadata> send(String topic, String key, String payload) {
        return producer.send(new ProducerRecord<>(topic, key, payload), (metadata, error) -> {
            if (error != null) {
                log.error("Ошибка отправки topic={} key={}", topic, key, error);
            } else {
                log.info("Брокер подтвердил запись topic={} key={} partition={} offset={}",
                        topic, key, metadata.partition(), metadata.offset());
            }
        });
    }

    @PreDestroy
    void close() {
        producer.close();
    }
}
