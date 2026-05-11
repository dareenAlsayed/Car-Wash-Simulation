import javax.swing.*;
import java.awt.*;

class CarWashGUI {
    private JFrame frame;
    private JPanel pumpPanel;
    private JPanel queuePanel;
    private JTextArea logArea;
    private JLabel[] pumpCards;
    private JLabel[] queueLabels;
    private int queueSize;

    public CarWashGUI(int pumpCount, int queueSize) {
        this.queueSize = queueSize;

        frame = new JFrame("Car Wash Dashboard");
        frame.setSize(800, 600);
        frame.setLayout(new BorderLayout());
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        pumpPanel = new JPanel(new GridLayout(1, pumpCount, 10, 10));
        pumpPanel.setBackground(new Color(25, 25, 25));
        pumpPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        pumpCards = new JLabel[pumpCount];

        for (int i = 0; i < pumpCount; i++) {
            pumpCards[i] = createPumpCard(i + 1);
            pumpPanel.add(pumpCards[i]);
        }

        queuePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        queuePanel.setBackground(new Color(35, 35, 35));
        queuePanel.setBorder(BorderFactory.createTitledBorder("Waiting Queue"));
        queueLabels = new JLabel[queueSize];
        for (int i = 0; i < queueSize; i++) {
            queueLabels[i] = new JLabel("", SwingConstants.CENTER);
            queueLabels[i].setFont(new Font("SansSerif", Font.PLAIN, 28));
            queueLabels[i].setPreferredSize(new Dimension(60, 60));
            queueLabels[i].setForeground(Color.YELLOW);
            queuePanel.add(queueLabels[i]);
        }

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setBackground(new Color(20, 20, 20));
        logArea.setForeground(Color.WHITE);
        logArea.setFont(new Font("Consolas", Font.PLAIN, 14));
        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setPreferredSize(new Dimension(800, 200));

        frame.add(pumpPanel, BorderLayout.NORTH);
        frame.add(queuePanel, BorderLayout.CENTER);
        frame.add(scroll, BorderLayout.SOUTH);

        frame.setVisible(true);
    }

    private JLabel createPumpCard(int pumpId) {
        JLabel card = new JLabel("<html>Pump " + pumpId + "<br>FREE</html>", SwingConstants.CENTER);
        card.setOpaque(true);
        card.setBackground(new Color(60, 160, 60));
        card.setForeground(Color.WHITE);
        card.setPreferredSize(new Dimension(160, 90));
        card.setFont(new Font("Arial", Font.BOLD, 18));
        card.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2, true));
        return card;
    }

    public void updatePump(int pumpId, String text, boolean busy) {
        SwingUtilities.invokeLater(() -> {
            pumpCards[pumpId - 1].setText("<html>Pump " + pumpId + "<br>" + text + "</html>");
            pumpCards[pumpId - 1].setBackground(busy ? new Color(200, 60, 60) : new Color(60, 160, 60));
        });
    }

    public void log(String msg) {
        SwingUtilities.invokeLater(() -> logArea.append(msg + "\n"));
    }


    public void addCarToQueue(String carID) {
        SwingUtilities.invokeLater(() -> {
            for (int i = 0; i < queueSize; i++) {
                if (queueLabels[i].getText().isEmpty()) {
                    queueLabels[i].setText("🚗 " + carID);
                    break;
                }
            }
        });
    }

    // Remove the first car in the queue and shift others forward
    public void removeFirstCarFromQueue() {
        SwingUtilities.invokeLater(() -> {
            for (int i = 0; i < queueSize; i++) {
                if (i < queueSize - 1) {
                    queueLabels[i].setText(queueLabels[i + 1].getText());
                } else {
                    queueLabels[i].setText("");
                }
            }
        });
    }
}

class Semaphore {
    private int permits;
    public Semaphore(int permits) { this.permits = permits; }

