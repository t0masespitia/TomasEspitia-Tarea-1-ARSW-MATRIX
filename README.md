# Matrix Game — ARSW Lab

This project is a Java simulation inspired by *The Matrix*, developed for the ARSW — Software Architecture — lab at Escuela Colombiana de Ingeniería Julio Garavito.

The main idea of the game is that Neo has to reach a phone in order to escape, while several agents chase him and try to catch him before he makes it. First, the user sets up the board, and once **Start** is pressed, the game runs automatically. During execution, the user does not need to move any character manually, since Neo and the agents move by themselves.

---

## How to run the project

To run the project, **Java 21 or higher** is required.

Maven and Gradle were not used, so the project can be compiled and executed directly from the terminal.

### Compile

```bash
javac -d out $(find src -name "*.java")
```

### Run

```bash
java -cp out matrix.app.Main
```

---

## Board setup

When the application opens, an empty **15×15** grid is displayed in edit mode. Before starting the game, the user can build the scenario where the simulation will run.

The board can be configured as follows:

* In **Neo** mode, the user can click on any cell to place Neo. There can only be one Neo on the board, so if the user clicks another cell, Neo is moved to that new position.
* In **Wall** mode, the user can click on cells to add walls. If the user clicks on an existing wall, it is removed. This makes it easy to adjust the board.
* With the **Generate phones** button, phones are placed randomly on the board, up to a maximum of 3.
* With the **Generate agents** button, agents are placed randomly, up to a maximum of 10. Every time this button is pressed, the previous agents are replaced by a new random distribution.
* Once the board is ready, the user presses **Start** to begin the simulation.

![1.png](imagenes/1.png)

---

## Game behavior

After clicking **Start**, Neo and the agents begin to move automatically.

Neo tries to reach the nearest phone using BFS, while each agent independently tries to chase Neo. The user does not control the movements during the match; they only watch how the simulation behaves.

The interface also includes the following options:

* **Pause:** temporarily stops the movement of all characters. It also shows a small message indicating how many phones are left and how many agents are still active.
* **Resume:** continues the game from the point where it was paused.
* **Reset:** stops the simulation and returns to an empty board in edit mode.

The game can end in two ways:

1. Neo reaches a phone and escapes.
2. An agent reaches the same cell as Neo and captures him.

In both cases, a message is displayed showing the result, and then the board is reset.
![1.png](imagenes/1.png)
![2.png](imagenes/2.png)
![3.png](imagenes/3.png)
---

## Concurrency management

An important part of the lab is the use of concurrency. In this project, Neo and each agent work independently. This means they do not move by turns; instead, each one has its own execution thread.

This allows all characters to move at the same time inside the board.

---

## One thread per entity

When the game starts, the program creates one thread for Neo and one thread for each agent.

Neo moves every **300 ms**, while each agent moves every **400 ms**. This was done to give Neo a small speed advantage, because if all characters had exactly the same speed, the agents could capture him too quickly depending on the initial positions.

Since each entity has its own thread, while Neo calculates his next movement, the agents are also calculating theirs at the same time. This represents real concurrency inside the game, not just a turn-based simulation.

---

## The board as a shared resource

The board is a shared resource because all threads need to read and modify it.

For example:

* Neo needs to know where the phones, walls, and agents are.
* The agents need to know where Neo is.
* All entities need to update their position inside the matrix.

If access to the board is not controlled, concurrency errors may appear. For example, two agents could try to move to the same cell at the same time, or one thread could read a position while another one is modifying it. This type of problem is known as a **race condition**.

To avoid this, the board methods that read or modify information were defined as `synchronized`. This way, only one thread can execute those methods at the same time, while the others wait for their turn.

The idea is that the board works as a protected critical section.

---

## Using `volatile` for the game state

The game state is handled with values such as:

```java
RUNNING
PAUSED
NEO_WINS
AGENTS_WIN
```

This state was declared as `volatile` because it is a variable that all threads need to check.

Without `volatile`, it could happen that one thread does not immediately see a change made by another thread, because it might be working with a cached copy. With `volatile`, all threads always read the most updated value from main memory.

For example, if Neo reaches a phone and the state changes to `NEO_WINS`, the agents must detect that change quickly in order to stop.

---

## Pause and resume with `wait()` and `notifyAll()`

When the game is paused, the threads are not deleted. They simply wait until the user decides to resume the game.

For this, the methods `wait()` and `notifyAll()` were used.

When the user presses **Pause**, a flag called `paused` is set to `true`. Each thread checks this flag before moving. If the game is paused, the thread enters a waiting state using `wait()`.

When the user presses **Resume**, `notifyAll()` is called, waking up all the threads that were waiting. Then each thread checks again if the game is no longer paused and continues its execution.

The validation is done with a `while` loop and not with a simple `if`, because in Java a thread can wake up even when it was not explicitly notified. That is why it is better to check the condition again before continuing.

---

## Clean thread stopping

When the user presses **Reset**, the threads must stop correctly.

For this, `interrupt()` is used. Each thread is prepared to catch an `InterruptedException`, mainly when it is inside a `Thread.sleep()`.

When the interruption occurs, the thread restores its interrupt flag and finishes its execution. This is a safer way to stop threads, because they are not forcibly killed; instead, they are notified that they should finish.

---

## Pathfinding with BFS

For the movement of Neo and the agents, BFS was implemented. BFS means **Breadth-First Search**.

This algorithm finds the shortest path between two positions inside a matrix, as long as all movements have the same cost.

---

## Neo movement

Neo uses BFS to find the shortest path to the nearest phone.

In this case, Neo considers the following as obstacles:

* Walls.
* Cells occupied by agents.

This allows Neo to try to avoid both walls and agents.

---

## Agent movement

Each agent uses BFS to find the shortest path to Neo's current position.

For the agents, only walls are considered obstacles. Agents can pass through cells occupied by other agents, so they do not block each other.

---

## Recalculating the path on every movement

BFS is not used to store the full path from the beginning. In each movement cycle, Neo or the agent calculates only the next step it should take.

This is important because the board changes constantly. Neo moves, the agents move, and because of that, the routes need to be recalculated all the time.

In each iteration, the question each entity asks is basically:

```txt
Which cell should I move to now?
```

If a valid path exists, the entity moves to the next cell. If there is no path, for example if Neo is completely surrounded by walls, then the entity stays still.
