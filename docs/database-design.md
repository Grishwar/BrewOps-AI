# BrewOps AI – Database Design

## 1. Introduction

BrewOps AI uses PostgreSQL as its primary relational database.

The database is designed to support multiple coffeehouse branches, five user types, customer orders, product management, inventory tracking, business analytics and AI-powered operations.

The database follows relational database principles and uses primary keys, foreign keys, constraints and transactions to maintain data integrity.

## 2. Database Naming Convention

- Table names use lowercase and snake_case.
- Primary keys use `id`.
- Foreign keys use the referenced table name followed by `_id`.
- Monetary values use DECIMAL.
- Dates and timestamps use TIMESTAMP.
- Boolean fields use BOOLEAN.
- Primary keys use BIGINT.

## 3. User and Branch Management

### 3.1 roles

Stores application user roles.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| role_name | VARCHAR(50) | Unique, Not Null |
| description | VARCHAR(255) | Nullable |

Initial roles:

- SUPER_ADMIN
- BRANCH_MANAGER
- STAFF
- BUSINESS_ANALYST
- CUSTOMER

### 3.2 users

Stores customer and employee account information.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| full_name | VARCHAR(150) | Not Null |
| email | VARCHAR(150) | Unique, Not Null |
| password_hash | VARCHAR(255) | Not Null |
| phone | VARCHAR(20) | Nullable |
| role_id | BIGINT | Foreign Key |
| is_active | BOOLEAN | Not Null |
| created_at | TIMESTAMP | Not Null |
| updated_at | TIMESTAMP | Not Null |

### 3.3 branches

Stores coffeehouse branch information.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| branch_code | VARCHAR(30) | Unique |
| branch_name | VARCHAR(150) | Not Null |
| address | TEXT | Not Null |
| city | VARCHAR(100) | Not Null |
| is_active | BOOLEAN | Not Null |
| created_at | TIMESTAMP | Not Null |

### 3.4 branch_staff

Maps employees to their assigned branches.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| user_id | BIGINT | Foreign Key |
| branch_id | BIGINT | Foreign Key |
| assigned_at | TIMESTAMP | Not Null |

A unique constraint on user_id and branch_id prevents duplicate assignments.

Branch managers and staff receive branch assignments through this table.

## 4. Product and Recipe Management

### 4.1 products

Stores products available in the customer menu.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| product_name | VARCHAR(150) | Not Null |
| description | TEXT | Nullable |
| price | DECIMAL(10,2) | Not Null |
| image_url | TEXT | Nullable |
| is_available | BOOLEAN | Not Null |
| created_at | TIMESTAMP | Not Null |

### 4.2 ingredients

Stores raw materials used in product preparation.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| ingredient_name | VARCHAR(150) | Unique |
| unit | VARCHAR(20) | Not Null |
| is_active | BOOLEAN | Not Null |

Examples:

- Coffee beans – grams
- Milk – millilitres
- Sugar – grams
- Chocolate powder – grams

### 4.3 product_recipes

Connects products with their required ingredients.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| product_id | BIGINT | Foreign Key |
| ingredient_id | BIGINT | Foreign Key |
| quantity_required | DECIMAL(12,3) | Not Null |

A product can require multiple ingredients, and an ingredient can be used in multiple products.

A unique constraint on product_id and ingredient_id prevents duplicate recipe entries.

## 5. Order and Payment Management

### 5.1 orders

Stores customer orders.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| order_number | VARCHAR(50) | Unique |
| customer_id | BIGINT | Foreign Key |
| branch_id | BIGINT | Foreign Key |
| total_amount | DECIMAL(12,2) | Not Null |
| order_status | VARCHAR(30) | Not Null |
| created_at | TIMESTAMP | Not Null |
| updated_at | TIMESTAMP | Not Null |

Order statuses:

- PLACED
- CONFIRMED
- PREPARING
- READY
- COMPLETED
- CANCELLED

### 5.2 order_items

