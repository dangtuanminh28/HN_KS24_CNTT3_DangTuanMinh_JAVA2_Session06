// Hệ thống báo hết vé
package Bai3;

import java.util.ArrayList;
import java.util.List;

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
    private boolean isSupplierFinished = false; // Kiểm tra nhà cung cấp nghỉ hẳn ko

    public TicketPool(String roomName, int quantity) {
        this.roomName = roomName;
        this.tickets = new ArrayList<>();
        for (int i = 1; i <= quantity; i++) {
            this.tickets.add(new Ticket(roomName + i, roomName));
        }
    }

    // Đánh dấu khi nhà cung cấp ko nạp vé nữa
    public synchronized void setSupplierFinished() {
        this.isSupplierFinished = true;
        notifyAll(); // Gọi quầy lần cuối để họ biết mà nghỉ
    }

    public synchronized void addTickets(int count) {
        int currentSize = tickets.size();
        for (int i = 1; i <= count; i++) {
            String id = roomName + (currentSize + i);
            tickets.add(new Ticket(id, roomName));
        }
        System.out.println("Nhà cung cấp: Đã thêm " + count + " vé vào phòng " + roomName);

        //Gọi tất cả các quầy đang chờ
        notifyAll();
    }

    public synchronized Ticket sellTicket(String counterName) throws InterruptedException {
        // Nếu hết vé mà quầy vẫn làm (nghỉ)
        while (!hasTicketsInternal() && !isSupplierFinished) {
            System.out.println(counterName + ": Hết vé phòng " + roomName + ", đang chờ...");
            wait(); // Nghỉ tại đây cho luồng khác chạy
        }

        // Sau khi dậy, kiểm tra lại có vé ko
        for (Ticket t : tickets) {
            if (!t.isSold()) {
                t.setSold(true);
                return t;
            }
        }
        return null; // Nếu dậy mà quầy nghỉ, hết vé
    }

    private boolean hasTicketsInternal() {
        for (Ticket t : tickets) {
            if (!t.isSold()) return true;
        }
        return false;
    }

    public synchronized boolean hasTickets() {
        return hasTicketsInternal();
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
        try {
            while (true) {
                TicketPool target = Math.random() < 0.5 ? roomA : roomB;

                Ticket t = target.sellTicket(counterName);

                if (t != null) {
                    soldCount++;
                    System.out.println(counterName + " đã bán vé " + t.getTicketId());
                    Thread.sleep(100);
                } else {
                    TicketPool other = (target == roomA) ? roomB : roomA;
                    if (!other.hasTickets()) {
                        break;
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public int getSoldCount() { return soldCount; }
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
                Thread.sleep(time);

                roomA.addTickets(supplyCount);
                roomB.addTickets(supplyCount);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        roomA.setSupplierFinished();
        roomB.setSupplierFinished();
        System.out.println("Nhà cung cấp: Đã đóng cửa kho vé.");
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