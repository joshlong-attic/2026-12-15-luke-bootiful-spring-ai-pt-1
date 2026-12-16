package com.example.agents;

import io.spring.streamsource.Source;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.streamsource.SourceAdapter;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.annotation.Id;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@SpringBootApplication
public class AgentsApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgentsApplication.class, args);
    }
}

//@Component
class Sources implements ApplicationRunner {

    private final ChatClient chatClient;

    Sources(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {

        var results = this.chatClient //
                .prompt("Hello, how are you?") //
                .call()
                .chatResponse();


        //
        Source<String> source1 = SourceAdapter.toSource(
                Flux.just("1", "2", "3"));

        try (source1) {
            while (source1.receiveNext()) {
                var n = source1.next() ;
                IO.println("...");
            }
        }

//        var source = (Source<String>) tFlux;//
//        while (source.receiveNext()) {
//            var next = source.receiveNext();
//            IO.println(next);
//        }

//        Flux <String> x  = null ;
//        x.map( token -> token.toUpperCase())
//                .subscribe( upperasedToken -> IO.println(upperasedToken));


    }
}

@Service
class Scheduler {

    @Tool(description = "schedule an appointment to see the doctor Pollack about improving your AI code")
    Instant schedule(@ToolParam String name) {
        var i = Instant.now().plus(3, ChronoUnit.DAYS);
        IO.println("scheduling " + i + " for " + name);
        return i;
    }
}

record Dog(@Id int id, String name, String description) {
}

interface DogRepository extends ListCrudRepository<Dog, Integer> {
}

//@Component
class RagInitialization implements ApplicationRunner {

    private final VectorStore vectorStore;

    private final DogRepository dogRepository;

    RagInitialization(VectorStore vectorStore, DogRepository dogRepository) {
        this.vectorStore = vectorStore;
        this.dogRepository = dogRepository;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        this.dogRepository.findAll().forEach(dog -> {
            var dogument = new Document("id: %s, name: %s, description: %s"
                    .formatted(dog.id(), dog.name(), dog.description()));
            vectorStore.add(List.of(dogument));
        });
    }
}