Stores individual products belonging to an order.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| order_id | BIGINT | Foreign Key |
| product_id | BIGINT | Foreign Key |
| quantity | INTEGER | Not Null |
| unit_price | DECIMAL(10,2) | Not Null |
| subtotal | DECIMAL(12,2) | Not Null |

The unit_price stores the purchase-time price so that historical orders remain accurate even when product prices change.

### 5.3 payments

Stores payment information.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| order_id | BIGINT | Foreign Key |
| amount | DECIMAL(12,2) | Not Null |
| payment_method | VARCHAR(30) | Not Null |
| payment_status | VARCHAR(30) | Not Null |
| transaction_reference | VARCHAR(100) | Nullable |
| created_at | TIMESTAMP | Not Null |

Initial payment methods will be simulated.

## 6. Inventory Management

### 6.1 branch_inventory

Stores the current ingredient quantity for each branch.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| branch_id | BIGINT | Foreign Key |
| ingredient_id | BIGINT | Foreign Key |
| available_quantity | DECIMAL(12,3) | Not Null |
| minimum_quantity | DECIMAL(12,3) | Not Null |
| updated_at | TIMESTAMP | Not Null |

A unique constraint on branch_id and ingredient_id ensures one inventory balance per ingredient per branch.

### 6.2 inventory_batches

Tracks individual inventory batches and expiry dates.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| branch_id | BIGINT | Foreign Key |
| ingredient_id | BIGINT | Foreign Key |
| batch_number | VARCHAR(50) | Not Null |
| received_quantity | DECIMAL(12,3) | Not Null |
| remaining_quantity | DECIMAL(12,3) | Not Null |
| expiry_date | DATE | Nullable |
| received_at | TIMESTAMP | Not Null |

### 6.3 stock_movements

Maintains a history of stock changes.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| branch_id | BIGINT | Foreign Key |
| ingredient_id | BIGINT | Foreign Key |
| movement_type | VARCHAR(30) | Not Null |
| quantity | DECIMAL(12,3) | Not Null |
| reference_id | BIGINT | Nullable |
| reference_type | VARCHAR(50) | Nullable |
| recorded_by | BIGINT | Foreign Key |
| created_at | TIMESTAMP | Not Null |

Movement types:

- PURCHASE
- ORDER_CONSUMPTION
- WASTAGE
- TRANSFER_IN
- TRANSFER_OUT
- ADJUSTMENT

### 6.4 wastage_logs

Records wasted ingredients.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| branch_id | BIGINT | Foreign Key |
| ingredient_id | BIGINT | Foreign Key |
| quantity | DECIMAL(12,3) | Not Null |
| reason | VARCHAR(255) | Not Null |
| recorded_by | BIGINT | Foreign Key |
| created_at | TIMESTAMP | Not Null |

### 6.5 stock_transfers

Stores stock transfer requests between branches.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| source_branch_id | BIGINT | Foreign Key |
| destination_branch_id | BIGINT | Foreign Key |
| requested_by | BIGINT | Foreign Key |
| approved_by | BIGINT | Nullable Foreign Key |
| transfer_status | VARCHAR(30) | Not Null |
| created_at | TIMESTAMP | Not Null |

Source and destination branch IDs must be different.

### 6.6 stock_transfer_items

Stores the ingredients included in each transfer.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| transfer_id | BIGINT | Foreign Key |
| ingredient_id | BIGINT | Foreign Key |
| quantity | DECIMAL(12,3) | Not Null |

## 7. Customer Management

### 7.1 customer_rewards

Stores customer reward balances.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| customer_id | BIGINT | Unique Foreign Key |
| points_balance | INTEGER | Not Null |
| updated_at | TIMESTAMP | Not Null |

### 7.2 reward_transactions

Tracks reward points earned and redeemed.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| customer_id | BIGINT | Foreign Key |
| order_id | BIGINT | Nullable Foreign Key |
| points | INTEGER | Not Null |
| transaction_type | VARCHAR(20) | Not Null |
| created_at | TIMESTAMP | Not Null |

### 7.3 feedback

