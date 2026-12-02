package io.cloudnativedata.spring.valkey.office.hours.reference.demo.config;


//@org.springframework.context.annotation.Configuration
@lombok.extern.slf4j.Slf4j
public class AiDemoConfig {


    @org.springframework.context.annotation.Bean
    org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor advisor( org.springframework.ai.vectorstore.VectorStore vectorStore){

        return org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor
                .builder(vectorStore).build();
    }


    @org.springframework.context.annotation.Bean
    org.springframework.data.redis.connection.jedis.JedisConnectionFactory factory(){
        return new org.springframework.data.redis.connection.jedis.JedisConnectionFactory();
    }




    @org.springframework.context.annotation.Bean
    org.springframework.boot.ApplicationRunner valkeyAiLoadVectorStore(org.springframework.ai.vectorstore.VectorStore vectorStore) {
        return args -> {

            java.net.URI url = java.net.URI.create("https://blogs.vmware.com/tanzu/why-use-tanzu-for-valkey-for-fast-modern-data-caching/");
            log.info("Reading URL: {}", url);
            var resource = new org.springframework.core.io.UrlResource(url);

            var tikaDocumentReader = new org.springframework.ai.reader.tika.TikaDocumentReader(resource);
            var readList = tikaDocumentReader.read();

            var splitter = org.springframework.ai.transformer.splitter.TokenTextSplitter.builder()
                    .withChunkSize(255).build();

            // 2. Add the document to the GemFire Vector Store
            vectorStore.add(splitter.apply(readList));

            log.info("Document successfully added to Vector Store!");

        };
    }

    @org.springframework.context.annotation.Bean
    org.springframework.boot.ApplicationRunner gfRAG(org.springframework.ai.vectorstore.VectorStore vectorStore,
                                                     org.springframework.ai.chat.client.ChatClient.Builder chatClientBuilder,
                                                     java.util.List<org.springframework.ai.chat.client.advisor.api.Advisor> advisors) {
        return args -> {

            var prompt = "How can Valkey help with Spring AI ";

            var documents = vectorStore.similaritySearch(org.springframework.ai.vectorstore.SearchRequest.builder()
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
