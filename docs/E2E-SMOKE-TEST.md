E2E Smoke Test (Gateway + Microservices)

Prerequisites
- Docker Desktop running
- Optional: create `.env` from `.env.example` and set a strong `SECURITY_JWT_SECRET`

Start the full stack
- Windows PowerShell / Bash:
  - `docker compose -f .\E-CommerceAuctionSystem-master\docker-compose.microservices.yml up --build`
  - App URL: `http://localhost:8080`

1) Sign up and obtain a JWT
- Request (through gateway):
  - `curl -s -X POST http://localhost:8080/api/auth/signup -H "Content-Type: application/json" -d "{\"username\":\"user1\",\"password\":\"Pass12345!\",\"firstName\":\"Alice\",\"lastName\":\"Doe\",\"street\":\"Main\",\"streetNumber\":123,\"city\":\"Toronto\",\"country\":\"CA\",\"postalCode\":\"M1A1A1\"}"`
- Response contains `token`. Save it to an env var:
  - PowerShell: `$env:TOKEN = (curl -s http://localhost:8080/api/auth/signin -H 'Content-Type: application/json' -d '{"username":"user1","password":"Pass12345!"}' | ConvertFrom-Json).token`
  - Bash: `TOKEN=$(curl -s http://localhost:8080/api/auth/signin -H 'Content-Type: application/json' -d '{"username":"user1","password":"Pass12345!"}' | jq -r .token)`

2) Create an item (Catalogue service)
- Example FORWARD auction ending in ~1 day:
  - `curl -s -X POST http://localhost:8080/api/catalogue/items -H "Authorization: Bearer %TOKEN%" -H "Content-Type: application/json" -d "{\"itemName\":\"Test Watch\",\"itemDescription\":\"Sample item\",\"startingPrice\":100,\"reservePrice\":80,\"auctionType\":\"FORWARD\",\"endTime\":\"2030-01-01T12:00\"}"`
  - PowerShell uses `$env:TOKEN` (replace `%TOKEN%` with `$env:TOKEN`).

3) List items and pick the ID
- `curl -s -H "Authorization: Bearer $env:TOKEN" http://localhost:8080/api/catalogue/items`
- Note the `id` of your item.

4) Place a bid (Auction service)
- `curl -s -X POST http://localhost:8080/api/auctions/{ID}/bids -H "Authorization: Bearer $env:TOKEN" -H "Content-Type: application/json" -d "{\"username\":\"user1\",\"amount\":120}"`
- Check status: `curl -s -H "Authorization: Bearer $env:TOKEN" http://localhost:8080/api/auctions/{ID}/status`

5) Or buy a Dutch auction immediately
- Create a DUTCH item (reservePrice <= startingPrice) and then:
  - `curl -s -X POST http://localhost:8080/api/auctions/{ID}/buy -H "Authorization: Bearer $env:TOKEN" -H "Content-Type: application/json" -d "{\"username\":\"user1\",\"amount\":0}"`

6) Create a payment (Payment service)
- Use the winning item ID and an amount (e.g., the currentPrice from status):
  - `curl -s -X POST http://localhost:8080/api/payments -H "Authorization: Bearer $env:TOKEN" -H "Content-Type: application/json" -d "{\"itemId\":{ID},\"amount\":120,\"cardHolderName\":\"Alice Doe\",\"cardNumber\":\"4111111111111111\",\"cardExpiry\":\"12/30\",\"cvv\":\"123\",\"expedite\":false}"`
- Response contains `id` (payment id).

7) Fetch the payment receipt
- `curl -s -H "Authorization: Bearer $env:TOKEN" http://localhost:8080/api/payments/{paymentId}`

UI Flow (Monolith UI)
- You can still use server-rendered pages served by the monolith (through the gateway):
  - `/signup`, `/signin`, `/catalogue`, `/auction/{id}`, `/payment`, `/payment/receipt/{id}`
- Note: UI pages operate against the monolith’s database; microservice APIs are separate and accessed under `/api/**`.

Troubleshooting
- 401 Unauthorized on `/api/**`: ensure you’re sending `Authorization: Bearer <token>` and the gateway env `GATEWAY_JWT_ENFORCE` is not set to `false` unless you intend to test anonymously.
- DB readiness: the compose file includes health checks; wait until containers are healthy.

