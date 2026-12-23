package com.hms.util;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Crisp, zero-dependency vector Swing Icons rendered via Java2D antialiasing (Java 8+ compatible).
 */
public final class SvgIcons {
    private SvgIcons() {}

    public enum Name {
        LOGO_CROSS, DASHBOARD, PATIENTS, APPOINTMENTS, DOCTORS,
        WARDS, DIAGNOSIS, PHARMACY, LAB, BILLING, SETTINGS,
        SEARCH, BELL, SUN, MOON, LOGOUT, ALERT, BED, PLUS, QR, PDF, CHECK
    }

    public static Icon of(Name name, int size, Color color) {
        return new VectorIcon(name, size, color);
    }

    private static final class VectorIcon implements Icon {
        private final Name name;
        private final int size;
        private final Color color;

        private VectorIcon(Name name, int size, Color color) {
            this.name = name;
            this.size = size;
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);
            double s = size / 24.0;
            g2.scale(s, s);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            switch (name) {
                case LOGO_CROSS:
                    g2.fill(new RoundRectangle2D.Double(2, 2, 20, 20, 6, 6));
                    g2.setColor(Color.WHITE);
                    g2.fill(new RoundRectangle2D.Double(10, 6, 4, 12, 1.5, 1.5));
                    g2.fill(new RoundRectangle2D.Double(6, 10, 12, 4, 1.5, 1.5));
                    break;
                case DASHBOARD:
                    g2.draw(new RoundRectangle2D.Double(3, 3, 7, 7, 2, 2));
                    g2.draw(new RoundRectangle2D.Double(14, 3, 7, 7, 2, 2));
                    g2.draw(new RoundRectangle2D.Double(3, 14, 7, 7, 2, 2));
                    g2.draw(new RoundRectangle2D.Double(14, 14, 7, 7, 2, 2));
                    break;
                case PATIENTS:
                    g2.draw(new Ellipse2D.Double(7, 4, 6, 6));
                    g2.drawArc(3, 13, 14, 10, 0, 180);
                    g2.draw(new Ellipse2D.Double(15, 6, 4, 4));
                    g2.drawArc(15, 13, 7, 8, 0, 140);
                    break;
                case APPOINTMENTS:
                    g2.draw(new RoundRectangle2D.Double(3, 5, 18, 16, 3, 3));
                    g2.drawLine(3, 10, 21, 10);
                    g2.drawLine(8, 3, 8, 7);
                    g2.drawLine(16, 3, 16, 7);
                    g2.drawLine(9, 15, 11, 17);
                    g2.drawLine(11, 17, 15, 13);
                    break;
                case DOCTORS:
                    g2.draw(new Ellipse2D.Double(8, 3, 8, 8));
                    g2.drawArc(4, 13, 16, 10, 0, 180);
                    g2.drawLine(12, 15, 12, 20);
                    g2.draw(new Line2D.Double(9.5, 17.5, 14.5, 17.5));
                    break;
                case WARDS:
                case BED:
                    g2.drawLine(3, 7, 3, 20);
                    g2.drawLine(3, 15, 21, 15);
                    g2.drawLine(21, 12, 21, 20);
                    g2.draw(new RoundRectangle2D.Double(6, 10, 5, 5, 2, 2));
                    g2.draw(new RoundRectangle2D.Double(11, 11, 10, 4, 2, 2));
                    break;
                case DIAGNOSIS: {
                    Path2D p = new Path2D.Double();
                    p.moveTo(3, 12);
                    p.lineTo(7, 12);
                    p.lineTo(9.5, 6);
                    p.lineTo(13.5, 18);
                    p.lineTo(16.5, 12);
                    p.lineTo(21, 12);
                    g2.draw(p);
                    break;
                }
                case PHARMACY:
                    g2.draw(new RoundRectangle2D.Double(5, 5, 14, 14, 7, 7));
                    g2.drawLine(7, 17, 17, 7);
                    break;
                case LAB: {
                    Path2D flask = new Path2D.Double();
                    flask.moveTo(9, 3);
                    flask.lineTo(15, 3);
                    flask.moveTo(10, 3);
                    flask.lineTo(10, 9);
                    flask.lineTo(5, 19);
                    flask.lineTo(19, 19);
                    flask.lineTo(14, 9);
                    flask.lineTo(14, 3);
                    g2.draw(flask);
                    break;
                }
                case BILLING:
                    g2.draw(new RoundRectangle2D.Double(4, 3, 16, 18, 2, 2));
                    g2.drawLine(8, 8, 16, 8);
                    g2.drawLine(8, 12, 16, 12);
                    g2.drawLine(8, 16, 13, 16);
                    break;
                case SETTINGS:
                    g2.draw(new Ellipse2D.Double(9, 9, 6, 6));
                    g2.draw(new Ellipse2D.Double(4, 4, 16, 16));
                    break;
                case SEARCH:
                    g2.draw(new Ellipse2D.Double(4, 4, 12, 12));
                    g2.draw(new Line2D.Double(14.5, 14.5, 20, 20));
                    break;
                case BELL:
                    g2.drawArc(6, 4, 12, 13, 0, 180);
                    g2.drawLine(6, 10, 5, 17);
                    g2.drawLine(18, 10, 19, 17);
                    g2.drawLine(4, 17, 20, 17);
                    g2.drawArc(10, 17, 4, 3, 180, 180);
                    break;
                case SUN:
                    g2.draw(new Ellipse2D.Double(8, 8, 8, 8));
                    g2.drawLine(12, 2, 12, 5);
                    g2.drawLine(12, 19, 12, 22);
                    g2.drawLine(2, 12, 5, 12);
                    g2.drawLine(19, 12, 22, 12);
                    break;
                case MOON:
                    g2.drawArc(5, 4, 14, 16, 55, 230);
                    g2.drawArc(9, 6, 10, 12, 95, 170);
                    break;
                case LOGOUT:
                    g2.drawLine(10, 4, 5, 4);
                    g2.drawLine(5, 4, 5, 20);
                    g2.drawLine(5, 20, 10, 20);
                    g2.drawLine(10, 12, 20, 12);
                    g2.drawLine(16, 8, 20, 12);
                    g2.drawLine(16, 16, 20, 12);
                    break;
                case ALERT: {
                    Path2D tri = new Path2D.Double();
                    tri.moveTo(12, 3);
                    tri.lineTo(21, 20);
                    tri.lineTo(3, 20);
                    tri.closePath();
                    g2.draw(tri);
                    g2.drawLine(12, 9, 12, 14);
                    g2.fill(new Ellipse2D.Double(11, 16.5, 2, 2));
                    break;
                }
                case PLUS:
                    g2.drawLine(12, 5, 12, 19);
                    g2.drawLine(5, 12, 19, 12);
                    break;
                case QR:
                    g2.draw(new RoundRectangle2D.Double(3, 3, 7, 7, 1, 1));
                    g2.draw(new RoundRectangle2D.Double(14, 3, 7, 7, 1, 1));
                    g2.draw(new RoundRectangle2D.Double(3, 14, 7, 7, 1, 1));
                    g2.fill(new RoundRectangle2D.Double(14, 14, 3, 3, 0.5, 0.5));
                    g2.fill(new RoundRectangle2D.Double(18, 18, 3, 3, 0.5, 0.5));
                    break;
                case PDF:
                    g2.draw(new RoundRectangle2D.Double(4, 2, 16, 20, 2, 2));
                    g2.drawLine(8, 9, 16, 9);
                    g2.drawLine(8, 13, 16, 13);
                    g2.drawLine(8, 17, 12, 17);
                    break;
                case CHECK:
                    g2.drawLine(5, 12, 10, 17);
                    g2.drawLine(10, 17, 19, 7);
                    break;
                default:
                    break;
            }
            g2.dispose();
        }

        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }
    }
}
