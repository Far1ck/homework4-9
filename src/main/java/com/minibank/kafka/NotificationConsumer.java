package com.minibank.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.minibank.dto.TransactionEvent;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.errors.WakeupException;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collections;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    private final ObjectMapper objectMapper;
    private KafkaConsumer<String, String> consumer;
    private Thread consumerThread;
    private final KafkaProducer<String, String> dlqProducer;
    private final Set<UUID> processedEventIds = ConcurrentHashMap.newKeySet();

    @Value("${kafka.bootstrap-servers}")
    private String bootstrapServers;

    @Value("${kafka.topic.transactions}")
    private String topic;

    @Value("${kafka.consumer.group-id}")
    private String groupId;

    @Value("${kafka.topic.transactions-dlq}")
    private String dlqTopic;

    public NotificationConsumer(ObjectMapper objectMapper, KafkaProducer<String, String> dlqProducer) {
        this.objectMapper = objectMapper;
        this.dlqProducer = dlqProducer;
    }

    @PostConstruct
    public void start() {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        this.consumer = new KafkaConsumer<>(props);
        this.consumer.subscribe(Collections.singletonList(topic));

        this.consumerThread = new Thread(this::pollLoop, "kafka-notification-consumer");
        this.consumerThread.start();
    }

    private void pollLoop() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
                for (ConsumerRecord<String, String> record : records) {
                    try {
                        TransactionEvent event = objectMapper.readValue(record.value(), TransactionEvent.class);

                        if (!processedEventIds.add(event.eventId())) {
                            log.warn("Duplicate event {} ignored", event.eventId());
                            continue;
                        }

                        log.info("Notification sent for event: {} (amount: {})", event.eventId(), event.amount());

                    } catch (Exception e) {
                        log.error("Failed to process message at offset {}. Sending to DLQ: {}", record.offset(), record.value(), e);

                        ProducerRecord<String, String> dlqRecord = new ProducerRecord<>(dlqTopic, record.key(), record.value());
                        dlqProducer.send(dlqRecord, (meta, ex) -> {
                            if (ex != null) {
                                log.error("Failed to send message to DLQ", ex);
                            }
                        });
                    }
                }
            }
        } catch (WakeupException e) {
            //
        } catch (Exception e) {
            log.error("Critical error in Kafka consumer loop", e);
        } finally {
            consumer.close();
        }
    }

    @PreDestroy
    public void stop() {
        if (consumer != null) {
            consumer.wakeup();
        }
    }
}
