---
name: java25
description: Use when writing, reviewing, or modelling general-purpose Java 25 code (records, sealed types, pattern matching, switch expressions, streams and gatherers, virtual threads, scoped values, JSpecify nullability), for domain classes, utilities and standalone Java. Uses final language features only, never preview or incubator ones. Framework wiring (Spring, Helidon) is out of scope here and lives in the other mk plugins, tests in the java-testing skill.
---

# Java 25

Language and library rules for plain Java 25 code: how to model data, closed hierarchies, concurrency and nullability
with the features that are final in 25. It says nothing about how a framework wires an application: that is in the
`mk-spring` and `mk-helidon` plugins. Tests are covered by the `java-testing` skill.

## Preview and Incubator Policy

**Preview and incubator features are UNAUTHORIZED** unless the user explicitly asks for one. Never use
`--enable-preview` or incubator modules.

This means the following are forbidden regardless of how useful they appear:
- Any API or language feature gated behind `--enable-preview`
- Any `jdk.incubator.*` module (for example `jdk.incubator.vector`)
- Compiler warnings about preview usage are a hard stop: rewrite without them

Only use features that shipped as **final** (no flags required). The sections below cover exactly those features
available unconditionally in Java 25. Still preview in Java 25, so not to be used: structured concurrency
(`StructuredTaskScope`, JEP 505) and primitive types in patterns (JEP 507).

---

## Data Modelling: Records

Use `record` for immutable data carriers. Records give you constructor, accessors, `equals`, `hashCode`, and `toString` for free.

```java
public record OrderLine(String itemId, int quantity, Money unitPrice) {

    // Compact canonical constructor: validate here
    public OrderLine {
        Objects.requireNonNull(itemId, "itemId must not be null");
        if (quantity <= 0) throw new IllegalArgumentException("quantity must be positive");
    }

    // Derived calculation: plain method on a record
    public Money subtotal() {
        return unitPrice.multiply(quantity);
    }
}
```

**Rules:**
- Records are `final`: do not extend them.
- Put validation in the compact canonical constructor, not a factory method, unless you need a different name.
- Prefer records for DTOs, value objects, and anything that is structurally equal by all its fields.
- Do not add setters or mutable state: if you need mutation, use a plain class (this includes types a framework must
  proxy or populate by mutation, such as JPA entities).

---

## Type Hierarchies: Sealed Classes

Use `sealed` to model closed sets of types. Combine with `record` for variants, `final class` for non-data variants.

```java
public sealed interface Shape
        permits Shape.Circle, Shape.Rectangle, Shape.Triangle {

    record Circle(double radius) implements Shape {}
    record Rectangle(double width, double height) implements Shape {}
    record Triangle(double base, double height) implements Shape {}
}
```

The compiler enforces exhaustiveness in switch expressions: no `default` is needed when all permits are covered, and
adding a variant later turns every switch that forgot it into a compile error. So do not add a `default` to such a switch.

```java
double area(Shape shape) {
    return switch (shape) {
        case Shape.Circle(var r)             -> Math.PI * r * r;
        case Shape.Rectangle(var w, var h)   -> w * h;
        case Shape.Triangle(var b, var h)    -> 0.5 * b * h;
    };
}
```

---

## Pattern Matching

### `instanceof` patterns (Java 16)

```java
// Old
if (obj instanceof String) {
    String s = (String) obj;
    System.out.println(s.length());
}

// Java 25
if (obj instanceof String s) {
    System.out.println(s.length());
}
```

### Switch with patterns (Java 21)

```java
String describe(Object obj) {
    return switch (obj) {
        case Integer i when i < 0  -> "negative int: " + i;
        case Integer i             -> "non-negative int: " + i;
        case String s              -> "string of length " + s.length();
        case null                  -> "null";
        default                    -> "other: " + obj.getClass().getSimpleName();
    };
}
```

### Record patterns (Java 21)

Destructure records directly in patterns:

```java
record Point(int x, int y) {}

String quadrant(Object obj) {
    return switch (obj) {
        case Point(int x, int y) when x >= 0 && y >= 0 -> "Q1";
        case Point(int x, int y) when x < 0  && y >= 0 -> "Q2";
        case Point(int x, int y) when x < 0  && y < 0  -> "Q3";
        case Point(int x, int y)                        -> "Q4";
        default -> "not a point";
    };
}
```

### Unnamed patterns and variables (Java 22)

Use `_` for pattern components you do not need and for variables whose value is intentionally discarded:

