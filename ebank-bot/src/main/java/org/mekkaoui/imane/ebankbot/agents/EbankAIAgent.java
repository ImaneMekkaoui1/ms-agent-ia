package org.mekkaoui.imane.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
@org.springframework.context.annotation.Profile("ai")
public class EbankAIAgent {

    private final ChatClient chatClient;

    public EbankAIAgent(
            ChatClient.Builder chatClientBuilder,
            ChatMemory chatMemory) {

        this.chatClient = chatClientBuilder
                .defaultSystem("""
                        Vous etes un assistant qui se charge de répondre aux questions
                        de l'utilisateur en fonction du contexte fournni à propos des clients et des comptes bancaire.
                        Si aucun contexte n'est fourni, répond avec Je Ne SAIS PAS
                        """)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build()
                )
                .build();
    }

    public String chat(Prompt prompt, String conversationId, ToolCallback... tools) {

        return chatClient
                .prompt(prompt)
                .toolCallbacks(java.util.List.of(tools))
                .advisors(advisor -> advisor.param(
                        ChatMemory.CONVERSATION_ID,
                        conversationId
                ))
                .call()
                .content();
    }
    public Flux<String> chatStream(Prompt prompt, String conversationId, ToolCallback... tools) {

        return chatClient
                .prompt(prompt)
                .toolCallbacks(java.util.List.of(tools))
                .advisors(advisor -> advisor.param(
                        ChatMemory.CONVERSATION_ID,
                        conversationId
                ))
                .stream()
                .content();
    }
}