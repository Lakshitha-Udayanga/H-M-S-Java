package com.hms.view.components;

import com.hms.config.ThemeManager;
import com.hms.model.Bed;
import com.hms.model.BedStatus;
import com.hms.util.SvgIcons;
import com.hms.util.ValidationUtil;
import net.miginfocom.swing.MigLayout;

import javax.swing.JLabel;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/**
 * Interactive color-coded Ward Bed Tile for the Visual Ward & Bed Occupancy Map.
 */
public class BedTileCard extends RoundedCard {
    public BedTileCard(Bed bed, Consumer<Bed> onClick) {
        setLayout(new MigLayout("insets 12 10 12 10, fillx, wrap 1, align center center"));
        setPreferredSize(new Dimension(145, 118));
        setArc(12);

        Color fg;
        Color bg;
        if (bed.getStatus() == BedStatus.OCCUPIED) {
            fg = ThemeManager.danger();
            bg = ThemeManager.dangerBg();
        } else if (bed.getStatus() == BedStatus.MAINTENANCE) {
            fg = ThemeManager.warning();
            bg = ThemeManager.warningBg();
        } else {
            fg = ThemeManager.success();
            bg = ThemeManager.successBg();
        }
        setCustomColors(bg, fg);

        JLabel icon = new JLabel(SvgIcons.of(SvgIcons.Name.BED, 22, fg), SwingConstants.CENTER);
        JLabel bedNo = new JLabel(bed.getBedNumber(), SwingConstants.CENTER);
        bedNo.setFont(ThemeManager.fontBodyBold());
        bedNo.setForeground(ThemeManager.textPrimary());

        String subText = bed.getStatus() == BedStatus.OCCUPIED && bed.getOccupiedByPatientName() != null
                ? truncate(bed.getOccupiedByPatientName(), 18)
                : ValidationUtil.formatCurrency(bed.getDailyRate()) + "/day";
        JLabel sub = new JLabel(subText, SwingConstants.CENTER);
        sub.setFont(ThemeManager.fontSmall());
        sub.setForeground(ThemeManager.textSecondary());

        PillBadge pill = new PillBadge(bed.getStatus().getLabel(), ThemeManager.cardBg(), fg);

        add(icon, "alignx center");
        add(bedNo, "alignx center");
        add(sub, "alignx center");
        add(pill, "alignx center, gaptop 2");

        setToolTipText(bed.getWardName() + " — " + bed.getBedNumber() + " (" + bed.getStatus().getLabel() + ")");
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (onClick != null) onClick.accept(bed);
            }
        });
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