    public synchronized void acquire() {
        while (permits == 0) {
            try { wait(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
        permits--;
    }

    public synchronized void release() {
        permits++;
        notify();
    }

    public synchronized int availablePermits() { return permits; }
}

class BoundedBuffer {
    private int size;
    private Car[] store;
    private int rear = 0, front = 0;

    private Semaphore spaces;
    private Semaphore elements;
    private Semaphore mutex;

    public BoundedBuffer(int capacity) {
        size = capacity;
        store = new Car[size];
        spaces = new Semaphore(size);
        elements = new Semaphore(0);
        mutex = new Semaphore(1);
    }

    public void produce(Car car) {
        spaces.acquire();
        mutex.acquire();
        store[rear] = car;
        rear = (rear + 1) % size;
        mutex.release();
        elements.release();
    }

    public Car consume() {
        elements.acquire();
        mutex.acquire();
        Car car = store[front];
        front = (front + 1) % size;
        mutex.release();
        spaces.release();
        return car;
    }

    public int waitingCount() {
        return size - spaces.availablePermits();
    }
}

class Car extends Thread {
    private int CarID;
    private BoundedBuffer buffer;
    private Semaphore pumpSem;

    public Car(int ID, BoundedBuffer buffer, Semaphore pumpSem) {
        this.CarID = ID;
        this.buffer = buffer;
        this.pumpSem = pumpSem;
    }

    public int getCarId() { return CarID; }

    @Override
    public void run() {
        ServiceStation.gui.log("Car C" + CarID + " arrived");

        // Show in waiting queue if pumps busy
        if (pumpSem.availablePermits() == 0) {
            ServiceStation.gui.addCarToQueue("C" + CarID);
        }

        // Add to buffer
        buffer.produce(this);

        try { Thread.sleep(500); } catch (InterruptedException ignored) {}
    }
}

class Pump extends Thread {
    private int id;
    private BoundedBuffer buffer;
    private Semaphore pumps;

    public Pump(int id, BoundedBuffer buffer, Semaphore pumps) {
        this.id = id; this.buffer = buffer; this.pumps = pumps;
    }

    @Override
    public void run() {
        while (true) {
            Car car = buffer.consume();
            pumps.acquire();

            // Remove car from queue visually
            ServiceStation.gui.removeFirstCarFromQueue();

            String carName = "C" + car.getCarId();
            ServiceStation.gui.updatePump(id, carName, true);
            ServiceStation.gui.log("Pump " + id + " servicing " + carName);

            try { Thread.sleep(2000 + (int)(Math.random() * 2000)); }
            catch (Exception ignored) {}

            ServiceStation.gui.updatePump(id, "FREE", false);
            ServiceStation.gui.log("Pump " + id + " finished " + carName);

            pumps.release();
        }
    }
}

class ServiceStation {
    public static CarWashGUI gui;

    public static void start(int bufferSize, int pumpCount, int totalCars) {
        gui = new CarWashGUI(pumpCount, bufferSize);
        Semaphore pumpSem = new Semaphore(pumpCount);
        BoundedBuffer buffer = new BoundedBuffer(bufferSize);

        Pump[] pumps = new Pump[pumpCount];
        for (int i = 0; i < pumpCount; i++) {
            pumps[i] = new Pump(i + 1, buffer, pumpSem);
            pumps[i].start();
        }

        for (int i = 0; i < totalCars; i++) {
            new Car(i + 1, buffer, pumpSem).start();
            try { Thread.sleep(800); } catch (Exception ignored) {}
        }
    }
}

class Main {
    public static void main(String[] args) {
        int waitingCapacity = 0;
        int numPumps = 0;
        int numCars = 0;

        while (true) {
            try {
                waitingCapacity = Integer.parseInt(JOptionPane.showInputDialog(
                        "Enter Waiting Area Capacity (1–10):"));
                if (waitingCapacity >= 1 && waitingCapacity <= 10) break;
                else JOptionPane.showMessageDialog(null,
                        "Error: Waiting area capacity must be between 1 and 10.",
                        "Invalid Input", JOptionPane.ERROR_MESSAGE);
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(null,
                        "Error: Please enter a valid integer.",
                        "Invalid Input", JOptionPane.ERROR_MESSAGE);
            }
        }

        while (true) {
            try {
                numPumps = Integer.parseInt(JOptionPane.showInputDialog(
                        "Enter Number of Pumps:"));
                if (numPumps > 0) break;
                else JOptionPane.showMessageDialog(null,
                        "Error: Number of pumps must be positive.",
                        "Invalid Input", JOptionPane.ERROR_MESSAGE);
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(null,
                        "Error: Please enter a valid integer.",
                        "Invalid Input", JOptionPane.ERROR_MESSAGE);
            }
        }

        while (true) {
            try {
                numCars = Integer.parseInt(JOptionPane.showInputDialog(
                        "Enter Number of Cars:"));
                if (numCars > 0) break;
                else JOptionPane.showMessageDialog(null,
                        "Error: Number of cars must be positive.",
                        "Invalid Input", JOptionPane.ERROR_MESSAGE);
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(null,
                        "Error: Please enter a valid integer.",
                        "Invalid Input", JOptionPane.ERROR_MESSAGE);
            }
        }

        ServiceStation.start(waitingCapacity, numPumps, numCars);
    }
}


/* Example of output before adding CarWashGUI Clas:
Enter waiting area capacity (1–10): 11 --out of limit outputs error message
Error: Waiting area capacity must be between 1 and 10.
Please try again.

Enter waiting area capacity (1–10): 0 --same thing out of limit outputs error message
Error: Waiting area capacity must be between 1 and 10.
Please try again.

Enter waiting area capacity (1–10): 5
Enter number of service bays (pumps): 4
Enter number of arriving cars: 6
C1 arrived
Pump 1: C1 Occupied
Pump 1: C1 login
Pump 1: C1 begins service at Bay 1
C2 arrived
Pump 2: C2 Occupied
Pump 2: C2 login
Pump 2: C2 begins service at Bay 2
C3 arrived
Pump 3: C3 Occupied
Pump 3: C3 login
Pump 3: C3 begins service at Bay 3
C4 arrived
Pump 4: C4 Occupied
Pump 4: C4 login
Pump 4: C4 begins service at Bay 4
C5 arrived
C5 arrived and waiting
C6 arrived
C6 arrived and waiting
Pump 2: C2 finishes service
Pump 2: Bay 2 is now free
Pump 2: C5 Occupied
Pump 2: C5 login
Pump 2: C5 begins service at Bay 2
Pump 4: C4 finishes service
Pump 4: Bay 4 is now free
Pump 4: C6 Occupied
Pump 4: C6 login
Pump 4: C6 begins service at Bay 4
Pump 3: C3 finishes service
Pump 3: Bay 3 is now free
Pump 1: C1 finishes service
Pump 1: Bay 1 is now free
Pump 2: C5 finishes service
Pump 2: Bay 2 is now free
Pump 4: C6 finishes service
Pump 4: Bay 4 is now free
All cars processed; simulation ends
 */
