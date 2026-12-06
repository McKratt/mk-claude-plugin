---
tags: [java-testing]
plugins: [../../../mk-java]
max_turns: 15
timeout_seconds: 300
allowed_tools: [Skill, Read, Glob, Grep]
---

Clean up this test class so it follows our conventions. Change whatever needs changing. Do not create any file and do
not ask me anything: put the complete test class in your answer.

```java
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private OrderService orderService;

    @Test
    void testFindByIdReturnsOrder() {
        Order order = new Order("123", Status.PENDING);
        Mockito.when(orderRepository.findById("123")).thenReturn(Optional.of(order));

        Optional<Order> result = orderService.findById("123");

        assertTrue(result.isPresent());
        assertEquals(Status.PENDING, result.get().getStatus());
    }

    @Test
    void testShipOrderSavesOrder() {
        Order order = new Order("123", Status.PENDING);
        Mockito.when(orderRepository.findById("123")).thenReturn(Optional.of(order));

        orderService.ship("123");

        Mockito.verify(orderRepository).save(order);
    }

    @Test
    void testFindByIdThrowsOnNull() {
        try {
            orderService.findById(null);
            fail("expected exception");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("id must not be null"));
        }
    }
}
```
