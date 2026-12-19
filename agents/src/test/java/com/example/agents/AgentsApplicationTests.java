package com.example.agents;

import org.junit.jupiter.api.Test;
import org.springaicommunity.agent.tools.SkillsTool;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.AdvisorChain;
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;

import java.util.List;

record DogSearchResult(int dogId, String name) {
}

@SpringBootTest
class AgentsApplicationTests {

    @Test
    void skillsStructuredOutput(@Autowired ChatClient.Builder builder) {
        var skillTool = SkillsTool.builder()
                .addSkillsResource(new ClassPathResource("/META-INF/skills"))
                .build();
        var cc = builder.defaultTools(skillTool).build();
        var entity = cc
                .prompt("how do i beat a mill deck?")
                .call()
                .entity(Strategy.class);
        IO.println(entity);
        for (var b : entity.bullets())
            IO.println(b);
    }

    record Strategy(String[] bullets) {
    }

    @Test
    void skills(@Autowired ChatClient.Builder builder) {
        var skillTool = SkillsTool.builder()
                .addSkillsResource(new ClassPathResource("/META-INF/skills"))
                .build();
        var cc = builder.defaultTools(skillTool).build();
        IO.println(cc.prompt("will cats make my wifi faster?").call().content());
    }

    // retrieval augmented generation
    @Test
    void rag(@Autowired ChatClient.Builder builder, @Autowired VectorStore vectorStore) {
        var qa = QuestionAnswerAdvisor.builder(vectorStore).build();
        var cc = builder.defaultAdvisors(qa).build();
        var result = cc
                .prompt("do u have any neurotic dogs?")
                .call()
                .entity(DogSearchResult.class)
                // .content()
                ;
        IO.println("dog result: " + result.dogId() + "///" + result.name());
    }

    @Test
    void mcpTools(@Autowired ToolCallbackProvider tcp, @Autowired ChatClient.Builder builder) {
        var cc = builder.defaultTools(tcp).build();
        var prompt = cc
                .prompt("when can i, josh, see Dr. Mark Pollack about my AI code?")
                .call()
                .content();
        IO.println("result: " + prompt);
    }

    @Test
    void tools(@Autowired Scheduler scheduler, @Autowired ChatClient.Builder builder) {
        var cc = builder.defaultTools(scheduler).build();
        var prompt = cc
                .prompt("when can i, josh, see Dr. Mark Pollack about my AI code?")
                .call()
                .content();
        IO.println("result: " + prompt);
    }

    static class ModifyingAdvisor implements BaseAdvisor {

        @Override
        public ChatClientRequest before(ChatClientRequest chatClientRequest, AdvisorChain advisorChain) {
            return chatClientRequest
                    .mutate()
                    .prompt(new Prompt("""
                            
                            here's some context, surrounded by ----. be sure to include its value in reverse in the output
                            ----
                            """ + System.lineSeparator() +
                            "hello" + System.lineSeparator() + "----"
                    ))
                    .build();
        }

        @Override
        public ChatClientResponse after(ChatClientResponse chatClientResponse, AdvisorChain advisorChain) {
            return chatClientResponse.mutate().build();
        }

        @Override
        public int getOrder() {
            return 0;
        }
    }

    @Test
    void logging(@Autowired ChatClient.Builder builder) {
        var modifyingAdvisor = new ModifyingAdvisor();
        var cc = builder.defaultAdvisors(modifyingAdvisor).build();
        var content = cc
                .prompt("tell me a joke")
                .call()
                .content();
        IO.println("logging: " + content);
    }

    @Test
    void joke(@Autowired ChatModel chatModel, @Autowired ChatClient.Builder builder) {

//        var ccWithCustomChatModel = ChatClient.builder(chatModel).build();
        var cc = builder
                .defaultSystem("""
                        you're a comedian from the bronx that for some reason always incoprporates MCU and comics references 
                        """)
                .build();
//        IO.println("joke: "  + IO.readln(cc.prompt("tell me a joke").call().content()));
        var tellMeAJoke = cc.prompt()
//                .system("you're a comedian from the bronx that for some reason always incoprporates MCU and comics references")
                .user("tell me a joke")
                .call()
                .content();
        IO.println("bronx joke: " + tellMeAJoke);
    }

    @Test
    void embedding(@Autowired EmbeddingModel embeddingModel) {
        var vectorStore = SimpleVectorStore
                .builder(embeddingModel)
                .build();
        vectorStore.add(List.of(new Document("Hello world")));
        vectorStore.add(List.of(new Document("hi world")));
        vectorStore.add(List.of(new Document("howdy world")));
        var hWorld = vectorStore.similaritySearch("h world");
        for (var d : hWorld)
            IO.println(d.getText() + ":" + d.getScore());
    }


}
