# SQLite Database Design

The app uses two SQLite databases:

## Chat database

File: `duka_support_chat.db`

Table: `chat_messages`

- `account_email` identifies the customer
- `id` identifies a message within the account
- `sender`, `text`, `message_time`, `kind`, and `media_path`
- `is_mine`, `edited`, and `delivery_status`

## Inventory database

File: `duka_support.db`

Tables:

- `products`: product id, name, price, and stock
- `sales`: sale id, product reference, quantity, customer, date, and total

Sales and stock updates run inside a transaction. Legacy SharedPreferences
inventory data is migrated once during the first database use.
