package com.hms.view.appointment;

import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import com.hms.config.ThemeManager;
import com.hms.controller.AppointmentController;
import com.hms.model.Appointment;
import com.hms.model.AppointmentStatus;
import com.hms.model.Doctor;
import com.hms.model.Patient;
import com.hms.service.AppointmentService;
import com.hms.util.AsyncTask;
import com.hms.view.components.RoundedCard;
import com.hms.view.components.StatusBadgeRenderer;
import com.hms.view.components.ToastNotification;
import com.hms.view.components.UiFactory;
import com.hms.view.shell.RefreshableView;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Smart Appointments & Live OPD Token Queue Workspace.
 */
public class AppointmentOpdView extends JPanel implements RefreshableView {
    private final AppointmentController controller;

    private final JComboBox<Patient> cmbPatient = new JComboBox<>();
    private final JComboBox<Doctor> cmbDoctor = new JComboBox<>();
    private final DatePicker bookingDatePicker;
    private final JComboBox<AppointmentService.TimeSlotOption> cmbSlot = new JComboBox<>();
    private final JTextField txtReason = UiFactory.inputField("Chief complaint / visit reason");

    private final DatePicker queueDatePicker;
    private final DefaultTableModel queueModel = new DefaultTableModel(
            new Object[]{"Token", "Time", "Patient", "Doctor", "Reason", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable queueTable = new JTable(queueModel);
    private List<Appointment> currentQueue = new ArrayList<>();

    public AppointmentOpdView(AppointmentController controller) {
        this.controller = controller;
        setLayout(new MigLayout("insets 20 24 20 24, fill", "[360!, fill]18[grow, fill]", "[grow]"));
        setOpaque(false);

        DatePickerSettings dps1 = new DatePickerSettings();
        dps1.setFormatForDatesCommonEra("yyyy-MM-dd");
        bookingDatePicker = new DatePicker(dps1);
        bookingDatePicker.setDate(LocalDate.now());

        DatePickerSettings dps2 = new DatePickerSettings();
        dps2.setFormatForDatesCommonEra("yyyy-MM-dd");
        queueDatePicker = new DatePicker(dps2);
        queueDatePicker.setDate(LocalDate.now());

        add(buildBookingCard(), "growy");
        add(buildQueueCard(), "grow");
    }

    private RoundedCard buildBookingCard() {
        RoundedCard card = new RoundedCard(new MigLayout("insets 20, fillx, wrap 1", "[grow, fill]"));
        card.add(UiFactory.sectionTitle("Book Smart Appointment"));
        card.add(UiFactory.mutedLabel("Auto-checks doctor slots & assigns OPD Token"), "gapbottom 12");

        cmbDoctor.addActionListener(e -> reloadSlots());
        bookingDatePicker.addDateChangeListener(e -> reloadSlots());

        JButton btnBook = UiFactory.primaryButton("Confirm Booking & Issue Token");
        btnBook.addActionListener(e -> handleBook());

        card.add(UiFactory.mutedLabel("Select Patient *"));
        card.add(cmbPatient, "h 36!, gapbottom 8");
        card.add(UiFactory.mutedLabel("Select Doctor *"));
        card.add(cmbDoctor, "h 36!, gapbottom 8");
        card.add(UiFactory.mutedLabel("Appointment Date *"));
        card.add(bookingDatePicker, "h 36!, gapbottom 8");
        card.add(UiFactory.mutedLabel("Available 30-Min Time Slot *"));
        card.add(cmbSlot, "h 36!, gapbottom 8");
        card.add(UiFactory.mutedLabel("Visit Reason / Notes"));
        card.add(txtReason, "h 36!, gapbottom 14");
        card.add(btnBook, "h 40!");
        return card;
    }

    private RoundedCard buildQueueCard() {
        RoundedCard card = new RoundedCard(new MigLayout("insets 18, fill, wrap 1", "[grow]", "[][grow][]"));

        JPanel head = new JPanel(new MigLayout("insets 0 0 10 0, fillx", "[grow][][]"));
        head.setOpaque(false);
        head.add(UiFactory.sectionTitle("Live OPD Token Queue"), "growx");
        queueDatePicker.addDateChangeListener(e -> loadQueue());
        JButton btnRefresh = UiFactory.secondaryButton("Refresh");
        btnRefresh.addActionListener(e -> loadQueue());
        head.add(queueDatePicker, "h 34!");
        head.add(btnRefresh, "h 34!");

        UiFactory.styleTable(queueTable);
        queueTable.getColumnModel().getColumn(0).setPreferredWidth(65);
        queueTable.getColumnModel().getColumn(1).setPreferredWidth(70);
        queueTable.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());

        JPanel actions = new JPanel(new MigLayout("insets 10 0 0 0, fillx", "[][][][grow][]"));
        actions.setOpaque(false);
        JButton btnCheckIn = UiFactory.secondaryButton("Check-In");
        JButton btnConsult = UiFactory.primaryButton("Call Next / Consult");
        JButton btnComplete = UiFactory.secondaryButton("Mark Completed");
        JButton btnCancel = UiFactory.dangerButton("Cancel");

        btnCheckIn.addActionListener(e -> changeSelectedStatus(AppointmentStatus.CHECKED_IN));
        btnConsult.addActionListener(e -> changeSelectedStatus(AppointmentStatus.IN_CONSULTATION));
        btnComplete.addActionListener(e -> changeSelectedStatus(AppointmentStatus.COMPLETED));
        btnCancel.addActionListener(e -> changeSelectedStatus(AppointmentStatus.CANCELLED));

        actions.add(btnCheckIn, "h 34!");
        actions.add(btnConsult, "h 34!");
        actions.add(btnComplete, "h 34!");
        actions.add(new JLabel(), "growx");
        actions.add(btnCancel, "h 34!");

        card.add(head, "growx");
        card.add(UiFactory.cleanScroll(queueTable), "grow");
        card.add(actions, "growx");
        return card;
    }

    private void reloadSlots() {
        Doctor doc = (Doctor) cmbDoctor.getSelectedItem();
        LocalDate date = bookingDatePicker.getDate();
        if (doc == null || date == null) return;
        AsyncTask.run(() -> controller.loadSlots(doc.getDoctorId(), date), slots -> {
            cmbSlot.removeAllItems();
            for (AppointmentService.TimeSlotOption opt : slots) {
                cmbSlot.addItem(opt);
            }
        }, err -> {});
    }

    private void handleBook() {
        Patient p = (Patient) cmbPatient.getSelectedItem();
        Doctor d = (Doctor) cmbDoctor.getSelectedItem();
        LocalDate date = bookingDatePicker.getDate();
        AppointmentService.TimeSlotOption opt = (AppointmentService.TimeSlotOption) cmbSlot.getSelectedItem();
        if (p == null || d == null || opt == null) {
            ToastNotification.show(this, "Please select Patient, Doctor, Date, and Slot.", ToastNotification.Type.WARNING);
            return;
        }
        if (opt.booked()) {
            ToastNotification.show(this, "Slot " + opt.slotLabel() + " is already booked! Pick an available slot.", ToastNotification.Type.ERROR);
            return;
        }
        AsyncTask.run(() -> controller.book(p.getPatientId(), d.getDoctorId(), date, opt.slotLabel(), txtReason.getText()),
                saved -> {
                    ToastNotification.show(this, "Booked! Issued OPD Token #" + saved.getTokenNo() + " at " + saved.getTimeSlot(), ToastNotification.Type.SUCCESS);
                    txtReason.setText("");
                    queueDatePicker.setDate(date);
                    reloadSlots();
                    loadQueue();
                },
                err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    private void changeSelectedStatus(AppointmentStatus nextStatus) {
        int r = queueTable.getSelectedRow();
        if (r < 0) {
            ToastNotification.show(this, "Select an appointment in the queue first.", ToastNotification.Type.WARNING);
            return;
        }
        Appointment appt = currentQueue.get(queueTable.convertRowIndexToModel(r));
        AsyncTask.runVoid(() -> controller.updateStatus(appt.getAppointmentId(), nextStatus), () -> {
            ToastNotification.show(this, "Token #" + appt.getTokenNo() + " → " + nextStatus.getLabel(), ToastNotification.Type.SUCCESS);
            loadQueue();
            reloadSlots();
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    private void loadQueue() {
        LocalDate date = queueDatePicker.getDate() != null ? queueDatePicker.getDate() : LocalDate.now();
        AsyncTask.run(() -> controller.loadAppointments(date, null), list -> {
            currentQueue = list;
            queueModel.setRowCount(0);
            for (Appointment a : list) {
                queueModel.addRow(new Object[]{
                        "#" + a.getTokenNo(), a.getTimeSlot(),
                        a.getPatientName() + " (" + a.getPatientCode() + ")",
                        a.getDoctorName(), a.getReason(), a.getStatus().getLabel()
                });
            }
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }

    @Override
    public void refreshData() {
        AsyncTask.run(() -> new Object[]{controller.listPatients(), controller.listDoctors()}, res -> {
            @SuppressWarnings("unchecked")
            List<Patient> pts = (List<Patient>) res[0];
            @SuppressWarnings("unchecked")
            List<Doctor> docs = (List<Doctor>) res[1];
            cmbPatient.removeAllItems();
            for (Patient p : pts) cmbPatient.addItem(p);
            cmbDoctor.removeAllItems();
            for (Doctor d : docs) cmbDoctor.addItem(d);
            reloadSlots();
            loadQueue();
        }, err -> ToastNotification.show(this, err.getMessage(), ToastNotification.Type.ERROR));
    }
}
