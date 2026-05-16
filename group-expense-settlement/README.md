# Group Expense Settlement Service

A backend service to track group expenses and calculate who owes whom — using a **graph-based debt minimization algorithm** and **lazy settlement computation** with Redis caching.

## Engineering Decisions
- **Lazy computation**: settlements are NOT recalculated on every expense addition. They are computed on-demand (when someone calls GET /settlements), which avoids write amplification on a shared, concurrently updated expense ledger
- **Graph-based debt simplification**: instead of naive pairwise debts (O(n²) transactions), we minimize total transactions using a greedy creditor/debtor heap approach
- **Redis caching**: computed settlements are cached per group. Cache is invalidated when a new expense is added — ensuring accuracy without redundant computation

## Prerequisites
- Java 17+
- Maven 3.8+
- Docker & Docker Compose

## How to Run

### Step 1: Start MySQL and Redis
```bash
docker-compose up -d
```

### Step 2: Run the Application
```bash
mvn spring-boot:run
```
App starts on `http://localhost:8081`

---

## API Endpoints

### Users
```
POST /api/users
Body: { "username": "arjun", "email": "arjun@example.com" }

GET /api/users/{id}
```

### Groups
```
POST /api/groups
Body: { "name": "Goa Trip", "description": "2024 trip", "memberIds": [1, 2, 3] }

POST /api/groups/{groupId}/members/{userId}

GET /api/groups/{groupId}
```

### Expenses
```
POST /api/expenses
Body: {
  "description": "Hotel",
  "amount": 3000.00,
  "paidByUserId": 1,
  "groupId": 1,
  "splitAmongUserIds": [1, 2, 3]   // optional — defaults to all group members
}

GET /api/expenses/group/{groupId}
```

### Settlements (Lazy — computed on demand)
```
GET /api/expenses/group/{groupId}/settlements
```

---

## Example Flow
1. Create users: Arjun, Priya, Karthik
2. Create group "Goa Trip" with all 3
3. Add expenses: Hotel (Arjun paid 3000), Food (Priya paid 1500), Cab (Karthik paid 600)
4. Call settlements → get minimal transactions to settle all debts

## How the Algorithm Works
- Build a **net balance map**: positive = owed money, negative = owes money
- Use two heaps: max-heap for creditors, min-heap for debtors
- Greedily match the person who owes the most with the person owed the most
- This minimizes the total number of settlement transactions
