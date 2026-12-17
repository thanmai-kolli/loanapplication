package com.loanapp;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Checks the module rules inside loan-application-service on every test run (no database, no Spring context):
 *  - every direct sub-package of com.loanapp is a module: common, events, loanapplication, userclient
 *  - a module may use only another module's top-level package (its API)
 *  - modules must not depend on each other in a circle
 * Services are separate apps now, but the code inside each one should still be cleanly split.
 */
class ModularityTests {

    private final ApplicationModules modules = ApplicationModules.of(LoanServiceApplication.class);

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
