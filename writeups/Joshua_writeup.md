### What changed from the spec and why?
For our original spec, we were able to reach the majority of our MVP and stretch goals; however, the execution for both looked a little different. 
At some point, we were discussing how exactly to go about having a normal and a rush line for maximum efficiency, and we settled on two different deques for efficiency.
Another example is our WaitTimeEstimator. At first, we were just considering the waitTime for a single dish; however, the possibility grew of a waitTime for the entire deque, which we were able to add at the end.

### What does separation of concerns mean to me now?
I originally thought separation of concerns meant deciding which parts were essential to the program. 
After this project, I see it as deciding which responsibilities are essential to each class. For example, the view needs to display the queue’s wait time, while the estimator owns the rules for calculating it.
Being able to highlight what's a requirement and what's not allows for a more focused workflow that we used to complete the project.

### Where did keeping the model and view apart pay off?
It paid off most when writing tests. In OrderQueueTest, I could check whether a rush order would be served before a waiting normal order without launching the console or entering menu choices.
The same idea helped with the wait-time feature. A fake display could capture the number the controller sent, so I could check that viewing the queue preserved the total and serving an order reduced it.

### What did adding your feature reveal about your design?
Adding wait-time estimation showed me that the design made the calculation easy to extend. The estimator already knew how to calculate prep time for one order, so estimating the whole queue meant adding those existing results together. 
Passing that total to the screen required changes across several classes because the display method accepted each value as a separate argument. 
If I drew the design again, I would show one status object carrying the next order, order count, and total estimate from the controller to the view.

Where did MVC feel like overhead, and how did you handle it?
MVC felt like overhead when I wanted to add one line to the status screen and had to update the controller, display interface, view, and fake display. I kept the change manageable by reusing updateView() for View Next Order. 
The same method already refreshed the screen after actions like adding, serving, and canceling orders, so the new menu option could use the existing behavior.

How did your approach to using GenAI shift across all 3 projects?
For the scope and specification, I used GenAI to help breakdown the structure and help organize what the project should look like and how I should tackle it, a prompt I would use constantly is create a visual of how the listed classes would interact with each other.
As I had each project, my questions grew to be more focused. For the queue estimate, I asked for a step-by-step explanation first, then asked for the smallest set of changes and reviewed how the estimate moved through the controller and view.
