package com.hms.view.patient;

import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import com.hms.config.ThemeManager;
import com.hms.model.BloodGroup;
import com.hms.model.Gender;
import com.hms.model.Patient;
import com.hms.util.ValidationUtil;
import com.hms.view.components.UiFactory;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.Dimension;
import java.awt.Window;
import java.time.LocalDate;
import java.util.function.Consumer;

/**
 * Clean modal dialog for registering or updating a Patient with real-time validation & LGoodDatePicker.
 */
public class PatientFormDialog extends JDialog {
    private final JTextField txtName = UiFactory.inputField("Full name (e.g., Nimal Perera)");
    private final JTextField txtNic = UiFactory.inputField("921452310V or 199214502310");
    private final DatePicker dobPicker;
    private final JComboBox<Gender> cmbGender = new JComboBox<>(Gender.values());
    private final JComboBox<BloodGroup> cmbBlood = new JComboBox<>(BloodGroup.values());
    private final JTextField txtPhone = UiFactory.inputField("0771234567");
    private final JTextField txtEmergency = UiFactory.inputField("Name - 077XXXXXXX");
    private final JTextField txtAddress = UiFactory.inputField("Residential address");
    private final JTextField txtAllergies = UiFactory.inputField("e.g., Penicillin (Severe), Aspirin, or None");
    private final JTextField txtChronic = UiFactory.inputField("e.g., Hypertension, Diabetes, or None");
    private final JLabel lblError = new JLabel(" ");

    private final Patient editing;
    private final Consumer<Patient> onSave;

    public PatientFormDialog(Window owner, Patient existing, Consumer<Patient> onSave) {
        super(owner, existing == null ? "Register New Patient" : "Edit Patient — " + existing.getPatientCode(),
                ModalityType.APPLICATION_MODAL);
        this.editing = existing;
        this.onSave = onSave;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        DatePickerSettings dps = new DatePickerSettings();
        dps.setFormatForDatesCommonEra("yyyy-MM-dd");
        dobPicker = new DatePicker(dps);
        dobPicker.setDate(LocalDate.of(1995, 1, 1));

        JPanel root = new JPanel(new MigLayout("insets 22 24 18 24, fillx, wrap 2", "[grow, fill]16[grow, fill]"));
        root.setBackground(ThemeManager.canvasBg());

        JLabel title = new JLabel(existing == null ? "Register New Patient" : "Update Patient Record");
        title.setFont(ThemeManager.fontTitle());
        title.setForeground(ThemeManager.textPrimary());
        root.add(title, "span 2, gapbottom 6");

        root.add(UiFactory.mutedLabel("Full Name *"));
        root.add(UiFactory.mutedLabel("Sri Lankan NIC Number *"));
        root.add(txtName, "h 36!");
        root.add(txtNic, "h 36!");

        root.add(UiFactory.mutedLabel("Date of Birth *"), "gaptop 6");
        root.add(UiFactory.mutedLabel("Contact Number *"), "gaptop 6");
        root.add(dobPicker, "h 36!");
        root.add(txtPhone, "h 36!");

        root.add(UiFactory.mutedLabel("Gender *"), "gaptop 6");
        root.add(UiFactory.mutedLabel("Blood Group *"), "gaptop 6");
        root.add(cmbGender, "h 36!");
        root.add(cmbBlood, "h 36!");

        root.add(UiFactory.mutedLabel("Address *"), "gaptop 6");
        root.add(UiFactory.mutedLabel("Emergency Contact"), "gaptop 6");
        root.add(txtAddress, "h 36!");
        root.add(txtEmergency, "h 36!");

        root.add(UiFactory.mutedLabel("Known Allergies (Triggers Safety Banner)"), "gaptop 6");
        root.add(UiFactory.mutedLabel("Chronic Conditions"), "gaptop 6");
        root.add(txtAllergies, "h 36!");
        root.add(txtChronic, "h 36!");

        lblError.setForeground(ThemeManager.danger());
        lblError.setFont(ThemeManager.fontSmall());
        root.add(lblError, "span 2, gaptop 8");

        JButton btnClear = UiFactory.secondaryButton("Clear");
        JButton btnCancel = UiFactory.secondaryButton("Cancel");
        JButton btnSave = UiFactory.primaryButton(existing == null ? "Register Patient" : "Save Changes");

        btnClear.addActionListener(e -> clearForm());
        btnCancel.addActionListener(e -> dispose());
        btnSave.addActionListener(e -> handleSave());

        JPanel actions = new JPanel(new MigLayout("insets 0, fillx", "[][grow][][]"));
        actions.setOpaque(false);
        actions.add(btnClear);
        actions.add(new JLabel(), "growx");
        actions.add(btnCancel);
        actions.add(btnSave, "gapleft 8");
        root.add(actions, "span 2, gaptop 12, growx");

        if (existing != null) {
            populate(existing);
        }

        setContentPane(root);
        setMinimumSize(new Dimension(680, 500));
        pack();
        setLocationRelativeTo(owner);
    }

    private void populate(Patient p) {
        txtName.setText(p.getFullName());
        txtNic.setText(p.getNicNo());
        dobPicker.setDate(p.getDateOfBirth());
        cmbGender.setSelectedItem(p.getGender());
        cmbBlood.setSelectedItem(p.getBloodGroup());
        txtPhone.setText(p.getContactNo());
        txtEmergency.setText(p.getEmergencyContact() != null ? p.getEmergencyContact() : "");
        txtAddress.setText(p.getAddress());
        txtAllergies.setText(p.getAllergies() != null ? p.getAllergies() : "None");
        txtChronic.setText(p.getChronicConditions() != null ? p.getChronicConditions() : "None");
    }

    private void clearForm() {
        txtName.setText("");
        txtNic.setText("");
        dobPicker.setDate(LocalDate.of(1995, 1, 1));
        txtPhone.setText("");
        txtEmergency.setText("");
        txtAddress.setText("");
        txtAllergies.setText("");
        txtChronic.setText("");
        lblError.setText(" ");
    }

    private void handleSave() {
        lblError.setText(" ");
        try {
            Patient p = editing != null ? editing : new Patient();
            p.setFullName(ValidationUtil.requireNonBlank(txtName.getText(), "Full Name"));
            p.setNicNo(ValidationUtil.requireValidNic(txtNic.getText()));
            p.setDateOfBirth(ValidationUtil.requirePastOrTodayDate(dobPicker.getDate(), "Date of Birth"));
            p.setGender((Gender) cmbGender.getSelectedItem());
            p.setBloodGroup((BloodGroup) cmbBlood.getSelectedItem());
            p.setContactNo(ValidationUtil.requireValidPhone(txtPhone.getText(), "Contact Number"));
            p.setEmergencyContact(txtEmergency.getText().trim());
            p.setAddress(ValidationUtil.requireNonBlank(txtAddress.getText(), "Address"));
            p.setAllergies(txtAllergies.getText().trim().isEmpty() ? "None" : txtAllergies.getText().trim());
            p.setChronicConditions(txtChronic.getText().trim().isEmpty() ? "None" : txtChronic.getText().trim());

            if (onSave != null) onSave.accept(p);
            dispose();
        } catch (Exception ex) {
            lblError.setText(ex.getMessage());
        }
    }
}
