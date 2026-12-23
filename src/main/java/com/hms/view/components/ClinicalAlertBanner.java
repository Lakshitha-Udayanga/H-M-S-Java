package com.hms.view.components;

import com.hms.config.ThemeManager;
import com.hms.model.Patient;
import com.hms.util.SvgIcons;
import net.miginfocom.swing.MigLayout;

import javax.swing.JLabel;

/**
 * High-visibility Clinical Safety Banner pinned above Diagnosis & Dispensing views whenever a patient has allergies.
 */
public class ClinicalAlertBanner extends RoundedCard {
    private final JLabel iconLbl = new JLabel();
    private final JLabel alertLbl = new JLabel();
    private final JLabel patientMetaLbl = new JLabel();

    public ClinicalAlertBanner() {
        setLayout(new MigLayout("insets 10 16 10 16, fillx", "[]12[]16[grow]"));
        setArc(12);
        iconLbl.setIcon(SvgIcons.of(SvgIcons.Name.ALERT, 20, ThemeManager.danger()));
        alertLbl.setFont(ThemeManager.fontBodyBold());
        patientMetaLbl.setFont(ThemeManager.fontBody());
        add(iconLbl);
        add(alertLbl);
        add(patientMetaLbl, "growx");
        setVisible(false);
    }

    public void showForPatient(Patient p) {
        if (p == null) {
            setVisible(false);
            return;
        }
        String meta = String.format("Patient: %s (%s)  •  NIC: %s  •  Blood: %s  •  Age: %d",
                p.getFullName(), p.getPatientCode(), p.getNicNo(), p.getBloodGroup().getLabel(), p.getAge());
        patientMetaLbl.setText(meta);
        patientMetaLbl.setForeground(ThemeManager.textPrimary());

        if (p.hasAllergies()) {
            setCustomColors(ThemeManager.dangerBg(), ThemeManager.danger());
            iconLbl.setIcon(SvgIcons.of(SvgIcons.Name.ALERT, 20, ThemeManager.danger()));
            alertLbl.setText("ALLERGY ALERT: " + p.getAllergies());
            alertLbl.setForeground(ThemeManager.danger());
        } else {
            setCustomColors(ThemeManager.successBg(), ThemeManager.success());
            iconLbl.setIcon(SvgIcons.of(SvgIcons.Name.CHECK, 20, ThemeManager.success()));
            alertLbl.setText("NO KNOWN ALLERGIES");
            alertLbl.setForeground(ThemeManager.success());
        }
        setVisible(true);
        revalidate();
        repaint();
    }
}
