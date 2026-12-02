package io.cloudnativedata.spring.valkey.office.hours;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.UrlResource;
import org.springframework.data.redis.connection.jedis.JedisConnectionFactory;

import java.net.URI;
import java.util.List;

@Configuration
@Slf4j
public class DemoConfig {


    @Bean
    QuestionAnswerAdvisor advisor(VectorStore vectorStore) {

        return QuestionAnswerAdvisor
                .builder(vectorStore).build();
    }



        @Bean
    ApplicationRunner vkRAG(VectorStore vectorStore,
                            ChatClient.Builder chatClientBuilder,
                            List<Advisor> advisors) {
        return args -> {

            var prompt = "How can Valkey help with Spring AI ";

            var documents = vectorStore.similaritySearch(SearchRequest.builder()
                    .build());

            for (var document : documents) {
                log.info("Found Valkey document {}", document);
            }

            log.info("Asking using an AI Model");
            var chatClient = chatClientBuilder.build();


            log.info("Asking question answers for {}", prompt);
            var response = chatClient.prompt()
                    .user(prompt)
                    .advisors(advisors) //use GemFire vectorDB
                    .call().content();

            log.info("Received AI Response: {}", response);
        };
    }
}
