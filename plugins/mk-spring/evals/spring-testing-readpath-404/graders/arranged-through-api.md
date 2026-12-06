---
type: llm
---
The answer passes only if all of these hold:
1. The test of `GET /api/orders/{id}` for an existing order creates that order through the application's own
   `POST /api/orders` call (with `RestTestClient`), then reads the id from the `Location` header or the response body.
2. It does not insert the order with `JdbcTemplate`, a repository or an `EntityManager` to prepare the data of the GET
   test (`JdbcTemplate` is acceptable only to clean tables or to assert stored state).
3. A test requests an unknown id and asserts a 404 status.
