package exam.order.query;

import exam.order.contract.Messages.OrderCreated;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.axonframework.config.EventProcessingConfigurer;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.PropagatingErrorHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import java.util.concurrent.TimeUnit;

@Component
@ProcessingGroup("order-kafka")
class KafkaBridge {
    private final KafkaTemplate<String, String> kafka;

    KafkaBridge(KafkaTemplate<String, String> kafka) {
        this.kafka = kafka;
    }

    @Autowired
    void retryOnFailure(EventProcessingConfigurer configurer) {
        configurer.registerListenerInvocationErrorHandler("order-kafka", c -> PropagatingErrorHandler.instance());
    }

    @EventHandler
    void publish(OrderCreated event) throws Exception {
        var order = event.value();
        var record = new ProducerRecord<String, String>("orders.created", null, order.dateCommande().toEpochMilli(),
                order.id(), order.total().toPlainString());
        kafka.send(record).get(15, TimeUnit.SECONDS);
    }
}
