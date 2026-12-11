# Refactoring prompts

- **LSP:** Restructure `Bird` and its subtypes so code using the shared abstraction never has to call an operation that a valid subtype cannot perform. Try adding a bird that can fly and one that cannot.
- **ISP:** Split `Machine` into smaller capability interfaces so a basic printer only implements operations it supports. Try adding a printer/scanner implementation.
