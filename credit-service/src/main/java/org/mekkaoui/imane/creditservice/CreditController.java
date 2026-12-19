package org.mekkaoui.imane.creditservice;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import static org.mekkaoui.imane.creditservice.CreditService.*;

@RestController
@RequestMapping("/api")
public class CreditController {
    private final CreditService credits;
    private final TelegramLinks telegram;

    public CreditController(CreditService credits, TelegramLinks telegram) {
        this.credits = credits;
        this.telegram = telegram;
    }

    private Client client(Jwt jwt) {
        String username = jwt.getClaimAsString("preferred_username");
        return new Client(jwt.getSubject(), username == null ? jwt.getSubject() : username);
    }

    @PostMapping("/credits")
    @ResponseStatus(HttpStatus.CREATED)
    public Credit create(@AuthenticationPrincipal Jwt jwt, @RequestBody @Valid Submission submission) {
        return credits.create(client(jwt), submission, Credit.Channel.ANGULAR, null);
    }

    @GetMapping("/credits")
    public List<Credit> mine(@AuthenticationPrincipal Jwt jwt) {
        return credits.personal(jwt.getSubject());
    }

    @GetMapping("/credits/{reference}")
    public Credit mine(@AuthenticationPrincipal Jwt jwt, @PathVariable String reference) {
        return credits.personal(jwt.getSubject(), reference);
    }

    @GetMapping("/advisor/credits")
    public Dashboard dashboard(@RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to) {
        return credits.dashboard(from, to);
    }

    @PostMapping("/advisor/credits/{reference}/decision")
    public Credit decide(@PathVariable String reference, @Valid @RequestBody Decision decision) {
        return credits.decide(reference, decision);
    }

    @PostMapping("/telegram/code")
    public TelegramLinks.Code code(@AuthenticationPrincipal Jwt jwt) {
        return telegram.issue(client(jwt));
    }

    @DeleteMapping("/telegram/link")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disconnect(@AuthenticationPrincipal Jwt jwt) {
        telegram.remove(jwt.getSubject());
    }
}
