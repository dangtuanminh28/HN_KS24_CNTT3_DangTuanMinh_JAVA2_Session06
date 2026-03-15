// Nhà cung cấp vé định kỳ
package Bai2;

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
        for (int i = 1; i <= quantity; i++) {
            this.tickets.add(new Ticket(roomName + i, roomName));
        }
    }

    // Thêm vé vào kho
    public synchronized void addTickets(int count) {
        int currentSize = tickets.size();
        for (int i = 1; i <= count; i++) {
            // ID vé mới
            String id = roomName + (currentSize + i);
            tickets.add(new Ticket(id, roomName));
        }
        System.out.println("Nhà cung cấp: Đã thêm " + count + " vé vào phòng " + roomName);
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

    public String getRoomName() { return roomName; }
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

class TicketSupplier implements Runnable {
    private TicketPool roomA;
    private TicketPool roomB;
    private int supplyCount;
    private int time;
    private int rounds;

    public TicketSupplier(TicketPool roomA, TicketPool roomB, int supplyCount, int time, int rounds) {
        this.roomA = roomA;
        this.roomB = roomB;
        this.supplyCount = supplyCount;
        this.time = time;
        this.rounds = rounds;
    }

    @Override
    public void run() {
        for (int i = 1; i <= rounds; i++) {
            try {
                // Chờ
                Thread.sleep(time);

                // Nạp vé vào 2 phòng
                roomA.addTickets(supplyCount);
                roomB.addTickets(supplyCount);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        System.out.println("Nhà cung cấp: Đã hoàn thành tất cả các đợt nhập vé.");
    }
}

public class Main {
    public static void main(String[] args) throws InterruptedException {
        TicketPool poolA = new TicketPool("A", 5);
        TicketPool poolB = new TicketPool("B", 5);

        BookingCounter c1 = new BookingCounter("Quầy 1", poolA, poolB);
        BookingCounter c2 = new BookingCounter("Quầy 2", poolA, poolB);

        //3 giây + 3 vé, làm 2 đợt
        TicketSupplier supplier = new TicketSupplier(poolA, poolB, 3, 3000, 2);

        Thread t1 = new Thread(c1);
        Thread t2 = new Thread(c2);
        Thread ts = new Thread(supplier);

        t1.start();
        t2.start();
        ts.start(); // Khởi chạy nhà cung cấp

        t1.join();
        t2.join();
        ts.join(); // Đợi cả nhà cung cấp xong việc

        System.out.println("\nKết thúc chương trình");
        System.out.println("Quầy 1 bán được: " + c1.getSoldCount() + " vé");
        System.out.println("Quầy 2 bán được: " + c2.getSoldCount() + " vé");
    }
}