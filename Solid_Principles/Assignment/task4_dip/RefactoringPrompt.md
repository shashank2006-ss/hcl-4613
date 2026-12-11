# Refactoring prompt

Introduce a `Notifier` abstraction and inject it into `AlertService` through its constructor. Add a small executable test (or unit test if you add a test framework) with a fake notifier that records the recipient and message, then check the recorded values without sending a real email.
