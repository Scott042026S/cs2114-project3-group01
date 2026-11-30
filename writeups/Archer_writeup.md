**What changed from the spec, and why?**

For the Queue class, the scope originally planned a single deque and needed to figure out a way to put a rush order behind earlier rushes when a deque only adds at its ends. The best choice was splitting it into a rush line and a normal line. In other words, two deques. The rush line is always served first while each line being first-come, first-served. The "Cancel Last Order" changed throughout the process as well. Due to the new order being able to be placed in either line, each order got an increasing ID. The cancel last order picks whichever line holds the higher ID. In addition, refuses any order the kitchen has already started.

**Separation of Concerns**

In Week 10, I originally thought separation of concerns meant just putting screen code and data code in different files because they served different purposes. However, now I envision it as each class knowing what it needs for its own job. The view for example prints texts and reads what the user types while not knowing that the orders are stored in two deques. The OrderQueue class manages the line of orders and never prints anything to the screen. In summary, each class only does its own job while ignoring others' jobs.

**Where MVC Helped**

The model, the view and the controller are all separated. At the start, our group first planned a window with buttons using a GUI, but was switched to a console menu due to the complexity being too intense. Although this change would have been devastating to recover if there was only one bundle of classes rather than having separate ones. Because this only affected the view, all we had to do was change the OrderTrackerView class while everything else function normally without changing much.

**Where it got in the way**

The MVC was not all sunshine and rainbows however. The view needed to print the list of dishes, however, the dishes reside in the Menu class. The problem is the Menu class is in the model section. Since the view was unable to look at the model directly, it caused the controller needing a getMenuLines method just to pass the list along. The best choice was keeping it, since one small method is better than view and the model being intertwined.

