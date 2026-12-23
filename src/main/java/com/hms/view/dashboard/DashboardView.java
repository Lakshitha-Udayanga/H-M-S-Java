package com.hms.view.dashboard;

import com.hms.config.ThemeManager;
import com.hms.controller.DashboardController;
import com.hms.model.Appointment;
import com.hms.model.DashboardStats;
import com.hms.util.AsyncTask;
import com.hms.util.SvgIcons;
import com.hms.util.ValidationUtil;
import com.hms.view.components.KpiStatCard;
import com.hms.view.components.PillBadge;
import com.hms.view.components.RoundedCard;
import com.hms.view.components.ToastNotification;
import com.hms.view.components.UiFactory;
import com.hms.view.shell.RefreshableView;
import net.miginfocom.swing.MigLayout;
import org.knowm.xchart.XChartPanel;
import org.knowm.xchart.XYChart;
import org.knowm.xchart.XYChartBuilder;
import org.knowm.xchart.XYSeries;
import org.knowm.xchart.style.Styler;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;

/**
 * Hospital Operations Executive Dashboard (faithfully implements Mockup #1).
 * Live KPI cards, XChart 7-day Revenue & Visits chart, Live OPD Token Queue, Ward Occupancy Bars & Actionable Alerts.
 */
public class DashboardView extends JPanel implements RefreshableView {
    private final DashboardController controller;
    private final Consumer<String> navigateToModule;
    private final IntConsumer onAlertCountUpdated;

    private final KpiStatCard kpiAppointments;
    private final KpiStatCard kpiInpatients;
    private final KpiStatCard kpiRevenue;
    private final KpiStatCard kpiAlerts;

    private final RoundedCard chartCard = new RoundedCard(new BorderLayout());
    private final JPanel opdListPanel = new JPanel(new MigLayout("insets 8 0 0 0, fillx, wrap 1", "[grow]"));
    private final JPanel wardBarsPanel = new JPanel(new MigLayout("insets 8 0 0 0, fillx, wrap 1", "[grow]"));
    private final JPanel alertsPanel = new JPanel(new MigLayout("insets 8 0 0 0, fillx, wrap 1", "[grow]"));

    private DashboardStats latestStats;

