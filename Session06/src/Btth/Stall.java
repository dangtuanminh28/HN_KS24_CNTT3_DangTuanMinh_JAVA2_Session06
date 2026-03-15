//package Btth;
//
//public class Stall implements Runnable {
//    private String stallName;
//    private TrainStation trainStation;
//
//    public Stall(String stallName, TrainStation trainStation) {
//        this.stallName = stallName;
//        this.trainStation = trainStation;
//    }
//
//    public String getStallName() {
//        return stallName;
//}public void setTrainStation(TrainStation trainStation) {
//        this.trainStation = trainStation;
//    }
//    @Override
//    public void run() {
//        while (true) {
//            // Gọi hàm bán vé từ TrainStation (hàm này nên có synchronized)
//            boolean result = trainStation.sellTicket(stallName);
//
//            // Nếu không bán được nữa (hết vé) thì đóng quầy
//            if (!result) {
//                System.out.println(stallName + " thông báo: Đã hết vé!");
//                break;
//            }
//        }
//    }
//}