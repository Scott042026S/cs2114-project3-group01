import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The line of orders for the kitchen.
 * <p>
 * Rush orders and normal orders are kept in two separate deques. The next order
 * served is the one being cooked, then the oldest rush order, then the oldest
 * normal order.
 * <p>
 * Small orders first (stretch goal): when the queue is created with a Menu, a
 * much smaller order (at most half the prep time) right behind the front of its
 * line is served first. Each order can be skipped at most MAX_SKIPS times, so a
 * large order never waits forever, and an order that is cooking is never
 * skipped. Rush orders are still always served before normal orders. Without a
 * Menu, the queue is plain first-in, first-out.
 * <p>
 * The method names from the system diagram (addOrder, serveNext, getNextOrder,
 * getWaitingCount, getQueue) and from the written spec (enqueue, dequeue, peek,
 * size, getOrdersInServeOrder) both work.
 *
 * @author Archer Kim
 * @version 11/29/2026
 */
public class OrderQueue
{

    /** Most times one order can have a smaller order served ahead of it. */
    public static final int MAX_SKIPS = 2;

    /** A small order's prep time times this must be at most the front's. */
    public static final int SMALL_ORDER_FACTOR = 2;

    private final Deque<Order> rushOrders;
    private final Deque<Order> normalOrders;
    private final Menu menu;
    private int nextOrderId;

    /**
     * Creates an empty first-in, first-out queue.
     */
    public OrderQueue()
    {
        this(null);
    }


    /**
     * Creates an empty queue. With a menu, small orders can be served ahead of
     * much larger ones.
     *
     * @param menu
     *            the menu used to compare prep times, or null for plain
     *            first-in, first-out
     */
    public OrderQueue(Menu menu)
    {
        rushOrders = new ArrayDeque<Order>();
        normalOrders = new ArrayDeque<Order>();
        this.menu = menu;
        nextOrderId = 1;
    }


    /**
     * Adds a new order to the back of the rush or normal line.
     *
     * @param tableNumber
     *            the table number
     * @param items
     *            the dishes and how many of each
     * @param notes
     *            extra notes, can be blank
     * @param rush
     *            true for a rush order
     * @return the new order
     * @throws IllegalArgumentException
     *             if anything is invalid
     * @throws IllegalStateException
     *             if the table already has the same order waiting
     */
    public Order enqueue(
        int tableNumber,
        Map<String, Integer> items,
        String notes,
        boolean rush)
    {
        Order.validate(tableNumber, items, notes);
        if (hasWaitingOrder(tableNumber, items, notes))
        {
            throw new IllegalStateException(
                "Table " + tableNumber + " already has that order waiting");
        }
        Order order = new Order(nextOrderId, tableNumber, items, notes, rush);
        nextOrderId++;
        addToLine(order);
        return order;
    }


    /**
     * Adds an order that was already created. Give it the next ID, like
     * {@code new Order(queue.getNextOrderId(), table, items, notes, rush)}.
     *
     * @param order
     *            the new order
     * @return the order that was added
     * @throws IllegalArgumentException
     *             if the order is null, is not new, or uses an ID that was
     *             already used
     * @throws IllegalStateException
     *             if the table already has the same order waiting
     */
    public Order addOrder(Order order)
    {
        if (order == null)
        {
            throw new IllegalArgumentException("Order cannot be null");
        }
        if (order.getStatus() != OrderStatus.WAITING
            || order.isKitchenStarted())
        {
            throw new IllegalArgumentException("Only new orders can be added");
        }
        if (order.getOrderId() < nextOrderId)
        {
            throw new IllegalArgumentException(
                "Order ID " + order.getOrderId() + " was already used");
        }
        if (hasWaitingOrder(
            order.getTableNumber(),
            order.getItems(),
            order.getDescription()))
        {
            throw new IllegalStateException(
                "Table " + order.getTableNumber()
                    + " already has that order waiting");
        }
        nextOrderId = order.getOrderId() + 1;
        addToLine(order);
        return order;
    }


    /**
     * Gets the ID the next new order should use.
     *
     * @return the next order ID
     */
    public int getNextOrderId()
    {
        return nextOrderId;
    }


    /**
     * Removes the next order and marks it as served.
     *
     * @return the served order
     * @throws IllegalStateException
     *             if the queue is empty
     */
    public Order dequeue()
    {
        Deque<Order> source = dequeHoldingNext();
        if (source == null)
        {
            throw new IllegalStateException("No orders to serve");
        }
        moveSmallOrderToFront(source);
        Order order = source.pollFirst();
        order.markServed();
        return order;
    }


    /**
     * Gets the next order without removing it.
     *
     * @return the next order, or null if the queue is empty
     */
    public Order peek()
    {
        Deque<Order> source = dequeHoldingNext();
        if (source == null)
        {
            return null;
        }
        Order small = smallOrderBehindFront(source);
        if (small != null)
        {
            return small;
        }
        return source.peekFirst();
    }


    /**
     * Checks if the queue is empty.
     *
     * @return true if there are no orders
     */
    public boolean isEmpty()
    {
        return rushOrders.isEmpty() && normalOrders.isEmpty();
    }


