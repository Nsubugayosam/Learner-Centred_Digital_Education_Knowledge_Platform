package com.nilechainlabs.progress.kafka;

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

/** Explicit acknowledgements and recovery follow the existing Learning/Library consumers. */
@Configuration
public class KafkaConfig {

  @Value("${spring.kafka.bootstrap-servers}")
  private String bootstrapServers;

  @Value("${spring.kafka.consumer.group-id}")
  private String groupId;

  @Value("${spring.kafka.listener.auto-startup:true}")
  private boolean listenersEnabled;

  /** Shared by both listener container factories; no automatic commits or topic creation. */
  @Bean
  public ConsumerFactory<String, String> consumerFactory() {
    Map<String, Object> props = new HashMap<>();
    props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
    props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
    props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
    props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
    props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
    props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
    props.put(ConsumerConfig.ALLOW_AUTO_CREATE_TOPICS_CONFIG, false);
    return new DefaultKafkaConsumerFactory<>(props);
  }

  /** Acknowledge only after the projection commit, retaining tracing and recovery visibility. */
  @Bean
  public ConcurrentKafkaListenerContainerFactory<String, String> learnerContainerFactory(
      ConsumerFactory<String, String> consumerFactory, DefaultErrorHandler learnerErrorHandler) {
    return containerFactory(consumerFactory, learnerErrorHandler);
  }

  /** Acknowledge only after the evidence commit, retaining tracing and recovery visibility. */
  @Bean
  public ConcurrentKafkaListenerContainerFactory<String, String> evidenceContainerFactory(
      ConsumerFactory<String, String> consumerFactory, DefaultErrorHandler evidenceErrorHandler) {
    return containerFactory(consumerFactory, evidenceErrorHandler);
  }

  /** Acknowledge only after the access projection commits; failures dead-letter per topic. */
  @Bean
  public ConcurrentKafkaListenerContainerFactory<String, String> accessContainerFactory(
      ConsumerFactory<String, String> consumerFactory, DefaultErrorHandler accessErrorHandler) {
    return containerFactory(consumerFactory, accessErrorHandler);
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
