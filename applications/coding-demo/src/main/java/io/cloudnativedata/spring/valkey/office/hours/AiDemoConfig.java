package io.cloudnativedata.spring.valkey.office.hours;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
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
public class AiDemoConfig {


    @Bean
    org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor advisor( VectorStore vectorStore){

//        SearchRequest searchRequest = SearchRequest
//                .builder()
//                .similarityThreshold(.75)
//                .build();

        return org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor
                .builder(vectorStore).build();
//                .searchRequest(searchRequest).build();
    }


    @Bean
    JedisConnectionFactory factory(){
        return new JedisConnectionFactory();
    }



    /*
    TODO: START Ollama & add properties
    spring.ai.vectorstore.gemfire.port=8080
    spring.ai.vectorstore.gemfire.initialize-schema=true
    spring.ai.ollama.chat.options.model=gpt-oss:20b
    spring.ai.ollama.init.embedding.models=mxbai-embed-large
     */
//    @Bean
    ApplicationRunner valkeyAiLoadVectorStore(VectorStore vectorStore) {
        return args -> {

            URI url = URI.create("https://blogs.vmware.com/tanzu/why-use-tanzu-for-valkey-for-fast-modern-data-caching/");
            log.info("Reading URL: {}", url);
            var resource = new UrlResource(url);

            var tikaDocumentReader = new org.springframework.ai.reader.tika.TikaDocumentReader(resource);
            var readList = tikaDocumentReader.read();

            var splitter = TokenTextSplitter.builder()
                    .withChunkSize(255).build();

            // 2. Add the document to the GemFire Vector Store
            vectorStore.add(splitter.apply(readList));

            log.info("Document successfully added to Vector Store!");

        };
    }

    @Bean
    ApplicationRunner gfRAG(VectorStore vectorStore,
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
