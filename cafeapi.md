# Cafe Management API

Base URL: `http://localhost:8080`

All JSON requests use `Content-Type: application/json`.

## Temporary identity

The application has login/password validation but does not yet issue JWTs. Endpoints that need an actor use this temporary header:

```http
X-User-Id: 1
```

The backend loads that user and checks its role. A customer cannot read another customer's order; staff actions require `STAFF` or `ADMIN`; reporting requires `ADMIN`.

`POST /api/auth/login` returns the user profile only. Replace `X-User-Id` with an authenticated principal when JWT or session security is implemented.

## Roles

| Role | Meaning |
| --- | --- |
| `CUSTOMER` | Customer ordering at a table |
| `STAFF` | Cashier/barista handling orders and payments |
| `ADMIN` | Manager/owner; may also perform staff actions and view reports |

## Users

### Create user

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

Only tables with status `AVAILABLE` appear in this list. Creating an order attached to a table changes its status to `OCCUPIED`. Serving or cancelling that order returns the table to `AVAILABLE`.

## Product variants and payment methods

| Method | Path | Result |
| --- | --- | --- |
| POST | `/api/products/{productId}/variants` | Create a size and price (`201`) |
| GET | `/api/products/{productId}/variants` | List all sizes, including inactive ones (`200`) |
| PUT | `/api/products/{productId}/variants/{variantId}` | Replace the size, price and active status (`200`) |
| DELETE | `/api/products/{productId}/variants/{variantId}` | Deactivate the variant and retain order history (`204`) |

POST, PUT and DELETE require the `X-User-Id` header of an active `ADMIN`. For example, send this body to `POST /api/products/10/variants`. The same fields are accepted by PUT. The price must be positive with at most two decimal places. Both operations default `isActive` to `true`.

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

All endpoints in this section require an `X-User-Id` for an active `CUSTOMER`.

### Place an order at a table

`POST /api/orders` — `201 Created`

```http
X-User-Id: 12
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

All endpoints in this section require an `X-User-Id` for active `STAFF` or `ADMIN`.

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

Returns `PENDING`, `PREPARING`, and `READY` orders, oldest first.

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

Every successful transition creates an `order_status_histories` record. On `SERVED` or `CANCELLED`, the order table becomes available.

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

All report endpoints require `X-User-Id` for an active `ADMIN`. Optional date filters use ISO format (`YYYY-MM-DD`) and are inclusive.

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
