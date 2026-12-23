package com.hms.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class DashboardStats {
    private int todaysAppointments;
    private int activeInpatients;
    private int totalBeds;
    private BigDecimal todaysRevenue = BigDecimal.ZERO;
    private int lowStockMedicines;
    private int expiringMedicines;
    private int pendingLabTests;
    private int totalActivePatients;

    private List<String> chartLabels = new ArrayList<>();
    private List<Integer> chartPatientCounts = new ArrayList<>();
    private List<Double> chartRevenueThousands = new ArrayList<>();
    private List<WardOccupancy> wardOccupancies = new ArrayList<>();
    private List<Appointment> todaysQueue = new ArrayList<>();
    private List<SmartAlert> smartAlerts = new ArrayList<>();

    public static final class WardOccupancy {
        private final String wardName;
        private final int occupied;
        private final int total;

        public WardOccupancy(String wardName, int occupied, int total) {
            this.wardName = wardName;
            this.occupied = occupied;
            this.total = total;
        }

        public String wardName() { return wardName; }
        public int occupied() { return occupied; }
        public int total() { return total; }

        public int percent() {
            return total <= 0 ? 0 : (int) Math.round((occupied * 100.0) / total);
        }
    }

    public static final class SmartAlert {
        private final String severity;
        private final String badge;
        private final String message;
        private final String source;

        public SmartAlert(String severity, String badge, String message, String source) {
            this.severity = severity;
            this.badge = badge;
            this.message = message;
            this.source = source;
        }

        public String severity() { return severity; }
        public String badge() { return badge; }
        public String message() { return message; }
        public String source() { return source; }
    }

    public int getOccupancyPercent() {
        return totalBeds <= 0 ? 0 : (int) Math.round((activeInpatients * 100.0) / totalBeds);
    }

    public int getTotalAlertCount() {
        return smartAlerts.size();
    }

    public int getTodaysAppointments() { return todaysAppointments; }
    public void setTodaysAppointments(int todaysAppointments) { this.todaysAppointments = todaysAppointments; }

    public int getActiveInpatients() { return activeInpatients; }
    public void setActiveInpatients(int activeInpatients) { this.activeInpatients = activeInpatients; }

    public int getTotalBeds() { return totalBeds; }
    public void setTotalBeds(int totalBeds) { this.totalBeds = totalBeds; }

    public BigDecimal getTodaysRevenue() { return todaysRevenue; }
    public void setTodaysRevenue(BigDecimal todaysRevenue) { this.todaysRevenue = todaysRevenue; }

    public int getLowStockMedicines() { return lowStockMedicines; }
    public void setLowStockMedicines(int lowStockMedicines) { this.lowStockMedicines = lowStockMedicines; }

    public int getExpiringMedicines() { return expiringMedicines; }
    public void setExpiringMedicines(int expiringMedicines) { this.expiringMedicines = expiringMedicines; }

    public int getPendingLabTests() { return pendingLabTests; }
    public void setPendingLabTests(int pendingLabTests) { this.pendingLabTests = pendingLabTests; }

    public int getTotalActivePatients() { return totalActivePatients; }
    public void setTotalActivePatients(int totalActivePatients) { this.totalActivePatients = totalActivePatients; }

    public List<String> getChartLabels() { return chartLabels; }
    public void setChartLabels(List<String> chartLabels) { this.chartLabels = chartLabels; }

    public List<Integer> getChartPatientCounts() { return chartPatientCounts; }
    public void setChartPatientCounts(List<Integer> chartPatientCounts) { this.chartPatientCounts = chartPatientCounts; }

    public List<Double> getChartRevenueThousands() { return chartRevenueThousands; }
    public void setChartRevenueThousands(List<Double> chartRevenueThousands) { this.chartRevenueThousands = chartRevenueThousands; }

    public List<WardOccupancy> getWardOccupancies() { return wardOccupancies; }
    public void setWardOccupancies(List<WardOccupancy> wardOccupancies) { this.wardOccupancies = wardOccupancies; }

    public List<Appointment> getTodaysQueue() { return todaysQueue; }
    public void setTodaysQueue(List<Appointment> todaysQueue) { this.todaysQueue = todaysQueue; }

    public List<SmartAlert> getSmartAlerts() { return smartAlerts; }
    public void setSmartAlerts(List<SmartAlert> smartAlerts) { this.smartAlerts = smartAlerts; }
}
