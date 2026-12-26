package org.mekkaoui.imane.ebankbot.controllers;

import org.mekkaoui.imane.ebankbot.agents.EbankAIAgent;
import org.mekkaoui.imane.ebankbot.agents.AdvisorTools;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import reactor.core.scheduler.Schedulers;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;


@RestController
@org.springframework.context.annotation.Profile("ai")
public class EbankChatBotController {
    private final EbankAIAgent ebankAIAgent;
    private final AdvisorTools tools;

    public EbankChatBotController(EbankAIAgent ebankAIAgent, AdvisorTools tools) {
        this.tools = tools;
        this.ebankAIAgent = ebankAIAgent;
    }
    @GetMapping(value="/chat",produces= MediaType.TEXT_PLAIN_VALUE)
    public String chat(
            @RequestParam(name = "query", defaultValue = "Bonjour") String query,
            JwtAuthenticationToken caller,
            @RequestParam(name = "conversationId", defaultValue = "default") String conversationId) {

        try (var session = tools.open(caller)) {
            return ebankAIAgent.chat(new Prompt(query), session.memoryId(caller, conversationId), session.callbacks());
        }
    }
    @GetMapping(value="/chatStream",produces= MediaType.TEXT_PLAIN_VALUE)
    public Flux<String> chatStream(
            @RequestParam(name = "query", defaultValue = "Bonjour") String query,
            JwtAuthenticationToken caller,
            @RequestParam(name = "conversationId", defaultValue = "default") String conversationId) {

        return Flux.using(() -> tools.open(caller),
                session -> ebankAIAgent.chatStream(new Prompt(query), session.memoryId(caller, conversationId),
                        session.callbacks()), AdvisorTools.Session::close)
                .subscribeOn(Schedulers.boundedElastic());
    }


}
