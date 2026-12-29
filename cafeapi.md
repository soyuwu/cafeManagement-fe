# Cafe Management API

Base URL: `http://localhost:8080`

All JSON requests use `Content-Type: application/json`.
All timestamp fields in responses use ISO-8601 UTC timestamps with a `Z` suffix. Report date filters (`YYYY-MM-DD`) are interpreted in the cafe's `Asia/Ho_Chi_Minh` business timezone.

## Session authentication

Login creates a server-side session and returns a `Set-Cookie: JSESSIONID=...; Path=/; HttpOnly; SameSite=Strict` header. Keep this cookie and send it on subsequent requests:

```http
Cookie: JSESSIONID=<session-id-from-login>
X-Cafe-Client: android
```

The session ID is opaque; do not send user IDs as credentials. `X-User-Id` is ignored. Sessions expire after 30 minutes of inactivity. All writes require `X-Cafe-Client: android` as a CSRF defense; this header alone never authenticates a request.

- `GET /api/auth/me`: returns the current UserResponse; 401 for an invalid session or disabled user.
- `POST /api/auth/logout`: invalidates the session and deletes its cookie (204). Repeated logout is allowed.
- `POST /api/auth/register`: same fields as create-user below, but always creates CUSTOMER. Returns 201; login separately afterward.
- Login returns UserResponse with `id`, `fullName`, `role`, etc.; there is no `token` or `userId` field. Each successful login replaces the previous session.

Public reads: `/api/menu`, `/api/menu/**`, `/api/tables/available`. Customer order routes require CUSTOMER. Staff order routes require STAFF or ADMIN. User management, reports, variant management and catalog writes require ADMIN; product availability updates and management-list reads also allow STAFF. Missing session returns 401; insufficient role returns 403.

## Roles

| Role | Meaning |
| --- | --- |
| `CUSTOMER` | Customer ordering at a table |
| `STAFF` | Cashier/barista handling orders and payments |
| `ADMIN` | Manager/owner; may also perform staff actions and view reports |

## Users

### Create user

Requires an ADMIN session. Use `/api/auth/register` for public customer registration.

`POST /api/users` — `201 Created`

```json
{
  "fullName": "Nguyen Van A",
  "phone": "0900000000",
  "email": "a@example.com",
  "password": "secret123",
  "role": "CUSTOMER"
}
```

### List users

`GET /api/users`

### Login

`POST /api/auth/login`

```json
{
  "email": "a@example.com",
  "password": "secret123"
}
```

Invalid credentials return `401 Unauthorized`.

## Categories

### Create category

`POST /api/categories` — `201 Created`

```json
{
  "name": "Coffee",
  "sortOrder": 1,
  "isActive": true
}
```

### List categories

`GET /api/categories`

### Customer menu categories

`GET /api/menu/categories`

Only active categories are returned.

## Products

### Create product

`POST /api/products` — `201 Created`

```json
{
  "categoryId": 1,
  "name": "Milk coffee",
  "description": "Vietnamese coffee with condensed milk",
  "imageUrl": "https://example.com/milk-coffee.jpg",
  "sortOrder": 10,
  "isAvailable": true,
  "isActive": true
}
```

### List products

`GET /api/products`

Each product includes its integer `sortOrder` (defaults to 0 on creation), its `variants` and `minPrice`, the lowest price among its active variants. Products with no active variants have `minPrice: null`.

### Customer menu products

`GET /api/menu/products`

Returns all active products, including sold-out items, in ascending `sortOrder`, then ascending `id`. Each product includes its active variants. The same fields are available in the snapshot's `products` array.

| Menu display or action | Fields to use |
| --- | --- |
| Show a starting price before size selection | Use `product.minPrice`, the lowest active variant price. |
| Choose a size | List each `variant.size` with its `variant.price`. Show the selected variant's price after selection. |
| Add to an order | Send `product.id` as `productId` and the selected `variant.id` as `variantId`. |
| Product is sold out | When `isAvailable` is false, keep its sizes and prices visible, show “Sold out” and disable ordering. |
| Product has no active sizes | `variants` is empty and `minPrice` is null. Omit the starting price and disable ordering. |

### Menu snapshot and availability polling

