package Bai5;

import java.util.ArrayList;

import java.util.List;

class Ticket {
    private String ticketId;
    private boolean isSold = false;
    private boolean isHeld = false;
    private long expire = 0;
    private boolean isVIP = false;

    public Ticket(String ticketId) { this.ticketId = ticketId; }

    public String getTicketId() { return ticketId; }
    public boolean canBeHeld() { return !isSold && !isHeld; }

    public void hold(long durationMs, boolean vip) {
        this.isHeld = true;
        this.isVIP = vip;
        this.expire = System.currentTimeMillis() + durationMs;
    }

    public void release() {
        this.isHeld = false;
        this.expire = 0;
        this.isVIP = false;
    }

    public void sell() {
        this.isSold = true;
        this.isHeld = false;
    }

    public boolean isExpired() {
        return isHeld && System.currentTimeMillis() > expire;
    }
}

class TicketPool {
    private String roomName;
    private List<Ticket> tickets = new ArrayList<>();

    public TicketPool(String roomName, int quantity) {
        this.roomName = roomName;
        for (int i = 1; i <= quantity; i++) tickets.add(new Ticket(roomName + "-" + i));
    }

    // Đặt giữ chỗ
    public synchronized Ticket holdTicket(String counterName, boolean isVIP) throws InterruptedException {
        while (true) {
            for (Ticket t : tickets) {
                if (t.canBeHeld()) {
                    t.hold(5000, isVIP); // Giữ trong 5 giây
                    return t;
                }
            }
            System.out.println(counterName + ": Phòng " + roomName + " hết vé, đang chờ...");
            wait(); // Chờ giải phóng vé hoặc khách khác hủy
        }
    }

    // Thanh toán vé đang giữ
    public synchronized void sellHeldTicket(Ticket t) {
        if (t != null) {
            t.sell();
            notifyAll(); //Báo trạng thái kho đã thay đổi
        }
    }

    // Giải phóng vé hết hạn
    public synchronized void releaseExpiredTickets() {
        boolean released = false;
        for (Ticket t : tickets) {
            if (t.isExpired()) {
                System.out.println("Vé " + t.getTicketId() + " hết hạn, trả lại kho.");
                t.release();
                released = true;
            }
        }
        if (released) {
            notifyAll();
        }
    }

    public String getRoomName() {
        return roomName;
    }
}

class BookingCounter implements Runnable {
    private String name;
    private TicketPool pool;
    private boolean isVIP;

    public BookingCounter(String name, TicketPool pool, boolean isVIP) {
        this.name = name;
        this.pool = pool;
        this.isVIP = isVIP;
    }

    @Override
    public void run() {
        try {
            // 1. Giữ chỗ
            Ticket t = pool.holdTicket(name, isVIP);
            System.out.println(name + ": Đã giữ vé " + t.getTicketId() + (isVIP ? " (VIP)" : "") + ". Thanh toán trong 5s.");

            // 2. Mô phỏng khách suy nghĩ (3s) hoặc bỏ quên (7s)
            long thinkTime = isVIP ? 3000 : (Math.random() > 0.5 ? 3000 : 7000);
            Thread.sleep(thinkTime);

            // 3. Thanh toán (chỉ thành công nếu chưa hết hạn)
            synchronized (pool) {
                if (!t.isExpired()) {
                    pool.sellHeldTicket(t);
                    System.out.println(name + ": Thanh toán thành công vé " + t.getTicketId());
                } else {
                    System.out.println(name + ": Thanh toán THẤT BẠI vì vé " + t.getTicketId() + " đã hết hạn.");
                }
            }
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}

class TimeoutManager implements Runnable {
    private List<TicketPool> pools;

    public TimeoutManager(List<TicketPool> pools) { this.pools = pools; }

    @Override
    public void run() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Thread.sleep(1000); // Kiểm tra mỗi giây
                for (TicketPool p : pools) {
                    p.releaseExpiredTickets();
                }
            } catch (InterruptedException e) { break; }
        }
    }
}

public class Main {
    public static void main(String[] args) {
        TicketPool poolA = new TicketPool("A", 2);
        List<TicketPool> allPools = new ArrayList<>();
        allPools.add(poolA);

        Thread tm = new Thread(new TimeoutManager(allPools));
        tm.setDaemon(true);
        tm.start();

        new Thread(new BookingCounter("Quầy 1", poolA, true)).start();  // Quầy 1 đặt VIP
        new Thread(new BookingCounter("Quầy 2", poolA, false)).start(); // Quầy 2 đặt thường

        try { Thread.sleep(1000); } catch (InterruptedException e) {}
        new Thread(new BookingCounter("Quầy 3", poolA, false)).start();
    }
}