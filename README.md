# WealthWise

WealthWise is an investment portfolio management system designed with a **Domain-Driven Design (DDD)** approach.
This system allows you to record various financial events (Buy, Sale, Capital Raise, Stock Rights, etc.) and track the portfolio and cash balance in real time.

---

## 📌 Features

* Portfolio management for users
* Record and process financial actions:

  * Deposit
  * Withdrawal
  * Buy
  * Sale
  * Dividend
  * Capital Raise (including stock rights allocation)
  * Stock Right Usage (convert rights into main shares)
* Automatic calculation of:

  * Cash balance changes
  * Securities volume changes
  * Real-time portfolio value based on stock prices
* Modular architecture based on **Entity, Repository, Service**
* Unit and Integration Tests with coverage of edge cases

---

## 📂 Project Structure

```
src
├── main
│   ├── java/com/bourse/wealthwise/domain
│   │    ├── entity
│   │    │    ├── account/         ← User entity
│   │    │    ├── action/          ← Actions (BaseAction, Buy, Sale, etc.)
│   │    │    ├── balance/         ← Balance changes
│   │    │    ├── portfolio/       ← Portfolio entity
│   │    │    └── security/        ← Security entity and SecurityChange
│   │    ├── repository/           ← In-memory repositories
│   │    └── services/             ← Business logic
│   └── resources/                 ← Configuration files
└── test
    └── java/com/bourse/wealthwise/domain/services
        ├── PortfolioValuationServiceTest.java
        ├── StockRightUsageServiceTest.java
        ├── CapitalRaiseServiceTest.java
        ├── BalanceActionServiceTest.java
        ├── PortfolioValuationServiceEdgeTest.java
        ├── StockRightUsageServiceEdgeTest.java
        └── WealthWiseIntegrationTest.java
```

---

## ⚙️ Services

### 🔹 `PortfolioValuationService`

* Calculates portfolio holdings and values at a given point in time
* Ignores securities with zero or negative volume
* Uses `SecurityPriceRepository` to fetch current stock prices

### 🔹 `StockRightUsageService`

* Converts stock rights (e.g., `HFoolad`) into main shares (`Foolad`)
* Deducts rights and adds main shares
* Records cash deduction for conversion cost per share

### 🔹 `CapitalRaiseService`

* Executes a capital raise with a specified ratio
* Automatically allocates rights to portfolios holding base shares

### 🔹 `BalanceActionService`

* Computes portfolio cash balance at a given time
* Aggregates changes from Deposit, Withdrawal, Dividend, and Buy/Sale actions

---

## 🧪 Tests

### Test coverage:

* **Unit Tests**: test services individually
* **Edge Tests**: test boundary cases (zero volume, missing prices, unknown portfolios, etc.)
* **Integration Test**: end-to-end scenario:

  1. Deposit
  2. Buy
  3. Capital Raise (rights allocation)
  4. Use Rights (convert rights to main shares)
  5. Check Holdings and Balance

Run tests:

```bash
./mvnw test
# or
./gradlew test
```

---

## ▶️ How to Run

1. Clone the project:

```bash
git clone https://github.com/your-username/wealthwise.git
cd wealthwise
```

2. Build:

```bash
./mvnw clean install
```

or

```bash
./gradlew build
```

3. Run tests:

```bash
./mvnw test
```

or

```bash
./gradlew test
```

---

## 📖 Sample Scenario

* User deposits 100,000 units of cash.
* Buys 100 shares of Foolad at a price of 10 each.
* A 50% capital raise occurs → 50 HFoolad rights are allocated to the user.
* User converts 20 rights → receives 20 new Foolad shares, 2,000 units deducted from cash balance.
* Final status:

  * Foolad: 120 shares
  * HFoolad: 30 rights
  * Balance: 97,000

---

## 📜 License

This project is released under the MIT License.