When opening the full menu, Compose needs just one request to `GET /api/menu`. It returns `{"categories": [...], "products": [...]}`, including the sizes and prices needed to render each product. The server reads both lists directly through their services in one read-only transaction. Use `GET /api/menu/categories` or `GET /api/menu/products` when a screen needs only that list. Each standalone endpoint returns the same array and ordering as the corresponding snapshot field.

`GET /api/menu/availability` returns every active product's availability, ordered by product ID. Example response:

```json
[{"productId": 7, "isAvailable": false}, {"productId": 9, "isAvailable": true}]
```

For each menu URL used, cache its body and `ETag` together. On a subsequent GET to that URL, send its tag in `If-None-Match`. A `304 Not Modified` has an empty body, so reuse the cached response. On `200 OK`, replace both the body and the tag.

When polling availability, compare the full set of `productId` values with the product IDs in the displayed snapshot. If a product was added or removed, revalidate `GET /api/menu` with the snapshot's ETag. If the sets match, update each displayed product's availability by ID.

A size or price edit alone leaves the availability response and its ETag unchanged. To refresh prices and sizes, for example when reopening the menu, revalidate `GET /api/menu` even if the last availability poll returned `304`.

### Update product

`PUT /api/products/{id}`

Use the same body as product creation. Supply `sortOrder` to change it or omit it to keep the current value.

### Change availability

`PATCH /api/products/{id}/availability`

```json
{
  "isAvailable": false
}
```

## Tables

### Create table

`POST /api/tables` — `201 Created`

```json
{
  "tableCode": "T01",
  "name": "Table 1"
}
```

### List all tables

`GET /api/tables`

Creating a table returns its initial `AVAILABLE` status. Both list endpoints return an array of the same table objects. For example:

```json
[{"id": 1, "tableCode": "T01", "name": "Table 1", "status": "AVAILABLE"}]
```

### List available tables

`GET /api/tables/available`

Only tables with status `AVAILABLE` appear in this list. Creating an order attached to a table changes its status to `OCCUPIED`. The table returns to `AVAILABLE` only after both serving and payment, or after cancelling an unpaid order. If legacy data contains other outstanding orders for the same table, it stays occupied until all are closed. Migration V3 reconciles existing table states with this rule.

## Product variants and payment methods

| Method | Path | Result |
| --- | --- | --- |
| POST | `/api/products/{productId}/variants` | Create a size and price (`201`) |
| GET | `/api/products/{productId}/variants` | List all sizes, including inactive ones (`200`) |
| PUT | `/api/products/{productId}/variants/{variantId}` | Replace the size, price and active status (`200`) |
| DELETE | `/api/products/{productId}/variants/{variantId}` | Deactivate the variant and retain order history (`204`) |

POST, PUT and DELETE require an active `ADMIN` session. For example, send this body to `POST /api/products/10/variants`. The same fields are accepted by PUT. The price must be positive with at most two decimal places. Both operations default `isActive` to `true`.

```json
{"size": "M", "price": 35000.00}
```

A successful creation returns the saved variant.

```json
{"id": 25, "productId": 10, "size": "M", "price": 35000.00, "isActive": true}
```

Size names are unique within a product, ignoring surrounding whitespace and case. A duplicate returns `409`. To resume selling an inactive size, update its existing variant with PUT. The order API uses the selected variant's stored price.

Payments require an active `payment_methods` row whose `code` matches the request `method`, for example `CASH` or `BANK_TRANSFER`.

## Customer orders

All endpoints in this section require an active `CUSTOMER` session.

### Place an order at a table

`POST /api/orders` — `201 Created`

```http
Cookie: JSESSIONID=<session-id-from-login>
X-Cafe-Client: android
```

```json
{
  "tableId": 5,
  "items": [
    {
      "productId": 12,
      "variantId": 25,
      "quantity": 2,
      "note": "Less ice"
    }
  ],
  "note": "Please serve at the window"
}
```

`variantId` must belong to `productId`. The server obtains the price from the active variant, calculates `subtotal` and `totalAmount`, and sets `orderSource` to `CUSTOMER_APP`, `orderStatus` to `PENDING`, and `paymentStatus` to `UNPAID`.

### My order history

`GET /api/orders/my`

### Order detail

`GET /api/orders/{id}`

The order must belong to the requesting customer.

### Order status

`GET /api/orders/{id}/status`

## Staff orders

All endpoints in this section require an active `STAFF` or `ADMIN` session.

### Create a counter order

`POST /api/staff/orders` — `201 Created`

