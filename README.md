# cs2114-project3-group01: Restaurant Order Tracker

A console app for a restaurant kitchen. Servers add orders by table number, picking dishes and quantities from a menu, and the kitchen works through them in line. Rush orders are served ahead of normal orders but stay first-in, first-out among themselves. A much smaller order can go ahead of a large one, but a large order is never skipped more than twice. The most recent order can be cancelled as long as the kitchen hasn't started cooking it. Every order shows an estimated wait, and the end-of-shift option shows how many orders were added, served, and cancelled.

## How to Compile and Run

The project needs Java 11 or newer and `lib/student.jar` (already in the repo and on the Eclipse build path).

### In Eclipse

- **Program:** open `src/Main.java` and choose **Run As → Java Application**. The menu appears in the Console panel.
- **Tests:** right-click the `src` folder and choose **Run As → JUnit Test** to run all seven test classes.

### From a terminal (in the project folder)

```
javac -cp lib/student.jar -d bin src/*.java
java -cp bin Main
java -cp bin:lib/student.jar org.junit.runner.JUnitCore OrderTest OrderQueueTest SmallOrdersFirstTest WaitTimeEstimatorTest MenuTest OrderStatisticsTest OrderTrackerControllerTest
```

On Windows, use `;` instead of `:` in the last command. The test run should end with `OK (62 tests)`.

### Using the app

Type a menu number and press Enter:

1. **Add Order:** enter a table number (1–50), then dish numbers with a quantity for each (1–20). Press Enter on a blank line to finish, add optional notes (like "no onions"), and pick 1 for Normal or 2 for Rush.
2. **Serve Next Order**
3. **Start Cooking:** marks the next order as cooking. A cooking order can't be cancelled or skipped.
4. **Cancel Last Order:** cancels the newest order unless it's cooking.
5. **End Shift:** shows the shift statistics.
6. **Show Line:** lists every waiting order in serve order, with its estimated wait and how many smaller orders it let go first.
7. **Exit**

**Quick demo:** add table 1 with 5 Burgers (40 min), then table 2 with 1 Fries (4 min). The fries become the next order, and Show Line lists them first at 4 minutes, with the burgers at 44.

---

# Final Build (Deliverable 5)

## What the system does

- **MVP:** add, serve, and cancel orders in a line the kitchen works through in order, with every bad input rejected with a message instead of a crash.
- **D4 change feature:** estimated wait times, using a menu of dishes and prep times.
- **Stretch goals reached (all four):**

| Stretch goal | Where it lives | Status |
|---|---|---|
| Rush limits: rush orders served before normal ones, in the order they were rushed | `OrderQueue` (two deques) | **Done** (Prototype 1) |
| Estimated wait times | `Menu`, `WaitTimeEstimator` | **Done** (Prototype 2) |
| End-of-shift stats | `OrderStatistics` | **Done** (Prototype 2) |
| Small orders first: an order with at most half the prep time of the one ahead of it goes first, at most twice per order | `OrderQueue`, `Order.getSkipCount()` | **Done** (final) |

## Design

| Role | Classes |
|---|---|
| **Model** | `Order`, `OrderStatus`, `OrderQueue`, `Menu`, `WaitTimeEstimator`, `OrderStatistics` |
| **Controller** | `OrderTrackerController` |
| **View** | `OrderTrackerView`, `OrderTrackerDisplay` (interface), `OrderMode` |
| Entry point | `Main` |

The view collects typed input and calls the controller's `handle...` methods. The controller validates the input, calls the model, and sends display-ready text back through the `OrderTrackerDisplay` interface. The view never holds a reference to any model class; it even prints the dish menu through `controller.getMenuLines()`. No model class refers to the view or the controller.

**The queue:** `OrderQueue` keeps rush and normal orders in two deques (`java.util.ArrayDeque`). New orders go on the back (`offerLast`), served orders come off the front (`pollFirst`), and Cancel Last removes from the back (`pollLast`). For small orders first, the queue swaps the first two orders using only front operations (`pollFirst` twice, then `offerFirst` twice), so every operation still stays O(1).

## What changed since Prototype 2