    public DashboardView(DashboardController controller, Consumer<String> navigateToModule, IntConsumer onAlertCountUpdated) {
        this.controller = controller;
        this.navigateToModule = navigateToModule;
        this.onAlertCountUpdated = onAlertCountUpdated;

        setLayout(new MigLayout("insets 20 24 20 24, fillx, wrap 1", "[grow]"));
        setOpaque(false);

        // Top 4 KPI Cards Row
        kpiAppointments = new KpiStatCard("Today's Appointments", "0", "Active OPD Schedule",
                SvgIcons.Name.APPOINTMENTS, ThemeManager.primary(), ThemeManager.primarySoftBg(),
                () -> navigateToModule.accept("appointments"));
        kpiInpatients = new KpiStatCard("Active Inpatients", "0 / 0 Beds", "0% occupancy",
                SvgIcons.Name.WARDS, ThemeManager.info(), ThemeManager.infoBg(),
                () -> navigateToModule.accept("wards"));
        kpiRevenue = new KpiStatCard("Today's Revenue", "LKR 0.00", "Collected today",
                SvgIcons.Name.BILLING, ThemeManager.success(), ThemeManager.successBg(),
                () -> navigateToModule.accept("billing"));
        kpiAlerts = new KpiStatCard("Smart Alerts", "0 Items", "Inventory & Lab flags",
                SvgIcons.Name.ALERT, ThemeManager.warning(), ThemeManager.warningBg(),
                () -> navigateToModule.accept("pharmacy"));

        JPanel kpiRow = new JPanel(new MigLayout("insets 0, fillx", "[grow, fill]14[grow, fill]14[grow, fill]14[grow, fill]"));
        kpiRow.setOpaque(false);
        kpiRow.add(kpiAppointments, "h 112!");
        kpiRow.add(kpiInpatients, "h 112!");
        kpiRow.add(kpiRevenue, "h 112!");
        kpiRow.add(kpiAlerts, "h 112!");
        add(kpiRow, "growx");

        // Middle Asymmetric Row (60% XChart Analytics | 40% Live OPD Token Queue)
        JPanel midRow = new JPanel(new MigLayout("insets 14 0 0 0, fillx", "[grow 60, fill]16[grow 40, fill]"));
        midRow.setOpaque(false);

        chartCard.setPreferredSize(new Dimension(560, 290));
        RoundedCard opdCard = new RoundedCard(new MigLayout("insets 16 18 16 18, fill, wrap 1", "[grow]", "[][][grow]"));
        opdCard.add(UiFactory.sectionTitle("Live OPD Token Queue"));
        opdCard.add(UiFactory.mutedLabel("Today's active consultations & check-ins"));
        opdListPanel.setOpaque(false);
        opdCard.add(UiFactory.cleanScroll(opdListPanel), "grow");

        midRow.add(chartCard, "grow, h 295!");
        midRow.add(opdCard, "grow, h 295!");
        add(midRow, "growx");

        // Bottom Row (50% Ward Occupancy Bars | 50% Actionable Smart Alerts)
        JPanel botRow = new JPanel(new MigLayout("insets 14 0 0 0, fillx", "[grow 48, fill]16[grow 52, fill]"));
        botRow.setOpaque(false);

        RoundedCard wardCard = new RoundedCard(new MigLayout("insets 16 18 16 18, fill, wrap 1", "[grow]", "[][grow]"));
        wardCard.add(UiFactory.sectionTitle("Ward Bed Occupancy"));
        wardBarsPanel.setOpaque(false);
        wardCard.add(wardBarsPanel, "grow");

        RoundedCard alertCard = new RoundedCard(new MigLayout("insets 16 18 16 18, fill, wrap 1", "[grow]", "[][grow]"));
        alertCard.add(UiFactory.sectionTitle("Actionable Smart Alerts"));
        alertsPanel.setOpaque(false);
        alertCard.add(UiFactory.cleanScroll(alertsPanel), "grow");

        botRow.add(wardCard, "grow, h 240!");
        botRow.add(alertCard, "grow, h 240!");
        add(botRow, "growx");
    }

    private void renderDashboard(DashboardStats stats) {
        this.latestStats = stats;

        kpiAppointments.updateValues(String.valueOf(stats.getTodaysAppointments()),
                stats.getTotalActivePatients() + " registered active patients");
        kpiInpatients.updateValues(stats.getActiveInpatients() + " / " + stats.getTotalBeds() + " Beds",
                stats.getOccupancyPercent() + "% occupancy");
        kpiRevenue.updateValues(ValidationUtil.formatCurrency(stats.getTodaysRevenue()),
                "Live cash, card & insurance");
        kpiAlerts.updateValues(stats.getTotalAlertCount() + " Items",
                stats.getLowStockMedicines() + " Low Stock, " + stats.getPendingLabTests() + " Lab Pending");

        if (onAlertCountUpdated != null) {
            onAlertCountUpdated.accept(stats.getTotalAlertCount());
        }

        renderChart(stats);
        renderOpdQueue(stats.getTodaysQueue());
        renderWardOccupancy(stats.getWardOccupancies());
        renderAlerts(stats.getSmartAlerts());
    }

