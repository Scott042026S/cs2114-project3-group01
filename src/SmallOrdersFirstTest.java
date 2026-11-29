import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import student.TestCase;

/**
 * Tests the small-orders-first stretch goal in OrderQueue. Uses the default
 * menu: Burger 8 min, Fries 4, Chicken Sandwich 10, Salad 5.
 *
 * @author Scott Post
 * @version 11/29/2026
 */
public class SmallOrdersFirstTest
    extends TestCase
{
    private Menu menu;
    private OrderQueue queue;

    /**
     * Creates a queue that uses the default menu before each test.
     */
    public void setUp()
    {
        menu = new Menu();
        queue = new OrderQueue(menu);
    }


    /**
     * Builds a one-dish map.
     */
    private static Map<String, Integer> dish(String name, int quantity)
    {
        Map<String, Integer> items = new LinkedHashMap<String, Integer>();
        items.put(name, quantity);
        return items;
    }


    /**
     * Adds a normal order of 5 burgers (40 min).
     */
    private Order big(int table)
    {
        return queue.enqueue(table, dish("Burger", 5), "", false);
    }


    /**
     * Adds a normal order of 1 fries (4 min).
     */
    private Order small(int table)
    {
        return queue.enqueue(table, dish("Fries", 1), "", false);
    }


    /**
     * A much smaller order behind a large one is served first.
     */
    public void testSmallOrderGoesFirst()
    {
        Order large = big(1);
        Order quick = small(2);
        assertSame(quick, queue.peek());
        assertEquals(0, large.getSkipCount());
        assertSame(quick, queue.dequeue());
        assertEquals(1, large.getSkipCount());
        assertSame(large, queue.dequeue());
        assertTrue(queue.isEmpty());
    }


    /**
     * A large order is skipped at most twice, then served before later small
     * orders.
     */
    public void testLargeOrderSkippedAtMostTwice()
    {
        Order large = big(1);
        Order s1 = small(2);
        Order s2 = small(3);
        Order s3 = small(4);
        List<Order> expected = Arrays.asList(s1, s2, large, s3);
        assertEquals(expected, queue.getOrdersInServeOrder());
        for (Order order : expected)
        {
            assertSame(order, queue.dequeue());
        }
        assertEquals(OrderQueue.MAX_SKIPS, large.getSkipCount());
    }


    /**
     * An order only jumps ahead if it takes at most half the prep time.
     */
    public void testHalfPrepTimeBoundary()
    {
        Order burger = queue.enqueue(1, dish("Burger", 1), "", false); // 8
        Order salad = queue.enqueue(2, dish("Salad", 1), "", false); // 5
        assertSame(burger, queue.peek()); // 10 > 8, stays in order
        assertSame(burger, queue.dequeue());
        assertSame(salad, queue.dequeue());

        Order burger2 = queue.enqueue(3, dish("Burger", 1), "", false); // 8
        Order fries = queue.enqueue(4, dish("Fries", 1), "", false); // 4
        assertSame(fries, queue.peek()); // 4 * 2 = 8, exactly half
        assertSame(fries, queue.dequeue());
        assertSame(burger2, queue.dequeue());
    }


    /**
     * An order that is cooking is never skipped.
     */
    public void testCookingOrderNeverSkipped()
    {
        Order large = big(1);
        assertSame(large, queue.startNext());
        Order quick = small(2);
        assertSame(large, queue.peek());
        assertEquals(Arrays.asList(large, quick), queue.getOrdersInServeOrder());
        assertSame(large, queue.dequeue());
        assertEquals(0, large.getSkipCount());
        assertSame(quick, queue.dequeue());
    }


    /**
     * Starting the next order starts the small one and moves it to the front,
     * so it can't be cancelled and is served first.
     */
    public void testStartNextStartsSmallOrder()
    {
        Order large = big(1);
        Order quick = small(2);
        assertSame(quick, queue.startNext());
        assertTrue(quick.isKitchenStarted());
        assertFalse(large.isKitchenStarted());
        assertEquals(1, large.getSkipCount());
        assertEquals(Arrays.asList(quick, large), queue.getOrdersInServeOrder());
        expectException(IllegalStateException.class, queue::cancelLast);
        assertSame(quick, queue.dequeue());
        assertEquals(1, large.getSkipCount()); // not counted twice
        assertSame(large, queue.dequeue());
    }


    /**
     * Rush orders still come before normal orders, and small orders only jump
     * within their own line.
     */
    public void testRushStillFirst()
    {
        Order normalSmall = small(1);
        Order rushBig = queue.enqueue(2, dish("Burger", 5), "", true);
        Order rushSmall = queue.enqueue(3, dish("Fries", 1), "", true);
        assertEquals(
            Arrays.asList(rushSmall, rushBig, normalSmall),
            queue.getOrdersInServeOrder());
        assertSame(rushSmall, queue.dequeue());
        assertSame(rushBig, queue.dequeue());
        assertSame(normalSmall, queue.dequeue());
    }


    /**
     * Looking at the queue never changes skip counts.
     */
    public void testPeekingDoesNotCountSkips()
    {
        Order large = big(1);
        small(2);
        for (int i = 0; i < 5; i++)
        {
            queue.peek();
            queue.getOrdersInServeOrder();
        }
        assertEquals(0, large.getSkipCount());
    }


    /**
     * Cancel Last still cancels the newest order, even a small one about to
     * go first.
     */
    public void testCancelLastStillNewest()
    {
        Order large = big(1);
        Order quick = small(2);
        assertSame(quick, queue.cancelLast());
        assertEquals(OrderStatus.CANCELLED, quick.getStatus());
        assertSame(large, queue.peek());
        assertEquals(0, large.getSkipCount());
    }


    /**
     * After a small order starts cooking ahead of a large one, Cancel Last
     * still finds the newest order by ID.
     */
    public void testCancelLastAfterSmallOrderStarts()
    {
        Order large = big(1);
        Order quick = small(2);
        queue.startNext(); // quick is now cooking, in front of large
        Order later = queue.enqueue(3, dish("Salad", 1), "", false);
        assertSame(later, queue.cancelLast());
        expectException(IllegalStateException.class, queue::cancelLast);
        assertEquals(OrderStatus.WAITING, large.getStatus());
        assertSame(quick, queue.dequeue());
    }


    /**
     * Wait estimates follow the new serve order.
     */
    public void testWaitTimesFollowServeOrder()
    {
        WaitTimeEstimator estimator = new WaitTimeEstimator(queue, menu);
        Order large = big(1);
        Order quick = small(2);
        assertEquals(4, estimator.estimateWaitTime(quick));
        assertEquals(44, estimator.estimateWaitTime(large));
    }


    /**
     * Without a menu, the queue stays first-in, first-out.
     */
    public void testNoMenuIsFifo()
    {
        queue = new OrderQueue();
        Order large = big(1);
        Order quick = small(2);
        assertSame(large, queue.peek());
        assertSame(large, queue.dequeue());
        assertSame(quick, queue.dequeue());
        assertEquals(0, large.getSkipCount());
    }


    /**
     * Runs an operation and checks that it throws the expected exception.
     */
    private void expectException(
        Class<? extends RuntimeException> expected,
        Runnable operation)
    {
        RuntimeException caught = null;
        try
        {
            operation.run();
        }
        catch (RuntimeException exception)
        {
            caught = exception;
        }
        assertNotNull("Expected " + expected.getSimpleName(), caught);
        assertTrue(
            "Expected " + expected.getSimpleName() + " but caught "
                + caught.getClass().getSimpleName(),
            expected.isInstance(caught));
    }
}
