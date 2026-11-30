# Individual Writeup – Scott Post

## What changed from the spec, and why

The biggest change was the interface. Our spec described a GUI with buttons and a normal/rush toggle, but we built a console menu because it was faster to build and test. Because of the MVC split, that change didn't touch the model at all, only the view. Two other changes came from the queue itself: the spec had one deque, but inserting a rush order behind earlier rushes isn't possible with deque operations alone, so `OrderQueue` uses two deques. And our D4 wait-time feature changed orders from a typed description to a menu with a dish map, because the estimator needs exact dishes and quantities. Our first version tried to parse the text and gave 0 minutes for orders with no notes.

## What "separation of concerns" means to me now

In Week 10, I thought separation of concerns meant [what you thought then, e.g., "putting screen code and data code in different files"]. Now I think of it as each class only knowing what its job needs. I owned the controller, so I felt this directly: `OrderTrackerController` is the only class that knows both sides exist. The view has never held a reference to an `Order`, and the model has never printed anything.

## Where keeping the model and view apart paid off

It paid off three times. When we dropped the GUI, the model didn't change. When we added wait times, the `OrderTrackerDisplay` interface kept its same two methods, because the estimate just goes inside the text the controller already sends. And for testing, I could replace the console with a fake display that records messages, so all the controller tests run without the view.

## What the D4 feature revealed, and what I'd draw differently

In D3 we predicted that `Order` and `OrderQueue` wouldn't change for wait times. Both did. Choosing a menu over typed descriptions changed the data itself, and the data lives in the model. The model/view boundary held, but our prediction missed that an input decision would reach that far. If I started over, I'd put `Menu` and the dish map on the first system diagram, so the order format was settled before we built the queue.

## Where MVC felt like overhead

Every feature had to pass through the controller, even small ones. For example, `getMenuLines()` exists only so the view can print the dish list without touching `Menu`. It felt like extra code, but I kept it, because one small method is cheaper than a view that depends on the model, and it kept the rule simple for the whole group.

## How my approach to GenAI shifted

In Projects 1 and 2, I used GenAI to [how you used it, e.g., "explain concepts and check small pieces of code"]. In Project 3, I used it much more, and more carefully. Early on, I asked it design questions, like how to insert a rush order behind other rushes in a deque, and its answer (two deques) became `OrderQueue`. Later, I learned to give it our group's real class files, because its first drafts called methods that didn't exist yet. I also learned to push back when its answers were vague: I had it name the exact fields and checks instead of saying "two new fields." What worked best was using it to cross-check everyone's code. It found that the controller never caught `enqueue`'s duplicate-order exception, which would have crashed the app, and in the final build its own tests caught a Cancel Last bug in the small-orders-first code.
