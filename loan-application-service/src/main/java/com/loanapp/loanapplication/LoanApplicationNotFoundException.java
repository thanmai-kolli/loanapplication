package com.loanapp.loanapplication;

public class LoanApplicationNotFoundException extends RuntimeException {

    public LoanApplicationNotFoundException(long id) {
        super("No loan application found with ID " + id);
    }
}