    /**
     * Gets the number of orders in the queue.
     *
     * @return the number of orders
     */
    public int size()
    {
        return rushOrders.size() + normalOrders.size();
    }


    /**
     * Marks the next order as being cooked. It stays in the queue.
     *
     * @return the started order
     * @throws IllegalStateException
     *             if the queue is empty or the next order is already cooking
     */
    public Order startNext()
    {
        Order next = peek();
        if (next == null)
        {
            throw new IllegalStateException("No orders to start");
        }
        if (next.isKitchenStarted())
        {
            throw new IllegalStateException("That order is already cooking");
        }
        // the order being cooked must sit at the front of its deque
        moveSmallOrderToFront(dequeHoldingNext());
        next.markKitchenStarted();
        return next;
    }


    /**
     * Cancels the most recently added order.
     *
     * @return the cancelled order
     * @throws IllegalStateException
     *             if the queue is empty or the kitchen already started that
     *             order
     */
    public Order cancelLast()
    {
        Deque<Order> source = dequeHoldingNewest();
        if (source == null)
        {
            throw new IllegalStateException("No orders to cancel");
        }
        Order newest = newestIn(source);
        if (newest.isKitchenStarted())
        {
            throw new IllegalStateException(
                "The kitchen has already started the order");
        }
        source.pollLast();
        newest.markCancelled();
        return newest;
    }


    /**
     * Checks if a table already has the same dishes and notes waiting.
     *
     * @param tableNumber
     *            the table number
     * @param items
     *            the dishes and how many of each
     * @param notes
     *            extra notes, can be blank
     * @return true if a match is found
     */
    public boolean hasWaitingOrder(
        int tableNumber,
        Map<String, Integer> items,
        String notes)
    {
        if (items == null)
        {
            return false;
        }
        String targetNotes = normalize(notes);
        return containsMatch(rushOrders, tableNumber, items, targetNotes)
            || containsMatch(normalOrders, tableNumber, items, targetNotes);
    }


    /**
     * Gets all orders in the order they will be served.
     *
     * @return a list of the orders that cannot be changed
     */
    public List<Order> getOrdersInServeOrder()
    {
        List<Order> result = new ArrayList<Order>(size());
        Order first = peek();
        Order started = null;
        if (first != null && first.isKitchenStarted())
        {
            started = first;
            result.add(started);
        }
        addInServeOrder(result, rushOrders, started);
        addInServeOrder(result, normalOrders, started);
        return Collections.unmodifiableList(result);
    }

    // ----- Names from the system diagram. Each does the same thing as the
    // ----- method it calls.


    /**
     * Removes the next order and marks it as served. Same as dequeue().
     *
     * @return the served order
     * @throws IllegalStateException
     *             if the queue is empty
     */
    public Order serveNext()
    {
        return dequeue();
    }


    /**
     * Gets the next order without removing it. Same as peek().
     *
     * @return the next order, or null if the queue is empty
     */
    public Order getNextOrder()
    {
        return peek();
    }


    /**
     * Gets the number of orders in the queue. Same as size().
     *
     * @return the number of orders
     */
    public int getWaitingCount()
    {
        return size();
    }


    /**
     * Gets all orders in the order they will be served. Same as
     * getOrdersInServeOrder().
     *
     * @return a list of the orders that cannot be changed
     */
    public List<Order> getQueue()
    {
        return getOrdersInServeOrder();
    }


    /**
     * Returns the queue as text, for debugging.
     *
     * @return the queue as text
     */
    @Override
    public String toString()
    {
        return getOrdersInServeOrder().toString();
    }


    /**
     * Puts an order at the back of the rush or normal line.
     *
     * @param order
     *            the order to add
     */
    private void addToLine(Order order)
    {
        if (order.isRush())
        {
            rushOrders.offerLast(order);
        }
        else
        {
            normalOrders.offerLast(order);
        }
    }


    /**
     * Finds the deque with the next order at its front. The order being cooked
     * is always at the front of its deque.
     *
     * @return the deque, or null if both are empty
     */
    private Deque<Order> dequeHoldingNext()
    {
        if (isStarted(rushOrders.peekFirst()))
        {
            return rushOrders;
        }
        if (isStarted(normalOrders.peekFirst()))
        {
            return normalOrders;
        }
        if (!rushOrders.isEmpty())
        {
            return rushOrders;
        }
        if (!normalOrders.isEmpty())
        {
            return normalOrders;
        }
        return null;
    }


    /**
     * Finds the deque with the newest order at its back.
     *
     * @return the deque, or null if both are empty
     */
    private Deque<Order> dequeHoldingNewest()
    {
        Order lastRush = newestIn(rushOrders);
        Order lastNormal = newestIn(normalOrders);
        if (lastRush == null && lastNormal == null)
        {
            return null;
        }
        if (lastRush == null)
        {
            return normalOrders;
        }
        if (lastNormal == null)
        {
            return rushOrders;
        }
        if (lastRush.getOrderId() > lastNormal.getOrderId())
        {
            return rushOrders;
        }
        return normalOrders;
    }


