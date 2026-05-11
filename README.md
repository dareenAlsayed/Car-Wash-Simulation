# Car Wash Simulation

A multithreaded Java simulation of a car wash service station using synchronization and the Producer–Consumer pattern.

The system models cars arriving at a service station with a limited waiting area and multiple service pumps operating concurrently.

## Concepts Implemented

Producer–Consumer Problem  
Bounded Buffer  
Semaphores  
Thread Synchronization  
Mutual Exclusion  
Concurrent Processing  

## System Components

### Car Threads
Represent arriving cars entering the waiting queue.

### Pump Threads
Represent service pumps processing cars concurrently.

### Bounded Buffer
Controls access to the shared waiting area using synchronization mechanisms.

### Custom Semaphore
Manages concurrent access to shared resources and prevents race conditions.

### Graphical User Interface
Displays pump activity, waiting cars, and system logs in real time.

## Features

• Concurrent car servicing  
• Limited waiting queue  
• Real-time GUI updates  
• Thread synchronization  
• Semaphore-based resource management  
• Queue visualization  
• Pump status tracking  

## Example Configuration

```text
Enter waiting area capacity (1–10): 5
Enter number of service bays (pumps): 4
Enter number of arriving cars: 6