```java
// Ignore record components you don't need
if (obj instanceof Point(int x, _)) {
    System.out.println("x = " + x);
}

// Discard loop variable
for (var _ : list) count++;

// Discard try-with-resources variable
try (var _ = SomeCloseable.open()) {
    doWork();
}
```

> **Not available:** primitive types in patterns (JEP 507) is still a preview feature in Java 25.
> Patterns match reference types only. Match on the boxed type (`case Integer i`) and let unboxing
> happen in the body.

---

## Switch Expressions (Java 14)

Always use arrow-form `->` for switch expressions to avoid fall-through bugs:

```java
// Expression: returns a value
int numLetters = switch (day) {
    case MONDAY, FRIDAY, SUNDAY -> 6;
    case TUESDAY                -> 7;
    case THURSDAY, SATURDAY     -> 8;
    case WEDNESDAY              -> 9;
};

// With a block: use yield
int score = switch (grade) {
    case 'A' -> 100;
    case 'B' -> {
        var bonus = computeBonus();
        yield 80 + bonus;
    }
    default -> 0;
};
```

---

## Text Blocks (Java 15)

Use `"""` for multi-line strings. The closing `"""` controls indentation stripping:

```java
String json = """
        {
            "orderId": "%s",
            "status": "PENDING"
        }
        """.formatted(orderId);

String sql = """
        SELECT id, status, created_at
          FROM orders
         WHERE status = :status
        """;
```

**Rules:**
- Opening `"""` must be followed by a newline. `String s = """text""";` does not compile.
- Indentation is stripped up to the column of the closing `"""`.
- Use `\` at end of line to suppress the trailing newline.
- Prefer text blocks over string concatenation for any multi-line content.

---

## Flexible Constructor Bodies (final in Java 25)

Statements may now appear **before** `this(...)` or `super(...)`. Use this to validate arguments
before the superclass constructor runs, instead of validating after the fact or in a static factory.

```java
public class ValidatedOrder extends BaseOrder {

    private final List<OrderLine> lines;

    public ValidatedOrder(String id, List<OrderLine> lines) {
        // Prologue: runs before super(); cannot read instance fields yet
        Objects.requireNonNull(id, "id must not be null");
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("order must have at least one line");
        }

        super(id);              // no longer required to be the first statement
        this.lines = List.copyOf(lines);
    }
}
```

**Rules:**
- The prologue may assign the fields of the class being constructed but may not read `this`: no reading of instance
  fields, no instance methods.
- Use it for argument validation and argument transformation, nothing else.

---

## Module Import Declarations (final in Java 25)

`import module M;` imports every package exported by module `M` (transitively). Useful in scripts
and small programs; **avoid it in production code**, where explicit imports document dependencies.

```java
import module java.base;   // java.util, java.io, java.util.stream, ... all in scope

var names = List.of("a", "b").stream().map(String::toUpperCase).toList();
```

If two imported modules export the same simple name, resolve the ambiguity with a normal
single-type import: it takes precedence.

---

## Compact Source Files and Instance Main Methods (final in Java 25)

A source file may omit the enclosing class and the `String[] args` parameter. Use for scripts and
throwaway programs only: anything that lives in a real codebase gets a normal class.

```java
// Hello.java: run directly with `java Hello.java`
void main() {
    IO.println("hello");
}
```

`IO.println` / `IO.readln` come from `java.lang.IO`, a class of `java.lang`: it is available in every source file,
not only in compact ones (where it still has to be called as `IO.println`).

---

## `var` (Java 10)

Use `var` for local variables when the type is clear from the right-hand side:

```java
// Good: type obvious from constructor / factory
var order = new Order("id-1", Status.PENDING);
var lines = new ArrayList<OrderLine>();
var map = Map.of("a", 1, "b", 2);

// Good: in for-each loops
for (var line : order.lines()) {
    process(line);
}