| Change | Why |
|---|---|
| `OrderQueue(Menu)` constructor; small orders first in `dequeue()`, `peek()`, `startNext()`, and `getOrdersInServeOrder()` | Our last stretch goal, committed in the D4 README. `new OrderQueue()` with no menu stays plain first-in, first-out, so all earlier tests still pass. |
| `Order.getSkipCount()` and package-private `markSkipped()` | Counts how many times a smaller order went ahead, so a large order is skipped at most `OrderQueue.MAX_SKIPS` (2) times. |
| `peek()` and `getOrdersInServeOrder()` never change skip counts; only `dequeue()` and `startNext()` do | Looking at the line, or showing wait estimates, must not use up a large order's skips. |
| Cancel Last finds the newest order with `newestIn(deque)` instead of always taking the back | Testing found a bug: when a small order starts cooking ahead of a large one, the two are out of ID order, and Cancel Last cancelled the older large order. The newest is now the back or, in that one case, the front, which is cooking and can't be cancelled. |
| `OrderTrackerController.handleShowLine()` and a **Show Line** menu option (Exit moved to 7) | The display only showed the next order, which made small orders first hard to see. `OrderTrackerDisplay` didn't change: the line is sent as a message. |
| `Main` creates the queue with the menu | Turns small orders first on in the app. |

## Tests

62 tests in seven classes, none of which open the view:

| Test class | Tests | Covers |
|---|---|---|
| `OrderTest` | 9 | Construction, dish map copied and unmodifiable, table/quantity/notes validation, lifecycle |
| `OrderQueueTest` | 8 | Rush priority, FIFO within each line, cooking order stays first, Cancel Last by newest ID, rejected adds |
| `SmallOrdersFirstTest` | 11 | Small order goes first, at most two skips, the half-prep-time boundary, cooking orders never skipped, Start Cooking on a small order, rush still first, peeking doesn't count skips, Cancel Last after a swap, wait times follow serve order, no menu means FIFO |
| `WaitTimeEstimatorTest` | 5 | Prep time from dishes, unknown dishes, waits in serve order, bad input |
| `MenuTest` | 4 | Default menu, custom menus, prep-time lookup, invalid entries |
| `OrderStatisticsTest` | 3 | Counts after adding, serving, and cancelling |
| `OrderTrackerControllerTest` | 22 | Every `handle...` method with a fake display, including every bad-input case and Show Line |

## Known limitations

- The wait estimate assumes the kitchen cooks one order at a time, and an order that is cooking counts at its full prep time.
- A table can't repeat an identical order (same dishes and notes) while the first is still waiting.
- The menu is fixed in code.
- Add Order collects every field before reporting a bad table number, so a typo in the table number means re-entering the order.

## Attribution

| File | Who worked on it | How |
|---|---|---|
| `Order.java` | Archer, Scott | Archer wrote it and updated it for the dish map. Scott added the skip counter for small orders first, with GenAI assistance. |
| `OrderStatus.java` | Archer | Wrote |
| `OrderQueue.java` | Archer, Scott | Archer wrote it (two deques, Cancel Last, both sets of method names) and updated it for the dish map. Scott added small orders first and the Cancel Last fix, with GenAI assistance. |
| `Menu.java` | Joshua | Wrote |
| `WaitTimeEstimator.java` | Joshua, Scott | Joshua wrote it. Scott fixed it, with GenAI assistance, to use the dish map instead of parsing notes. |
| `OrderStatistics.java` | Joshua | Wrote |
| `OrderMode.java` | Prabhav | Wrote |
| `OrderTrackerDisplay.java` | Prabhav | Wrote |
| `OrderTrackerView.java` | Prabhav, Scott | Prabhav wrote it. Scott updated the add-order prompts and added the End Shift and Show Line options, with GenAI assistance. |
| `OrderTrackerController.java` | Scott | Wrote with GenAI assistance, revised to match the group's code |
| `Main.java` | Scott | Wrote with GenAI assistance |
| `OrderTest.java` | Joshua, Scott | Joshua wrote it. Scott rewrote it for the dish map, with GenAI assistance. |
| `OrderQueueTest.java` | Joshua, Archer, Scott | Joshua wrote it. Scott rewrote it for the dish map, with GenAI assistance. |
| `SmallOrdersFirstTest.java` | Scott | Wrote with GenAI assistance |
| `WaitTimeEstimatorTest.java` | Scott | Wrote with GenAI assistance |
| `MenuTest.java` | Joshua | Wrote |
| `OrderStatisticsTest.java` | Joshua | Wrote |
| `OrderTrackerControllerTest.java` | Scott | Wrote with GenAI assistance |
| `README.md` | Scott | Drafted with GenAI assistance; reviewed by group |

### GenAI note (since D4)

