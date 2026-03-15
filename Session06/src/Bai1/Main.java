// Quầy bán vé cơ bản
package Bai1;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

class Ticket {
    private String ticketId;
    private String roomName;
    private boolean isSold;

    public Ticket(String ticketId, String roomName) {
        this.ticketId = ticketId;
        this.roomName = roomName;
        this.isSold = false;
    }

    public String getTicketId() { return ticketId; }
    public boolean isSold() { return isSold; }
    public void setSold(boolean sold) { isSold = sold; }
}

class TicketPool {
    private String roomName;
    private List<Ticket> tickets;

    public TicketPool(String roomName, int quantity) {
        this.roomName = roomName;
        this.tickets = new ArrayList<>();

        System.out.println("Quầy vé " + roomName);

        for (int i = 1; i <= quantity; i++) {
            String id;
            id = roomName + i;

            Ticket t = new Ticket(id, roomName);
            this.tickets.add(t);
            System.out.println("Tạo thành công: " + id);
        }
    }

    public synchronized Ticket sellTicket() {
        for (Ticket t : tickets) {
            if (!t.isSold()) {
                t.setSold(true);
                return t;
            }
        }
        return null;
    }

    public synchronized boolean hasTickets() {
        for (Ticket t : tickets) {
            if (!t.isSold()) return true;
        }
        return false;
    }

    public String getRoomName() {
        return roomName;
    }
}

class BookingCounter implements Runnable {
    private String counterName;
    private TicketPool roomA;
    private TicketPool roomB;
    private int soldCount = 0;

    public BookingCounter(String counterName, TicketPool roomA, TicketPool roomB) {
        this.counterName = counterName;
        this.roomA = roomA;
        this.roomB = roomB;
    }

    @Override
    public void run() {
        while (roomA.hasTickets() || roomB.hasTickets()) {
            boolean chooseA = ThreadLocalRandom.current().nextBoolean();
            TicketPool target = chooseA ? roomA : roomB;

            if (!target.hasTickets()) {
                target = (target == roomA) ? roomB : roomA;
            }
            if (!target.hasTickets()) {
                break; // Nếu cả 2 phòng đều hết, dừng luồng ngay lập tức
            }

            System.out.println(counterName + " bán vé phòng " + target.getRoomName());

            Ticket t = target.sellTicket();
            if (t != null) {
                soldCount++;
                System.out.println(counterName + " đã bán vé " + t.getTicketId());
            }

            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public int getSoldCount() {
        return soldCount;
    }
}
    public class Main {
        public static void main(String[] args) throws InterruptedException {
            TicketPool poolA = new TicketPool("A", 10);
            TicketPool poolB = new TicketPool("B", 10);

            BookingCounter counter1 = new BookingCounter("Quầy 1", poolA, poolB);
            BookingCounter counter2 = new BookingCounter("Quầy 2", poolA, poolB);

            Thread t1 = new Thread(counter1);
            Thread t2 = new Thread(counter2);

            t1.start();
            t2.start();

            t1.join();
            t2.join();

            System.out.println("\nKết thúc chương trình");
            System.out.println("Quầy 1 bán được: " + counter1.getSoldCount() + " vé");
            System.out.println("Quầy 2 bán được: " + counter2.getSoldCount() + " vé");
            System.out.println("Vé còn lại phòng A: " + (poolA.hasTickets() ? "Còn" : "0"));
            System.out.println("Vé còn lại phòng B: " + (poolB.hasTickets() ? "Còn" : "0"));
        }
}