// Avoid: type not clear from right-hand side
var x = compute();          // what does compute() return?
var result = service.get(); // opaque
```

**Rules:**
- `var` is a local-variable type inference keyword, not a dynamic type. The type is still static and fixed at compile time.
- Do not use `var` for fields, parameters, or return types: only local variables and for-each iteration variables.

---

## Collections

### Immutable factory methods (Java 9+)

```java
var list  = List.of("a", "b", "c");         // immutable
var set   = Set.of(1, 2, 3);                // immutable
var map   = Map.of("k1", 1, "k2", 2);      // immutable
var entry = Map.entry("key", "value");
```

For copies from existing collections:

```java
var copy = List.copyOf(existingList);    // immutable snapshot
var mapCopy = Map.copyOf(existingMap);
```

`Map.of` / `Map.copyOf` / `Set.of` do not keep insertion order. When the order matters (for example "list in
insertion order"), keep a `LinkedHashMap` internally and hand out `List.copyOf(map.values())`.

### Sequenced collections (Java 21)

`SequencedCollection`, `SequencedSet`, and `SequencedMap` give consistent first/last access across `List`, `LinkedHashSet`, `LinkedHashMap`, etc.:

```java
SequencedCollection<String> items = new ArrayList<>(List.of("a", "b", "c"));
String first = items.getFirst();
String last  = items.getLast();
items.addFirst("z");
items.addLast("w");
SequencedCollection<String> reversed = items.reversed();
```

Use `SequencedCollection` / `SequencedMap` as parameter types when you care about order and first/last access.

---

## Streams and Gatherers (Java 24)

### Standard stream operations

```java
var totals = orders.stream()
        .filter(o -> o.status() == Status.PENDING)
        .map(Order::totalAmount)
        .reduce(Money.ZERO, Money::add);

var byStatus = orders.stream()
        .collect(Collectors.groupingBy(Order::status));
```

### Stream Gatherers (Java 24): `Stream.gather(Gatherer)`

Gatherers are custom intermediate operations. Use built-in gatherers from `java.util.stream.Gatherers`:

```java
import java.util.stream.Gatherers;

// windowFixed: consecutive NON-overlapping windows; a short final window is emitted
List<List<Integer>> windows = Stream.of(1, 2, 3, 4, 5)
        .gather(Gatherers.windowFixed(3))
        .toList();
// [[1,2,3], [4,5]]

// windowSliding: OVERLAPPING windows, advancing one element at a time
List<List<Integer>> sliding = Stream.of(1, 2, 3, 4, 5)
        .gather(Gatherers.windowSliding(2))
        .toList();
// [[1,2], [2,3], [3,4], [4,5]]

// fold: like reduce, but as a gatherer; emits exactly ONE element, the final accumulator
List<Integer> total = Stream.of(1, 2, 3, 4)
        .gather(Gatherers.fold(() -> 0, Integer::sum))
        .toList();
// [10]

// scan: emit each intermediate accumulator state (this is the "running totals" one)
List<Integer> running = Stream.of(1, 2, 3, 4)
        .gather(Gatherers.scan(() -> 0, Integer::sum))
        .toList();
// [1, 3, 6, 10]

// mapConcurrent: concurrent mapping on virtual threads, preserving encounter order
List<Result> results = items.stream()
        .gather(Gatherers.mapConcurrent(4, this::fetchRemote))
        .toList();
```

---

## Concurrency: Virtual Threads (Java 21)

Virtual threads are cheap, blocking-friendly threads managed by the JVM. Use them for I/O-bound work.

```java
// One virtual thread per task
try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
    executor.submit(() -> fetchFromDatabase(id));
    executor.submit(() -> callExternalService(url));
}
```

### Parallel subtasks: virtual-thread executor

> **Not available:** Structured Concurrency (`StructuredTaskScope`, JEP 505) is still a preview
> feature in Java 25. Do not use it. Its API has also changed shape repeatedly across previews, so
> code written against an older preview will not compile on 25.

For a fan-out where every subtask must succeed, submit the subtasks to a virtual-thread executor in a
try-with-resources block and read the results with `Future.get()`: the block cannot exit until every task has
finished, and a failure surfaces from `get()` wrapped in an `ExecutionException`.

```java
record UserProfile(User user, List<Order> orders) {}

UserProfile loadProfile(String userId) throws InterruptedException, ExecutionException {
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
        var user   = executor.submit(() -> userRepository.findById(userId));
        var orders = executor.submit(() -> orderRepository.findByUser(userId));

        return new UserProfile(user.get(), orders.get());   // a failure of either propagates from here
    }
}
```

For a homogeneous list of tasks, `executor.invokeAll(tasks)` waits for all of them and returns their `Future`s.

**Rules:**
- Always use try-with-resources: closing the executor waits for the tasks it owns.
- Unlike `StructuredTaskScope`, nothing cancels the sibling tasks when one fails: they run to completion before the
  block exits. Keep subtasks short or give the blocking calls timeouts, and let the failure propagate; never swallow
  it or replace it with a default value.
- One executor per fan-out. Do not share a long-lived executor across unrelated call sites; virtual
  threads are cheap enough that creating one per operation is the right default. A framework-managed executor
  injected for fire-and-forget work is fine (see the `hexagonal-spring` skill of the `mk-spring` plugin).
- Reach for `CompletableFuture` only when you genuinely need composition (`thenCombine`,
  `allOf`) rather than a simple wait-for-all.

### Scoped Values (final in Java 25)

Scoped values are an immutable, thread-safe alternative to `ThreadLocal`: prefer them for passing contextual data (request context, user identity, trace IDs) through a call stack without parameter drilling.

```java
public static final ScopedValue<RequestContext> REQUEST_CONTEXT = ScopedValue.newInstance();

