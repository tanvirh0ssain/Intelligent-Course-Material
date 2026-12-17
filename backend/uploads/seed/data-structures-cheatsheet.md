# Data Structures Cheat Sheet

## Core operations and complexity

| Structure | Access | Search | Insert | Delete |
|---|---|---|---|---|
| Array | O(1) | O(n) | O(n) | O(n) |
| Linked list | O(n) | O(n) | O(1) at known position | O(1) at known position |
| Hash table | - | O(1) average | O(1) average | O(1) average |
| Balanced binary search tree | - | O(log n) | O(log n) | O(log n) |

## Linear structures

An array stores elements in contiguous memory, so indexing is fast but inserting in the middle shifts later elements. A linked list stores nodes connected by references; it grows without resizing but does not support fast random access. A stack is last-in first-out (LIFO): push adds to the top and pop removes from the top. A queue is first-in first-out (FIFO): enqueue adds at the rear and dequeue removes from the front.

## Hashing

A hash table maps keys to buckets using a hash function. With a good hash function and a low load factor, lookup is expected O(1). Collisions can be resolved by separate chaining (each bucket stores a list) or open addressing (probe for another empty slot). A hash table is ideal for frequency counting, membership tests, and caching, but it does not keep keys sorted.

## Trees and graphs

A binary search tree keeps smaller keys on the left and larger keys on the right. If the tree becomes unbalanced, operations degrade to O(n); balanced trees such as AVL or red-black trees keep height O(log n). Breadth-first search explores a graph level by level using a queue, while depth-first search follows one path using recursion or a stack. Dijkstra's algorithm finds shortest paths with non-negative edge weights.