```json
{
  "tableId": 5,
  "items": [
    {
      "productId": 12,
      "variantId": 25,
      "quantity": 1,
      "note": "No sugar"
    }
  ],
  "note": "Counter order"
}
```

`tableId` is optional for counter/takeaway orders. The source is recorded as `STAFF`.

### List active work queue

`GET /api/staff/orders`

Returns `PENDING`, `PREPARING`, and `READY` orders plus `SERVED` orders whose payment status is `UNPAID`, oldest first (ID breaks time ties). Paid served orders and cancelled orders are excluded. The staff payment tab filters this list to unpaid, non-cancelled orders.

### Realtime staff order events

Staff clients may open a WebSocket connection to `/ws/staff/orders`. The handshake must include the authenticated `JSESSIONID` cookie. Only active `STAFF` and `ADMIN` sessions may connect; all authorized staff receive events for this single cafe.

When a new order has committed successfully, the server sends this text frame to connected staff clients:

```json
{
  "type": "order.created",
  "orderId": 123,
  "occurredAt": "2026-12-29T15:00:00Z"
}
```

The event is a notification, not the source of truth. Clients refresh `GET /api/staff/orders` after connecting and after receiving `order.created`; they also reconnect and refresh after a dropped connection. Publish only after the order transaction commits. No branch identifier or client-supplied user ID is used.

### View any order detail

`GET /api/staff/orders/{id}`

### Change order status

`PATCH /api/staff/orders/{id}/status`

```json
{
  "status": "PREPARING"
}
```

Allowed transitions are:

```text
PENDING -> PREPARING -> READY -> SERVED
PENDING -> CANCELLED
```

Every successful transition creates an `order_status_histories` record. A paid order cannot be cancelled (409). Serving alone does not release an unpaid table: release requires SERVED + PAID, or cancellation while UNPAID.

### Confirm payment

`POST /api/staff/orders/{id}/payments` — `201 Created`

```json
{
  "method": "CASH",
  "amount": 70000,
  "referenceCode": null
}
```

The amount must exactly equal `totalAmount`; the order must still be `UNPAID`; and the named payment method must be active. The backend writes a successful payment, records the confirming staff member, sets `paymentStatus` to `PAID`, and sets `paidAt` in one transaction.

### List order payments

`GET /api/staff/orders/{id}/payments`

## Admin reports

The admin app connects to `/ws/admin/events` with its authenticated `JSESSIONID` cookie. Only active `ADMIN` sessions may connect. The server broadcasts `admin.data.changed` JSON text events after a committed catalog, staff or report change. The `resource` value is `catalog`, `staff` or `reports`; clients reload the matching REST data and refresh all admin data after reconnecting. Events are invalidation notices, not data snapshots.

All report endpoints require an active `ADMIN` session. Optional date filters use ISO format (`YYYY-MM-DD`) and are inclusive.

### Revenue

`GET /api/admin/reports/revenue?from=2026-01-01&to=2026-01-31`

Returns the count and total of paid orders in the date range.

```json
{
  "paidOrderCount": 24,
  "revenue": 1650000.00
}
```

### Payment summary

`GET /api/admin/reports/payments?from=2026-01-01&to=2026-01-31`

Groups confirmed payments by payment-method code.

### Top products

`GET /api/admin/reports/top-products?from=2026-01-01&to=2026-01-31`

Returns products sold in paid orders, sorted by revenue descending.

## Error responses

The application uses Spring error responses. Typical status codes are:

| Status | Meaning |
| --- | --- |
| `400` | Invalid request fields, unknown status, incompatible variant, or invalid payment amount/method |
| `401` | Invalid login credentials |
| `403` | Wrong role or customer attempting to access another customer's order |
| `404` | Referenced user, order, product, variant, table, or category does not exist |
| `409` | Duplicate category/table, unavailable table/product, duplicate payment, or illegal status transition |


### Checkout invariants

- Recording payment for a CANCELLED order returns 409 without inserting a payment.
- Cancelling an order with payment status other than UNPAID returns 409. Refunds are not implemented.
- Paying before service keeps the table occupied; service after payment releases it. Paying after service releases it immediately, unless another outstanding order occupies the table.
- New order codes use the database ID, formatted as `CF-000001` (six digits minimum), rather than a timestamp. Existing order codes are retained.
- Concurrent updates and idempotency are not addressed by this change.