    private void renderChart(DashboardStats stats) {
        chartCard.removeAll();
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setBorder(javax.swing.BorderFactory.createEmptyBorder(14, 16, 10, 16));

        JLabel title = UiFactory.sectionTitle("Revenue (LKR '000) & Visits — Last 7 Days");
        wrap.add(title, BorderLayout.NORTH);

        XYChart chart = new XYChartBuilder().width(500).height(230).build();
        chart.getStyler().setChartBackgroundColor(ThemeManager.cardBg());
        chart.getStyler().setPlotBackgroundColor(ThemeManager.cardBg());
        chart.getStyler().setPlotBorderVisible(false);
        chart.getStyler().setPlotGridLinesColor(ThemeManager.border());
        chart.getStyler().setAxisTickLabelsColor(ThemeManager.textSecondary());
        chart.getStyler().setLegendPosition(Styler.LegendPosition.OutsideS);
        chart.getStyler().setLegendLayout(Styler.LegendLayout.Horizontal);
        chart.getStyler().setLegendBackgroundColor(ThemeManager.cardBg());
        chart.getStyler().setLegendBorderColor(ThemeManager.cardBg());
        chart.getStyler().setChartFontColor(ThemeManager.textPrimary());
        chart.getStyler().setDefaultSeriesRenderStyle(XYSeries.XYSeriesRenderStyle.Area);
        chart.getStyler().setMarkerSize(5);

        int n = Math.max(1, stats.getChartLabels().size());
        double[] x = new double[n];
        double[] rev = new double[n];
        double[] visits = new double[n];
        for (int i = 0; i < n; i++) {
            x[i] = i + 1;
            rev[i] = i < stats.getChartRevenueThousands().size() ? stats.getChartRevenueThousands().get(i) : 0;
            visits[i] = i < stats.getChartPatientCounts().size() ? stats.getChartPatientCounts().get(i) : 0;
        }
        List<String> labels = new ArrayList<>(stats.getChartLabels());
        chart.getStyler().setxAxisTickLabelsFormattingFunction(v -> {
            int idx = (int) Math.round(v) - 1;
            return (idx >= 0 && idx < labels.size()) ? labels.get(idx) : "";
        });

        XYSeries sRev = chart.addSeries("Revenue (LKR '000)", x, rev);
        sRev.setLineColor(ThemeManager.primary());
        sRev.setFillColor(new Color(13, 148, 136, 48));
        sRev.setMarkerColor(ThemeManager.primary());

        XYSeries sVis = chart.addSeries("OPD Visits", x, visits);
        sVis.setLineColor(ThemeManager.info());
        sVis.setFillColor(new Color(59, 130, 246, 36));
        sVis.setMarkerColor(ThemeManager.info());

        XChartPanel<XYChart> chartPanel = new XChartPanel<>(chart);
        chartPanel.setOpaque(false);
        wrap.add(chartPanel, BorderLayout.CENTER);
        chartCard.add(wrap, BorderLayout.CENTER);
        chartCard.revalidate();
        chartCard.repaint();
    }

    private void renderOpdQueue(List<Appointment> queue) {
        opdListPanel.removeAll();
        if (queue.isEmpty()) {
            opdListPanel.add(UiFactory.mutedLabel("No OPD appointments scheduled for today yet."), "gaptop 12");
        } else {
            for (Appointment a : queue.stream().limit(5).collect(Collectors.toList())) {
                RoundedCard row = new RoundedCard(new MigLayout("insets 8 12 8 12, fillx", "[grow][][]"));
                row.setArc(10);
                JPanel info = new JPanel(new MigLayout("insets 0, wrap 1, gapy 1"));
                info.setOpaque(false);
                JLabel tok = new JLabel("Token #" + a.getTokenNo() + " — " + a.getPatientName());
                tok.setFont(ThemeManager.fontBodyBold());
                tok.setForeground(ThemeManager.textPrimary());
                JLabel sub = UiFactory.mutedLabel(a.getDoctorName() + " • " + a.getDoctorSpecialization());
                info.add(tok);
                info.add(sub);

                JLabel timeLbl = new JLabel(a.getTimeSlot());
                timeLbl.setFont(ThemeManager.fontMono());
                timeLbl.setForeground(ThemeManager.textSecondary());

                row.add(info, "growx");
                row.add(PillBadge.forStatus(a.getStatus().getLabel()));
                row.add(timeLbl, "gapleft 8");
                opdListPanel.add(row, "growx, gaptop 5");
            }
        }
        opdListPanel.revalidate();
        opdListPanel.repaint();
    }

