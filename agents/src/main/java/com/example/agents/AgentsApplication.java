package com.example.agents;

import io.spring.streamsource.Source;
import org.springaicommunity.agent.tools.SkillsTool;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.chatclient.ChatClientAgent;
import org.springframework.ai.agent.graph.GraphAgent;
import org.springframework.ai.agent.graph.builtins.AgentNodes;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.graph.Graph;
import org.springframework.ai.graph.Node;
import org.springframework.ai.streamsource.SourceAdapter;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.annotation.Id;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Predicate;

@SpringBootApplication
public class AgentsApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgentsApplication.class, args);
    }
}

@Configuration
class GraphAgentConfiguration {


    private final DogRepository repository;

    private boolean isValidDog(DogAdoptionSuggestion suggestion) {
        return suggestion.dogId() != null && repository.existsById(suggestion.dogId());
    }

    GraphAgentConfiguration(DogRepository repository) {
        this.repository = repository;
    }

    @Bean
    GraphAgent<String, ScheduleAdoption> graphAgent() {
        return GraphAgent
                .builder(graph(null, null))
                .build();
    }

    @Bean
    Graph<String, ScheduleAdoption> graph(
            IdentifyConfiguration identifyConfiguration,
            ScheduleConfiguration scheduleConfiguration) {

        var identifyNode = (Node<String, DogAdoptionSuggestion>) AgentNodes.subAgent("identify",
                identifyConfiguration.identifyChatClientAgent());

        var refineNode = (Node<DogAdoptionSuggestion, String>) AgentNodes.interrupt("refine", DogAdoptionSuggestion.class,
                String.class, DogAdoptionSuggestion::reply);

        var scheduleNode = (Node<String, ScheduleAdoption>) AgentNodes.subAgent("schedule",
                scheduleConfiguration.scheduleChatClientAgent());

        var found = (Predicate<DogAdoptionSuggestion>) this::isValidDog;

        return Graph
                .builder()
                .inputType(String.class)
                .outputType(ScheduleAdoption.class)
                .build(g -> {
//                    var start = (Node <String,String>) g.start;
//                    var end = (Node <ScheduleAdoption,ScheduleAdoption> ) g.end;
                    g
                            .edge(g.start, identifyNode)
                            .conditionalEdge(identifyNode, refineNode, found.negate())
                            .edge(refineNode, identifyNode)
                            .edge(identifyNode, scheduleNode, found,
                                    das -> "schedule an appointment to pickup the dog with ID # " + das.dogId())
                            .edge(scheduleNode, g.end);
                });

    }

}

record ScheduleAdoption(Instant when, int dogId) {
}

@Configuration
class ScheduleConfiguration {

    @Bean
    Agent<String, ScheduleAdoption> scheduleChatClientAgent() {
        var chatClient = this.scheduleChatClient(null, null);
        return ChatClientAgent
                .builder(chatClient)
                .outputType(ScheduleAdoption.class)
                .build();
    }

    @Bean
    ChatClient scheduleChatClient(
            ChatClient.Builder builder,
            Scheduler scheduler) {
        return builder.defaultTools(scheduler).build();
    }
}

@Configuration
class IdentifyConfiguration {

    @Bean
    QuestionAnswerAdvisor questionAnswerAdvisor(VectorStore vectorStore) {
        return QuestionAnswerAdvisor.builder(vectorStore).build();
    }

    @Bean
    ToolCallback skillsTool() {
        return SkillsTool
                .builder()
                .addSkillsResource(
                        new ClassPathResource("/META-INF/skills")
                )
                .build();
    }

    @Bean
    ChatClient identifyChatClient(
            ToolCallback skillsTool,
            QuestionAnswerAdvisor qa,
            ChatClient.Builder builder) {
        return builder
                .defaultTools(skillsTool)
                .defaultAdvisors(qa)
                .build();
    }

    @Bean
    Agent<String, DogAdoptionSuggestion> identifyChatClientAgent() {
        var identify = this.identifyChatClient(null, null, null);
        return ChatClientAgent
                .builder(identify)
                .outputType(DogAdoptionSuggestion.class)
                .build();
    }

}


record DogAdoptionSuggestion(Integer dogId, String reply) {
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
                var n = source1.next();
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

    @Tool(description = "schedul an appointment to pick up a dog from a Pooch Palace locationn")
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