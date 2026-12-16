# Working on Living Villages

- Read the relevant parts of the [game design document](docs/GDD.md) and [roadmap](docs/ROADMAP.md) before you change the project.
- Use the roadmap to understand the plan. Work only on the task the user asked for.
- Keep open questions and proposed choices separate from agreed rules.
- Write the README, these instructions, and the changelog in simple English. Keep the two design files in Russian.
- Check your changes before you finish. For documentation, check links, lists, and tables. For code, run the relevant tests when available.

## Write clear code

- Use clear names and keep functions short and focused.
- Follow object-oriented programming (OOP). Keep related data and behavior together. Keep internal state private and let the object check changes to it.
- Prefer composition when sharing behavior. Use inheritance only when the new class can take the place of its parent.
- Use a design pattern only when it solves a specific problem and makes the code easier to understand, change, or test. Keep the simpler solution if the pattern adds no clear benefit.

### Follow SOLID

- **Single responsibility** — Give each class one main job and one reason to change.
- **Open/closed** — Make it easy to add new behavior without rewriting existing logic.
- **Liskov substitution** — A subclass must keep the promises of its parent. Code that uses the parent must also work with the subclass.
- **Interface segregation** — Keep interfaces small so callers depend only on the methods they use.
- **Dependency inversion** — Keep game rules independent of technical details. For example, let game rules use a storage interface and pass in the storage implementation.

### Document public code in Russian

Write a documentation comment in Russian directly above every public declaration listed below. Use Javadoc for Java code.

- For every public class and interface, explain its purpose and responsibilities.
- For every public function, method, and constructor, explain what it does. Describe parameters, return values, side effects, and errors when they apply.
- For every public variable, field, and constant, explain what it represents. Include units and valid ranges when they apply.

Keep comments up to date when the code changes.

## Record every change

Update [CHANGELOG.md](CHANGELOG.md) in the same set of changes as every project edit. Include code, tests, settings, and documentation, even for small fixes.

Use the current date in YYYY-MM-DD format. Put the newest date first. If the date already exists, add bullets under it. Describe what changed and how it affects the project. Keep earlier entries and list only work that is complete.
