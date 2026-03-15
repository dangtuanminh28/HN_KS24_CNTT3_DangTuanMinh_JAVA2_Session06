// BÁN VÉ COMBO - TRÁNH DEADLOCK
package Bai4;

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
    private boolean isFinished = false;

    public TicketPool(String roomName, int quantity) {
        this.roomName = roomName;
        this.tickets = new ArrayList<>();
        for (int i = 1; i <= quantity; i++) {
            this.tickets.add(new Ticket(roomName + i, roomName));
        }
    }

    // Phương thức nạp vé mới
    public synchronized void addTickets(int count) {
        int currentSize = tickets.size();
        for (int i = 1; i <= count; i++) {
            tickets.add(new Ticket(roomName + (currentSize + i), roomName));
        }
        System.out.println("Nhà cung cấp: Đã thêm " + count + " vé vào phòng " + roomName);
        notifyAll();
    }

    // Phương thức kết thúc
    public synchronized void setSupplierFinished() {
        this.isFinished = true;
        notifyAll();
    }

    public Ticket sellTicketInternal() {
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
    private boolean fixDeadlock;

    public BookingCounter(String counterName, TicketPool roomA, TicketPool roomB, boolean fixDeadlock) {
        this.counterName = counterName;
        this.roomA = roomA;
        this.roomB = roomB;
        this.fixDeadlock = fixDeadlock;
    }

    @Override
    public void run() {
        while (roomA.hasTickets() && roomB.hasTickets()) {
            if (!fixDeadlock) {
                // Thứ tự ngược
                if (counterName.equals("Quầy 1")) {
                    sellCombo(roomA, roomB); // Khóa A trước, B sau
                } else {
                    sellCombo(roomB, roomA); // Khóa B trước, A sau
                }
            } else {
                // CÁCH 2: PHÒNG CHỐNG DEADLOCK (Thứ tự khóa nhất quán: Luôn A trước B)
                sellCombo(roomA, roomB);
            }

            try { Thread.sleep(50); } catch (InterruptedException e) {}
        }
    }

    private void sellCombo(TicketPool firstLock, TicketPool secondLock) {
        // Khóa tài nguyên thứ nhất
        synchronized (firstLock) {
            System.out.println(counterName + ": Đã chiếm giữ khóa phòng " + firstLock.getRoomName());

            // Giả lập xử lý trễ để dễ xảy ra deadlock
            try { Thread.sleep(100); } catch (InterruptedException e) {}

            System.out.println(counterName + ": Đang chờ lấy khóa phòng " + secondLock.getRoomName() + "...");

            // Khóa tài nguyên thứ hai
            synchronized (secondLock) {
                Ticket t1 = firstLock.sellTicketInternal();
                Ticket t2 = secondLock.sellTicketInternal();

                if (t1 != null && t2 != null) {
                    System.out.println(counterName + " bán combo thành công: " + t1.getTicketId() + " & " + t2.getTicketId());
                } else {
                    System.out.println(counterName + ": Bán combo thất bại (hết vé).");
                }
            }
        }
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
    public static void main(String[] args) {
        TicketPool poolA = new TicketPool("A", 2);
        TicketPool poolB = new TicketPool("B", 3);

        BookingCounter c1 = new BookingCounter("Quầy 1", poolA, poolB, false);
        BookingCounter c2 = new BookingCounter("Quầy 2", poolA, poolB, true);

        new Thread(c1).start();
        new Thread(c2).start();
    }
}