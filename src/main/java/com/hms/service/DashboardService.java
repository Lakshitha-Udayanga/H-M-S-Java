package com.hms.service;

import com.hms.dao.AppointmentDao;
import com.hms.dao.BillingDao;
import com.hms.dao.LabTestDao;
import com.hms.dao.PatientDao;
import com.hms.dao.PharmacyDao;
import com.hms.dao.WardBedDao;
import com.hms.model.Appointment;
import com.hms.model.Bed;
import com.hms.model.BedStatus;
import com.hms.model.DashboardStats;
import com.hms.model.LabTest;
import com.hms.model.Medicine;
import com.hms.model.Ward;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class DashboardService {
    private final PatientDao patientDao;
    private final AppointmentDao appointmentDao;
    private final WardBedDao wardBedDao;
    private final PharmacyDao pharmacyDao;
    private final LabTestDao labTestDao;
    private final BillingDao billingDao;

    public DashboardService() {
        this(new PatientDao(), new AppointmentDao(), new WardBedDao(),
                new PharmacyDao(), new LabTestDao(), new BillingDao());
    }

    public DashboardService(PatientDao patientDao, AppointmentDao appointmentDao, WardBedDao wardBedDao,
                            PharmacyDao pharmacyDao, LabTestDao labTestDao, BillingDao billingDao) {
        this.patientDao = patientDao;
        this.appointmentDao = appointmentDao;
        this.wardBedDao = wardBedDao;
        this.pharmacyDao = pharmacyDao;
        this.labTestDao = labTestDao;
        this.billingDao = billingDao;
    }

    public DashboardStats loadLiveStats() {
        DashboardStats stats = new DashboardStats();
        LocalDate today = LocalDate.now();

        stats.setTotalActivePatients(patientDao.countActive());
        List<Appointment> todayQueue = appointmentDao.findByDate(today, null);
        stats.setTodaysQueue(todayQueue);
        stats.setTodaysAppointments((int) todayQueue.stream()
                .filter(a -> !"CANCELLED".equalsIgnoreCase(a.getStatus().name())).count());

        // Ward & Bed occupancy
        List<Ward> wards = wardBedDao.findAllWards();
        List<Bed> allBeds = wardBedDao.findAllBedsWithOccupancy(null);
        stats.setTotalBeds(allBeds.size());
        int occupiedTotal = (int) allBeds.stream().filter(b -> b.getStatus() == BedStatus.OCCUPIED).count();
        stats.setActiveInpatients(occupiedTotal);

        Map<Long, int[]> wardMap = new LinkedHashMap<>();
        for (Ward w : wards) wardMap.put(w.getWardId(), new int[]{0, 0});
        for (Bed b : allBeds) {
            int[] counts = wardMap.computeIfAbsent(b.getWardId(), k -> new int[]{0, 0});
            counts[1]++;
            if (b.getStatus() == BedStatus.OCCUPIED) counts[0]++;
        }
        List<DashboardStats.WardOccupancy> occupancies = new ArrayList<>();
        for (Ward w : wards) {
            int[] c = wardMap.getOrDefault(w.getWardId(), new int[]{0, 0});
            occupancies.add(new DashboardStats.WardOccupancy(w.getWardName(), c[0], c[1]));
        }
        stats.setWardOccupancies(occupancies);

        // Revenue today & 7-day chart series
        stats.setTodaysRevenue(billingDao.sumRevenueForDate(today));
        DateTimeFormatter dayFmt = DateTimeFormatter.ofPattern("EEE");
        List<String> labels = new ArrayList<>();
        List<Integer> apptCounts = new ArrayList<>();
        List<Double> revThousands = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            labels.add(d.format(dayFmt));
            apptCounts.add(appointmentDao.countOnDate(d));
            BigDecimal rev = billingDao.sumRevenueForDate(d);
            revThousands.add(rev.divide(BigDecimal.valueOf(1000), 2, RoundingMode.HALF_UP).doubleValue());
        }
        stats.setChartLabels(labels);
        stats.setChartPatientCounts(apptCounts);
        stats.setChartRevenueThousands(revThousands);

        // Smart Alerts: Low-stock medicines, expiring batches, pending lab tests
        List<DashboardStats.SmartAlert> alerts = new ArrayList<>();
        List<Medicine> meds = pharmacyDao.findAllMedicines(null);
        int lowStockCount = 0;
        int expiringCount = 0;
        for (Medicine m : meds) {
            if (m.isExpired()) {
                expiringCount++;
                alerts.add(new DashboardStats.SmartAlert("DANGER", "Expired",
                        m.getName() + " (Batch " + m.getBatchNo() + ") has expired!", "Pharmacy"));
            } else if (m.isExpiringSoon(30)) {
                expiringCount++;
                alerts.add(new DashboardStats.SmartAlert("WARNING", "Expiring Soon",
                        m.getName() + " expires on " + m.getExpiryDate(), "Pharmacy"));
            }
            if (m.isLowStock()) {
                lowStockCount++;
                alerts.add(new DashboardStats.SmartAlert("WARNING", "Low Stock",
                        m.getName() + " only " + m.getStockQty() + " units left (reorder: " + m.getReorderLevel() + ")", "Inventory"));
            }
        }
        stats.setLowStockMedicines(lowStockCount);
        stats.setExpiringMedicines(expiringCount);

        List<LabTest> pendingLabs = labTestDao.findAll("ALL").stream()
                .filter(l -> !"COMPLETED".equalsIgnoreCase(l.getStatus()))
                .collect(Collectors.toList());
        stats.setPendingLabTests(pendingLabs.size());
        for (LabTest lt : pendingLabs.stream().limit(4).collect(Collectors.toList())) {
            alerts.add(new DashboardStats.SmartAlert("INFO", "Lab Pending",
                    lt.getTestName() + " for " + lt.getPatientName() + " (" + lt.getPatientCode() + ")", "Laboratory"));
        }

        stats.setSmartAlerts(alerts);
        return stats;
    }
}
