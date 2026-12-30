package com.example.greetings.rest;

import com.example.greetings.application.GreetingApplicationService;
import com.example.greetings.application.exception.GreetingNotFoundException;
import com.example.greetings.domain.CreateGreetingCommand;
import com.example.greetings.domain.UpdateGreetingCommand;
import com.example.greetings.domain.exception.GreetingMissingNameException;
import com.example.greetings.domain.exception.GreetingUnmodifiableTypeException;
import com.example.greetings.domain.exception.GreetingWrongTypeException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(path = "/rest/api/v1/greetings")
@RequiredArgsConstructor
public class GreetingsController {

    private final GreetingApplicationService applicationService;
    private final GreetingMapper mapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IdentifiedGreetingMessage createGreeting(@RequestBody CreateGreetingCommand command) {
        return mapper.mapToIdentifiedMessage(applicationService.createGreeting(command));
    }

    @PutMapping("/{identifier}")
    public GreetingMessage updateGreeting(@PathVariable UUID identifier,
                                          @RequestBody UpdateGreetingCommandDTO command) {
        return mapper.mapToMessage(
                applicationService.changeType(new UpdateGreetingCommand(identifier, command.newType())));
    }

    @GetMapping("/{identifier}")
    public GreetingJson readGreeting(@PathVariable UUID identifier) {
        return mapper.mapToJson(applicationService.read(identifier));
    }

    // Specific exceptions only: catching IllegalArgumentException or RuntimeException would turn bugs into 4xx.
    @ExceptionHandler(GreetingNotFoundException.class)
    ProblemDetail notFound(GreetingNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler({GreetingWrongTypeException.class, GreetingMissingNameException.class})
    ProblemDetail invalid(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler(GreetingUnmodifiableTypeException.class)
    ProblemDetail conflict(GreetingUnmodifiableTypeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}