    private void renderWardOccupancy(List<DashboardStats.WardOccupancy> wards) {
        wardBarsPanel.removeAll();
        for (DashboardStats.WardOccupancy w : wards) {
            JPanel row = new JPanel(new MigLayout("insets 4 0 4 0, fillx", "[grow][]"));
            row.setOpaque(false);
            JLabel name = new JLabel(w.wardName() + " (" + w.occupied() + "/" + w.total() + ")");
            name.setFont(ThemeManager.fontBody());
            name.setForeground(ThemeManager.textPrimary());
            JLabel pct = new JLabel(w.percent() + "%");
            pct.setFont(ThemeManager.fontBodyBold());
            pct.setForeground(ThemeManager.textSecondary());

            JProgressBar pb = new JProgressBar(0, 100);
            pb.setValue(w.percent());
            pb.setStringPainted(false);
            pb.setForeground(w.percent() >= 80 ? ThemeManager.danger()
                    : (w.percent() >= 60 ? ThemeManager.warning() : ThemeManager.primary()));

            row.add(name, "growx");
            row.add(pct, "right, wrap");
            row.add(pb, "span 2, growx, h 8!, gaptop 3");
            wardBarsPanel.add(row, "growx");
        }
        wardBarsPanel.revalidate();
        wardBarsPanel.repaint();
    }

    private void renderAlerts(List<DashboardStats.SmartAlert> alerts) {
        alertsPanel.removeAll();
        if (alerts.isEmpty()) {
            alertsPanel.add(UiFactory.mutedLabel("All pharmacy inventory & lab operations are healthy!"), "gaptop 12");
        } else {
            for (DashboardStats.SmartAlert a : alerts.stream().limit(6).collect(Collectors.toList())) {
                RoundedCard row = new RoundedCard(new MigLayout("insets 8 12 8 12, fillx", "[][grow][]"));
                row.setArc(10);
                Color accent = "DANGER".equals(a.severity()) ? ThemeManager.danger()
                        : ("WARNING".equals(a.severity()) ? ThemeManager.warning() : ThemeManager.info());
                Color softBg = "DANGER".equals(a.severity()) ? ThemeManager.dangerBg()
                        : ("WARNING".equals(a.severity()) ? ThemeManager.warningBg() : ThemeManager.infoBg());
                row.setCustomColors(softBg, accent);

                JLabel ico = new JLabel(SvgIcons.of(SvgIcons.Name.ALERT, 16, accent));
                JLabel msg = new JLabel("<html><body style='width:290px'>" + a.message() + "</body></html>");
                msg.setFont(ThemeManager.fontSmall());
                msg.setForeground(ThemeManager.textPrimary());
                PillBadge badge = new PillBadge(a.badge(), ThemeManager.cardBg(), accent);

                row.add(ico);
                row.add(msg, "growx, gapleft 6");
                row.add(badge, "right");
                alertsPanel.add(row, "growx, gaptop 5");
            }
        }
        alertsPanel.revalidate();
        alertsPanel.repaint();
    }

    @Override
    public void refreshData() {
        AsyncTask.run(controller::loadLiveStats, this::renderDashboard,
                err -> ToastNotification.show(this, "Dashboard refresh failed: " + err.getMessage(), ToastNotification.Type.ERROR));
    }

    @Override
    public void onThemeChanged() {
        kpiAppointments.refreshTheme();
        kpiInpatients.refreshTheme();
        kpiRevenue.refreshTheme();
        kpiAlerts.refreshTheme();
        if (latestStats != null) renderDashboard(latestStats);
    }
}