Stores customer feedback and ratings.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| customer_id | BIGINT | Foreign Key |
| branch_id | BIGINT | Foreign Key |
| order_id | BIGINT | Nullable Foreign Key |
| rating | INTEGER | Not Null |
| comments | TEXT | Nullable |
| created_at | TIMESTAMP | Not Null |

## 8. AI and Intelligence Management

### 8.1 demand_forecasts

Stores AI-generated demand predictions.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| branch_id | BIGINT | Foreign Key |
| product_id | BIGINT | Nullable Foreign Key |
| ingredient_id | BIGINT | Nullable Foreign Key |
| predicted_quantity | DECIMAL(12,3) | Not Null |
| forecast_date | DATE | Not Null |
| model_version | VARCHAR(50) | Nullable |
| created_at | TIMESTAMP | Not Null |

Each forecast should identify whether it concerns a product or an ingredient.

### 8.2 anomaly_flags

Stores detected business anomalies.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| branch_id | BIGINT | Foreign Key |
| anomaly_type | VARCHAR(50) | Not Null |
| description | TEXT | Not Null |
| severity | VARCHAR(20) | Not Null |
| detected_at | TIMESTAMP | Not Null |
| is_resolved | BOOLEAN | Not Null |

### 8.3 alerts

Stores operational notifications.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| branch_id | BIGINT | Foreign Key |
| alert_type | VARCHAR(50) | Not Null |
| message | TEXT | Not Null |
| severity | VARCHAR(20) | Not Null |
| is_read | BOOLEAN | Not Null |
| created_at | TIMESTAMP | Not Null |

### 8.4 copilot_audit_logs

Maintains audit information about AI Copilot interactions.

| Column | Data Type | Constraint |
|---|---|---|
| id | BIGINT | Primary Key |
| user_id | BIGINT | Foreign Key |
| branch_id | BIGINT | Nullable Foreign Key |
| question | TEXT | Not Null |
| response_summary | TEXT | Nullable |
| created_at | TIMESTAMP | Not Null |

Sensitive information should not be stored unnecessarily in AI audit records.

## 9. Important Database Relationships

1. One role can be assigned to many users.
2. One user can have multiple branch assignments.
3. One branch can employ multiple users.
4. One branch can receive multiple orders.
5. One customer can place multiple orders.
6. One order can contain multiple order items.
7. One product can contain multiple ingredients.
8. One ingredient can belong to multiple product recipes.
9. One branch can maintain multiple inventory records.
10. One ingredient can have inventory records across multiple branches.
11. One order can have multiple payment attempts.
12. One branch can generate multiple alerts and forecasts.
13. One stock transfer can contain multiple ingredients.

## 10. Database Integrity Rules

- Every table must have a primary key.
- Foreign keys must reference valid records.
- Email addresses must be unique.
- Product prices must not be negative.
- Ingredient quantities must not be negative.
- Inventory balances must not become negative.
- Order quantities must be greater than zero.
- Stock movements must be recorded for inventory changes.
- Order processing and inventory deductions must use database transactions.
- Stock deduction must not happen twice for the same order item.
- Stock transfers must record both outgoing and incoming movements.
- Completed financial records must preserve historical prices.

## 11. Indexing Strategy

Indexes will be created on frequently queried fields.

Examples:

- users.email
- branches.branch_code
- orders.customer_id
- orders.branch_id
- orders.created_at
- order_items.order_id
- branch_inventory.branch_id
- stock_movements.ingredient_id
- demand_forecasts.forecast_date

Unique constraints will also create the necessary unique indexes.

## 12. Future Database Enhancements

- Audit history for sensitive operations.
- Order status history.
- More detailed payment reconciliation.
- Inventory reservation management.
- Forecast evaluation history.
- Database backup and recovery strategy.

## 13. Conclusion

The BrewOps AI database is designed to support customer ordering, multi-branch operations, inventory management, business analytics and AI-powered intelligence.

PostgreSQL provides the relational data foundation for the Spring Boot backend and Python AI service.