Scott used Claude for the final build. He described the small-orders-first rule from our D4 README (an order at most half the prep time goes first, a large order is skipped at most twice) and asked it to implement it in `OrderQueue` without changing any public method, then write tests for it. Its tests caught a real bug in its own first version: after a small order started cooking ahead of a large one, Cancel Last cancelled the older order, so the fix (`newestIn`) and a test for it were added. Scott also had it add the Show Line option so the feature is visible in the demo, compile and run the whole test suite, and draft this README and the slide deck. [Archer, Joshua, Prabhav: add how you used GenAI since D4, or say you didn't.]

---

# Prototype 2 (Deliverable 4)

## What we added

Our change feature was **estimated wait times**, built with a menu so the app knows exactly what is in each order:

- **`Menu`** (new, model): the dishes and their prep times (Burger 8 min, Fries 4, Chicken Sandwich 10, Salad 5), in a fixed order so the view can number them.
- **`Order`**: now stores the dishes as a `Map<String, Integer>` (dish → quantity). The old description became optional notes.
- **`OrderQueue`**: `enqueue(int, Map<String, Integer>, String, boolean)` takes the dishes, and the duplicate-order check compares dishes and notes instead of a description.
- **`WaitTimeEstimator`**: an order's prep time is quantity × menu prep time for each dish; its wait is its own prep time plus the prep time of every order ahead of it in `getOrdersInServeOrder()`.
- **`OrderStatistics`**: counts added, rush, served, and cancelled orders for the end-of-shift summary.
- **Controller**: `handleAddOrder` takes the typed dish numbers and quantities, validates them, combines a dish picked twice, and builds the map. `updateView()` adds "ready in about X min." New `handleEndShift()` and `getMenuLines()`.
- **View**: prints the dishes, collects dishes until a blank line, then notes; new End Shift option.

## Reflection

### Our prediction vs. what actually happened

In Deliverable 3 we predicted which classes the wait-time feature would touch. Here is how that held up:

| Class | Predicted | What actually happened | Why |
|---|---|---|---|
| `WaitTimeEstimator` | New: `estimateWaitTime(Order)`, `getPrepTime(String)` | **As predicted**, plus `estimatePrepTime(Order)` and a version of `estimateWaitTime` that takes a list, so it can be tested without a queue. | Testing it on its own was easier with a plain list. |
| `OrderTrackerController` | Constructor and `updateView()` | **More than predicted.** Constructor and `updateView()` changed, but so did `handleAddOrder` (new parameters and validation), and we added `getMenuLines()`, `handleEndShift()`, and stats calls in every handler. | Choosing a menu meant the controller had to validate dish numbers and quantities instead of free text. |
| `OrderTrackerDisplay` / `OrderTrackerView.updateDisplay` | New parameter for the estimate | **Wrong.** `OrderTrackerDisplay` didn't change at all. The estimate is part of the next-order text the controller already sends. The view changed in different places: the add-order prompts and the menu options. | Putting the estimate in the text kept the interface stable. |
| `Main` | Create the estimator | **As predicted**, plus `Menu` and `OrderStatistics`. | |
| `Order`, `OrderQueue` | **Should not change** | **Wrong. Both changed.** `Order` now stores a dish map, and `enqueue`, `addOrder`, and `hasWaitingOrder` take the dishes. | Our prediction assumed free-text descriptions. Once we chose a menu, orders needed structured dish data, and that lives in the model. |
| `OrderStatus`, `OrderMode` | Should not change | **As predicted.** | |
| `Menu` | Not predicted | **New class.** | Keeping prep times in their own class let the estimator and the controller share one list of dishes. |

The main lesson: the prediction was right about the controller and estimator, but it missed that a decision about *input* (menu vs. free text) would reach all the way into the model's data. The model/view boundary still held, though: the view never touches `Menu` directly, since it prints the menu through `controller.getMenuLines()`.

### What changed from the spec and Prototype 1

| Area | Before | Now | Why |
|---|---|---|---|
| Order contents | A single description string, validated by `Order.validate(int, String)`. | A dish map plus optional notes, validated by `Order.validate(int, Map, String)`. | Needed for wait times; see above. |
| Wait-time input | The spec had `WaitTimeEstimator` parse dish names from the description. | It reads `getItems()` and never parses text. | Parsing free text ("two burgers," typos) was error-prone. An early version still read `getDescription()` and gave 0 minutes for orders without notes; switching to `getItems()` fixed it. |
| Validation | The controller checked the table number, then called `Order.validate`. | The controller checks the table, each dish number (on the menu), each quantity (1–20, including combined totals), and the mode. `Order.validate` checks the dish map and notes. | Typed text can only be checked in the controller; the rules about what a valid order is stay in the model. |
| Duplicate orders | Same table with the same description waiting was rejected. | Same table with the same dishes and notes waiting is rejected. | Matches the new order format. |
| Controller constructor | `OrderQueue`, `OrderTrackerDisplay` | Adds `Menu`, `WaitTimeEstimator`, and `OrderStatistics`. | Planned for Prototype 2 in our D3 notes. |
| View menu | 5 options | 6 options (End Shift added). The menu now prints before waiting for input. | Stats feature, and a bug where the options didn't appear until you typed something. |

### Did the model stand alone?

Yes. `Order`, `OrderQueue`, `Menu`, `WaitTimeEstimator`, and `OrderStatistics` don't reference the view or the controller, and their tests run without the view. Nothing had to move across the model/view line to add the feature.

---

# Prototype 1 (Deliverable 3)

## Reflection

### What changed from the spec

| Area | What the spec said | What we built | Why / what prompted it |
|---|---|---|---|
| Interface | A GUI with text fields, buttons, and a normal/rush toggle. | A console menu (`OrderTrackerView`) that reads input with a `Scanner`. | Group discussion when starting the view: a console is simpler to build and test, and the model and controller didn't need to change. |
| View/controller connection | The controller would mediate between model and view. | The view runs the menu loop and calls the controller's `handle...` methods. The controller sends updates back through the `OrderTrackerDisplay` interface (`updateDisplay(String, int)`, `showMessage(String)`). | Prabhav's view design. Using an interface means the controller only knows the two methods it needs, not the whole view. |
| Normal/rush input | `handleAddOrder(String, String, boolean rush)` | `handleAddOrder(String, String, OrderMode mode)`, using a new `OrderMode` enum (`NORMAL`, `RUSH`). A `null` mode means the user picked neither, and the controller shows "Please select a mode." | The console view asks the user to pick 1 or 2, so passing an enum was clearer than a boolean. |
| Controller constructor | Took the queue, statistics, wait-time estimator, and display. | Takes only `OrderQueue` and `OrderTrackerDisplay`. | `OrderStatistics` and `WaitTimeEstimator` were planned for Prototype 2. |
| Duplicate clicks | The controller tracked `lastAddTimeMillis` to ignore a double-clicked Add. | Removed. | A console has no double-clicks; each command is typed and entered once. |
| Validation | Table and description rules checked in both the controller and `Order.validate()`. | `validateInput` only checks that the typed table number is a whole number, then calls `Order.validate()` and shows its message. | A GenAI review found the controller's allowed description characters didn't match `Order`'s, so an input could pass one check and fail the other. Keeping the rules only in `Order` avoids that. |
| `OrderQueue` storage | One `deque<Order>`. | Two deques, `rushOrders` and `normalOrders`, plus a `nextOrderId` counter. | Inserting a rush order behind earlier rushes isn't possible with deque operations alone. Two deques keep every operation O(1). |
| Duplicate orders | Listed as a bad-input case with no response. | `enqueue` rejects an order if the same table already has an order with the same description waiting. | Catches an accidental second entry of the same order. |
| `OrderQueue` method names | Spec names: `enqueue`, `dequeue`, `peek`, `size`. | Both the spec names and the diagram names (`serveNext`, `getNextOrder`, `getWaitingCount`, `getQueue`) work. | The spec and the system diagram used different names, so both were kept. |
| Tests | Gave targets for Order and OrderQueue | Wrote down a list of requirements the app would have to pass to be functional as tests. | Making sure that the test written in code align with the targets specified in the classes |

### What happened to the unknowns from the scope

| Unknown | Status |
|---|---|
| How to insert a rush order behind existing rushes in a deque | **Figured out.** Two deques: rush orders go to the back of `rushOrders`, and `rushOrders` is always served first. |
| How to track the most recent order so Cancel Last works with rushes | **Figured out.** Each order gets an increasing `orderId`. `cancelLast()` compares the newest order in each deque and cancels the one with the higher ID. |
| How to store menu items and prep times and calculate waits | **Figured out in Prototype 2** with `Menu` and `WaitTimeEstimator`. |
| What end-of-shift stats should include and where to store them | **Figured out in Prototype 2** with `OrderStatistics` (total, rush, served, and cancelled counts). |