    /**
     * Finds the newest order in a deque. Orders are in ID order from front to
     * back, except that a small order that started cooking ahead of a larger
     * one sits in front of it. Every later order is newer than both, so the
     * newest is always at the back or, in that one case, the front. If it is
     * at the front, it is cooking, so cancelLast refuses it.
     *
     * @param orders
     *            the deque
     * @return the newest order, or null if the deque is empty
     */
    private static Order newestIn(Deque<Order> orders)
    {
        Order first = orders.peekFirst();
        Order last = orders.peekLast();
        if (first != null && first.getOrderId() > last.getOrderId())
        {
            return first;
        }
        return last;
    }


    /**
     * Checks if an order exists and is being cooked.
     *
     * @param order
     *            the order, which may be null
     * @return true if it is being cooked
     */
    private static boolean isStarted(Order order)
    {
        return order != null && order.isKitchenStarted();
    }


    /**
     * Checks if a deque has an order with this table, dishes, and notes.
     *
     * @param orders
     *            the deque to search
     * @param tableNumber
     *            the table number
     * @param items
     *            the dishes and how many of each
     * @param targetNotes
     *            the cleaned-up notes
     * @return true if a match is found
     */
    private static boolean containsMatch(
        Deque<Order> orders,
        int tableNumber,
        Map<String, Integer> items,
        String targetNotes)
    {
        for (Order order : orders)
        {
            if (order.getTableNumber() == tableNumber
                && order.getItems().equals(items)
                && normalize(order.getDescription()).equals(targetNotes))
            {
                return true;
            }
        }
        return false;
    }


    /**
     * Gets the order right behind the front of a deque if it is small enough
     * to be served first.
     *
     * @param orders
     *            the deque to check
     * @return the small order, or null if the front is served next
     */
    private Order smallOrderBehindFront(Deque<Order> orders)
    {
        if (menu == null || orders.size() < 2)
        {
            return null;
        }
        Iterator<Order> it = orders.iterator();
        Order front = it.next();
        Order second = it.next();
        if (canSkip(front, front.getSkipCount(), second))
        {
            return second;
        }
        return null;
    }


    /**
     * If a small order is about to go ahead of the front order, swaps the two
     * and counts the skip. Uses only deque operations at the front.
     *
     * @param orders
     *            the deque holding the next order
     */
    private void moveSmallOrderToFront(Deque<Order> orders)
    {
        Order small = smallOrderBehindFront(orders);
        if (small == null)
        {
            return;
        }
        Order front = orders.pollFirst();
        orders.pollFirst(); // the small order
        front.markSkipped();
        orders.offerFirst(front);
        orders.offerFirst(small);
    }


    /**
     * Checks if a small order may be served ahead of the front order.
     *
     * @param front
     *            the order at the front of the line
     * @param skipsSoFar
     *            how many times the front order was already skipped
     * @param candidate
     *            the order right behind it
     * @return true if the candidate goes first
     */
    private boolean canSkip(Order front, int skipsSoFar, Order candidate)
    {
        return !front.isKitchenStarted() && skipsSoFar < MAX_SKIPS
            && prepMinutes(candidate) * SMALL_ORDER_FACTOR <= prepMinutes(front);
    }


    /**
     * Adds up an order's prep time from the menu.
     *
     * @param order
     *            the order
     * @return quantity times prep time, summed over every dish
     */
    private int prepMinutes(Order order)
    {
        long total = 0;
        for (Map.Entry<String, Integer> item : order.getItems().entrySet())
        {
            total += (long)item.getValue() * menu.getPrepTime(item.getKey());
        }
        return (int)Math.min(total, Integer.MAX_VALUE);
    }


    /**
     * Adds a deque's orders to a list in the order they will be served,
     * leaving one order out. Plays the small-orders-first rule forward on a
     * copy so the real deque and skip counts are not changed.
     *
     * @param result
     *            the list to add to
     * @param orders
     *            the deque to copy from
     * @param skip
     *            the order to leave out, or null
     */
    private void addInServeOrder(
        List<Order> result,
        Deque<Order> orders,
        Order skip)
    {
        List<Order> line = new ArrayList<Order>();
        List<Integer> skips = new ArrayList<Integer>();
        for (Order order : orders)
        {
            if (order != skip)
            {
                line.add(order);
                skips.add(order.getSkipCount());
            }
        }
        while (!line.isEmpty())
        {
            if (menu != null && line.size() >= 2
                && canSkip(line.get(0), skips.get(0), line.get(1)))
            {
                result.add(line.remove(1));
                skips.remove(1);
                skips.set(0, skips.get(0) + 1);
            }
            else
            {
                result.add(line.remove(0));
                skips.remove(0);
            }
        }
    }


    /**
     * Cleans up notes so they can be compared. Null becomes "".
     *
     * @param text
     *            the notes
     * @return the cleaned-up notes
     */
    private static String normalize(String text)
    {
        if (text == null)
        {
            return "";
        }
        return text.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
