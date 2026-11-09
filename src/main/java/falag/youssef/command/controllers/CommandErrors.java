package falag.youssef.command.controllers;

import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class CommandErrors {
    @ExceptionHandler(AggregateNotFoundException.class)
    public ProblemDetail unknownAccount() {
        return problem(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account does not exist.");
    }

    @ExceptionHandler(CommandExecutionException.class)
    public ProblemDetail commandFailed(CommandExecutionException failure) {
        String code = failure.<String>getDetails().orElse("");
        return switch (code) {
            case "INVALID_AMOUNT" -> problem(HttpStatus.BAD_REQUEST, code,
                    "Use a positive amount with at most two decimal places within the account limit.");
            case "INVALID_CURRENCY" -> problem(HttpStatus.BAD_REQUEST, code, "Use an ISO 4217 currency code.");
            case "INVALID_STATUS" -> problem(HttpStatus.BAD_REQUEST, code, "Choose ACTIVATED or SUSPENDED.");
            case "BALANCE_LIMIT" -> problem(HttpStatus.CONFLICT, code, "Credit exceeds the maximum balance.");
            case "INSUFFICIENT_FUNDS" -> problem(HttpStatus.CONFLICT, code, "Debit exceeds the available balance.");
            case "ACCOUNT_SUSPENDED" -> problem(HttpStatus.CONFLICT, code, "Activate the account before posting an operation.");
            case "ACCOUNT_NOT_FOUND" -> unknownAccount();
            default -> problem(HttpStatus.INTERNAL_SERVER_ERROR, "COMMAND_FAILURE", "The command could not be completed.");
        };
    }

    private ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
