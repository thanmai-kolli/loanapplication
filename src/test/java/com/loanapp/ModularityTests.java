package com.loanapp;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Checks the modular monolith's rules on every test run (no database, no Spring context):
 *  - every direct sub-package of com.loanapp is a module: common, user, loanapplication
 *  - a module may use only another module's top-level package (its API), never its
 *    sub-packages: the loan module can use com.loanapp.user.UserLookup, but not
 *    com.loanapp.user.internal.UserRepository
 *  - modules must not depend on each other in a circle
 * Try it: import UserRepository in LoanApplicationService and run this test.
 */
class ModularityTests {

    private final ApplicationModules modules = ApplicationModules.of(LoanAppApplication.class);

    @Test
    void modulesOnlyUseEachOthersPublicApi() {
        modules.verify();
    }

    @Test
    void printModules() {
        // Prints each module, its API types and what it depends on, in the test output.
        modules.forEach(System.out::println);
    }
}
