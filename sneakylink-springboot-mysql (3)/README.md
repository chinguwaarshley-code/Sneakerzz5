# SneakyLink Footwear Platform (Spring Boot + MySQL `shoe_store`)

## 1. Prepare MySQL (`shoe_store`)
Run `sql/01_schema_and_48_shoes.sql` in MySQL Shell (`\sql` mode) to ensure all required tables and 48 seeded shoe models are in place.
If your `orders` table was created earlier without `fulfillment_method`, `fulfillment_schedule`, `payment_method`, or `ready_for_pickup`, run:

```sql
USE shoe_store;
ALTER TABLE orders
  ADD COLUMN fulfillment_method ENUM('delivery', 'pickup') NOT NULL DEFAULT 'delivery',
  ADD COLUMN fulfillment_schedule VARCHAR(160),
  ADD COLUMN payment_method VARCHAR(60),
  MODIFY COLUMN delivery_status ENUM('pending', 'processing', 'out_for_delivery', 'ready_for_pickup', 'delivered', 'cancelled')
    NOT NULL DEFAULT 'pending';
```

## 2. Configure & Run in VS Code
1. Open `sneakylink_project` in **Visual Studio Code** (with the **Extension Pack for Java** and **Spring Boot Extension Pack**).
2. Update `src/main/resources/application.properties` with your MySQL `root` password and desired manager password (`SNEAKYLINK_MANAGER_PASSWORD`, default `SneakyAdmin2026!`).
3. Run `SneakyLinkApplication.java` and open `http://localhost:8080`.