// Bind before entering the scope
ScopedValue.where(REQUEST_CONTEXT, new RequestContext(traceId, userId))
           .run(() -> handleRequest(request));

// Read anywhere in the call stack within the scope
RequestContext ctx = REQUEST_CONTEXT.get();
```

**Rules:**
- Declare `ScopedValue` as `public static final` (or `private static final` when it does not leave its class).
- Values are bound for the duration of a `run` / `call` block: they cannot be reassigned mid-scope.
- A binding is **not** inherited by tasks submitted to an executor (only `StructuredTaskScope`, a preview API, does
  that): read the value in the calling thread and pass it to the task as an argument or a captured variable.
- Prefer `ScopedValue` over `ThreadLocal` for any new code: `ThreadLocal` is mutable, and a value that is never
  removed leaks across the tasks that reuse a thread.

---

## Nullability: JSpecify

Use `@NullMarked`, through a `package-info.java`, on the packages that hold your own model and ports (domain and
application). Everything is then non-null unless annotated `@Nullable`. On a standalone class, `@NullMarked` on the class works too.

```java
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class CustomerService {

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    // Return type is non-null by @NullMarked default
    public Customer findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }

    // Domain-facing lookup of an absent value: Optional, not null
    public Optional<Customer> findByEmail(String email) {
        return repository.findByEmail(email);
    }

    // @Nullable only where null genuinely crosses the boundary (here: a customer may have no phone number on file)
    public @Nullable String phoneOf(Customer customer) {
        return customer.phone();
    }
}
```

**Rules:**
- Never return `null` from a method not annotated `@Nullable`: use `Optional<T>` for absent values.
- Prefer `Optional<T>` as a return type on domain-facing methods; reserve `@Nullable` for adapters and interop code where callers expect null checks.
- Do not use another library's annotations as the nullness contract (`@NonNull` / `@NotNull` from `javax`,
  `jakarta`, `org.springframework.lang` or Lombok): use JSpecify only.

---

## What NOT to Do

**Language features:**
- Do not use `--enable-preview`: all features used must be final with no flags
- Do not use any `jdk.incubator.*` module
- Do not use classic C-style `switch` statements with fall-through: use switch expressions (`->` form)
- Do not add a `default` branch to a switch over a sealed type: let the compiler check exhaustiveness
- Do not cast with `(Type) obj` when pattern matching `instanceof` is available
- Do not leave unnamed loop/catch variables as named `_unused`, `ignored`, etc.: use the `_` unnamed variable

**Data modelling:**
- Do not use `class` for pure data carriers: use `record`
- Do not add `equals`/`hashCode`/`toString` manually to records: they are generated from components
- Do not add mutable fields or setters to records

**Collections:**
- Do not use `Arrays.asList(...)`: use `List.of(...)` for immutable lists or `new ArrayList<>(List.of(...))` for mutable ones
- Do not use `Collections.unmodifiableList(...)`: use `List.copyOf(...)` instead

**Concurrency:**
- Do not use `ThreadLocal` for new code: use `ScopedValue`
- Do not size thread pools manually for I/O-bound tasks: use virtual threads
- Do not use `StructuredTaskScope`: it is still preview in Java 25; use a virtual-thread executor

**Nullability:**
- Do not return `null` from non-`@Nullable` methods: use `Optional<T>`
- Do not use `@NonNull` / `@NotNull` from javax, jakarta, Spring or Lombok: use JSpecify only
- Do not leave the packages of your own model and ports (domain, application) without `@NullMarked`

## Source

Ported from `skills/java25/SKILL.md` in McKratt/claude-skills. Feature status checked against JDK 25: scoped values
(JEP 506), flexible constructor bodies (JEP 513), module imports (JEP 511) and compact source files (JEP 512) are
final; structured concurrency (JEP 505) and primitive patterns (JEP 507) are still preview.
