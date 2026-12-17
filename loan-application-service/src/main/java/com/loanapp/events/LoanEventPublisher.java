package com.loanapp.events;

/**
 * Sends loan events to the outside world. LoanApplicationService uses this interface only,
 * so it doesn't know Kafka exists (same idea as UserLookup). KafkaLoanEventPublisher implements it.
 */
public interface LoanEventPublisher {

    void publish(LoanStatusChangedEvent event);
}
