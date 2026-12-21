package com.nilechainlabs.notification.kafka;

import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DefaultErrorHandler;

/** Explicit acknowledgements and recovery follow the existing Library consumer. */
@Configuration
public class KafkaConfig {

  @Value("${spring.kafka.bootstrap-servers}")
  private String bootstrapServers;

  @Value("${spring.kafka.consumer.group-id}")
  private String groupId;

  @Value("${spring.kafka.listener.auto-startup:true}")
  private boolean listenersEnabled;

  /** Build the independent group without automatic commits or implicit topic creation. */
  @Bean
  public ConsumerFactory<String, String> consumerFactory() {
    return newConsumerFactory("earliest");
  }

  /** Learner projection: every learner ever created must be resolvable, so start at the start. */
  @Bean
  public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
      ConsumerFactory<String, String> consumerFactory, DefaultErrorHandler learnerErrorHandler) {
    return containerFactory(consumerFactory, learnerErrorHandler);
  }

  /**
   * Learning facts: event design section 58 forbids re-sending history on a rebuild, so a new
   * group starts at the latest offset and only facts from then on become notifications.
   */
  @Bean
  public ConcurrentKafkaListenerContainerFactory<String, String> learningContainerFactory(
      DefaultErrorHandler learningErrorHandler) {
    return containerFactory(newConsumerFactory("latest"), learningErrorHandler);
  }

  private ConsumerFactory<String, String> newConsumerFactory(String offsetReset) {
    Map<String, Object> props = new HashMap<>();
    props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
    props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
    props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
    props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
    props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, offsetReset);
    props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
    props.put(ConsumerConfig.ALLOW_AUTO_CREATE_TOPICS_CONFIG, false);
    return new DefaultKafkaConsumerFactory<>(props);
  }

  private ConcurrentKafkaListenerContainerFactory<String, String> containerFactory(
      ConsumerFactory<String, String> consumerFactory, DefaultErrorHandler errorHandler) {
    ConcurrentKafkaListenerContainerFactory<String, String> factory =
        new ConcurrentKafkaListenerContainerFactory<>();
    factory.setConsumerFactory(consumerFactory);
    factory.setAutoStartup(listenersEnabled);
    factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
    factory.getContainerProperties().setDeliveryAttemptHeader(true);
    factory.getContainerProperties().setObservationEnabled(true);
    factory.setCommonErrorHandler(errorHandler);
    return factory;
  }
}
