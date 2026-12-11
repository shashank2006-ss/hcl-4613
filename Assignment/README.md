# SOLID Refactoring Lab — Part A

These Java examples are intentionally written with design problems. Refactor each task yourself; the starter code does not include completed solutions.

## Open and run

Open this `Assignment` directory as a project in IntelliJ IDEA, or open `pom.xml` and import it as a Maven project. Java 17 or newer is required; there are no external library dependencies. The `Assignment` directory is the source root, and each task folder is a Java package.

From this directory, compile all tasks with:

```sh
mvn compile
```

Run any task's example with the matching main class:

```sh
mvn exec:java -Dexec.mainClass=task1_srp.UserService
mvn exec:java -Dexec.mainClass=task2_ocp.ShippingCostCalculator
mvn exec:java -Dexec.mainClass=task4_dip.AlertService
```

Task 3 currently has no `main` method; run its classes from IntelliJ or add a small driver while practicing.

## Tasks

1. **SRP — UserService:** Split validation, persistence, and email responsibilities into focused collaborators. Keep behavior the same.
2. **OCP — Shipping:** Replace the shipping type conditional with an extensible strategy/interface design. Add a new shipping rule without editing existing shipping classes.
3. **LSP + ISP — Bird and Machine:** Make the examples safe for substitutability and avoid forcing implementations to support operations they cannot perform.
4. **DIP — Notifier:** Make notification behavior a constructor-injected dependency, then write a small test using a fake notifier.

Compile/run the small `main` methods as a quick manual check. For submission, commit each task separately and include one sentence in that task's commit message naming the principle applied. The starter directory itself is not a solution.
