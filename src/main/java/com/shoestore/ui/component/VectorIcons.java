package com.shoestore.ui.component;

import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.BiConsumer;

public final class VectorIcons {

    private VectorIcons() {
    }

    private static BasicStroke opticalStroke(int size) {
        float width = Math.min(2.35f, Math.max(1.35f, size * 0.095f));
        return new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }

    public static Icon plusIcon() {
        return plusIcon(20, UiColors.PRIMARY);
    }

    public static Icon plusIcon(int size) {
        return plusIcon(size, UiColors.PRIMARY);
    }

    public static Icon plusIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            g2.draw(new Ellipse2D.Double(s * 0.12, s * 0.12, s * 0.76, s * 0.76));
            double mid = s / 2.0;
            double arm = s * 0.21;
            g2.draw(new Line2D.Double(mid - arm, mid, mid + arm, mid));
            g2.draw(new Line2D.Double(mid, mid - arm, mid, mid + arm));
        });
    }

    public static Icon editIcon() {
        return editIcon(20, UiColors.PRIMARY);
    }

    public static Icon editIcon(int size) {
        return editIcon(size, UiColors.PRIMARY);
    }

    public static Icon editIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            GeneralPath pen = new GeneralPath();
            pen.moveTo(s * 0.22, s * 0.76);
            pen.lineTo(s * 0.28, s * 0.57);
            pen.lineTo(s * 0.66, s * 0.19);
            pen.lineTo(s * 0.80, s * 0.33);
            pen.lineTo(s * 0.42, s * 0.71);
            pen.closePath();
            g2.draw(pen);
            g2.draw(new Line2D.Double(s * 0.20, s * 0.82, s * 0.80, s * 0.82));
        });
    }

    public static Icon trashIcon() {
        return trashIcon(20, UiColors.DANGER);
    }

    public static Icon trashIcon(int size) {
        return trashIcon(size, UiColors.DANGER);
    }

    public static Icon trashIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            g2.draw(new Line2D.Double(s * 0.20, s * 0.28, s * 0.80, s * 0.28));
            g2.draw(new RoundRectangle2D.Double(s * 0.37, s * 0.15, s * 0.26, s * 0.13, 3, 3));
            g2.draw(new RoundRectangle2D.Double(s * 0.26, s * 0.28, s * 0.48, s * 0.54, 4, 4));
            g2.draw(new Line2D.Double(s * 0.42, s * 0.41, s * 0.42, s * 0.69));
            g2.draw(new Line2D.Double(s * 0.58, s * 0.41, s * 0.58, s * 0.69));
        });
    }

    public static Icon detailIcon() {
        return detailIcon(20, UiColors.PRIMARY);
    }

    public static Icon detailIcon(int size) {
        return detailIcon(size, UiColors.PRIMARY);
    }

    public static Icon detailIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            g2.draw(new Ellipse2D.Double(s * 0.13, s * 0.13, s * 0.74, s * 0.74));
            double mid = s / 2.0;
            double dot = Math.max(2.2, s * 0.14);
            g2.fill(new Ellipse2D.Double(mid - dot / 2.0, s * 0.27, dot, dot));
            g2.draw(new Line2D.Double(mid, s * 0.46, mid, s * 0.71));
        });
    }

    public static Icon refreshIcon() {
        return refreshIcon(20, UiColors.PRIMARY);
    }

    public static Icon refreshIcon(int size) {
        return refreshIcon(size, UiColors.PRIMARY);
    }

    public static Icon refreshIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            double pad = s * 0.19;
            g2.draw(new Arc2D.Double(pad, pad, s - pad * 2, s - pad * 2, 35, 290, Arc2D.OPEN));
            GeneralPath arrow = new GeneralPath();
            arrow.moveTo(s * 0.74, s * 0.20);
            arrow.lineTo(s * 0.80, s * 0.38);
            arrow.lineTo(s * 0.62, s * 0.36);
            g2.draw(arrow);
        });
    }

    public static Icon searchIcon() {
        return searchIcon(18, UiColors.TEXT_MUTED);
    }

    public static Icon searchIcon(int size) {
        return searchIcon(size, UiColors.TEXT_MUTED);
    }

    public static Icon searchIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            double r = s * 0.48;
            g2.draw(new Ellipse2D.Double(s * 0.15, s * 0.15, r, r));
            g2.draw(new Line2D.Double(s * 0.56, s * 0.56, s * 0.84, s * 0.84));
        });
    }

    public static Icon cartIcon() {
        return cartIcon(18, UiColors.PRIMARY);
    }

    public static Icon cartIcon(int size) {
        return cartIcon(size, UiColors.PRIMARY);
    }

    public static Icon cartIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            GeneralPath cart = new GeneralPath();
            cart.moveTo(s * 0.10, s * 0.22);
            cart.lineTo(s * 0.24, s * 0.22);
            cart.lineTo(s * 0.34, s * 0.64);
            cart.lineTo(s * 0.78, s * 0.64);
            cart.lineTo(s * 0.88, s * 0.32);
            cart.lineTo(s * 0.27, s * 0.32);
            g2.draw(cart);
            double wheel = Math.max(2.4, s * 0.13);
            g2.fill(new Ellipse2D.Double(s * 0.36 - wheel / 2.0, s * 0.75, wheel, wheel));
            g2.fill(new Ellipse2D.Double(s * 0.74 - wheel / 2.0, s * 0.75, wheel, wheel));
        });
    }

    public static Icon lockIcon() {
        return lockIcon(18, UiColors.TEXT_MUTED);
    }

    public static Icon lockIcon(int size) {
        return lockIcon(size, UiColors.TEXT_MUTED);
    }

    public static Icon lockIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            g2.draw(new RoundRectangle2D.Double(s * 0.20, s * 0.44, s * 0.60, s * 0.42, 4, 4));
            g2.draw(new Arc2D.Double(s * 0.32, s * 0.16, s * 0.36, s * 0.46, 0, 180, Arc2D.OPEN));
            double dot = Math.max(2.2, s * 0.13);
            g2.fill(new Ellipse2D.Double(s * 0.50 - dot / 2.0, s * 0.60, dot, dot));
        });
    }

    public static Icon checkCircleIcon() {
        return checkCircleIcon(20, UiColors.PRIMARY);
    }

    public static Icon checkCircleIcon(int size) {
        return checkCircleIcon(size, UiColors.PRIMARY);
    }

    public static Icon checkCircleIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            g2.draw(new Ellipse2D.Double(s * 0.12, s * 0.12, s * 0.76, s * 0.76));
            GeneralPath check = new GeneralPath();
            check.moveTo(s * 0.32, s * 0.52);
            check.lineTo(s * 0.45, s * 0.65);
            check.lineTo(s * 0.70, s * 0.37);
            g2.draw(check);
        });
    }

    public static Icon shoeIcon() {
        return shoeIcon(20, UiColors.PRIMARY);
    }

    public static Icon shoeIcon(int size) {
        return shoeIcon(size, UiColors.PRIMARY);
    }

    public static Icon shoeIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            GeneralPath path = new GeneralPath();
            path.moveTo(s * 0.12, s * 0.72);
            path.lineTo(s * 0.88, s * 0.72);
            path.quadTo(s * 0.90, s * 0.54, s * 0.70, s * 0.52);
            path.lineTo(s * 0.48, s * 0.44);
            path.lineTo(s * 0.40, s * 0.28);
            path.lineTo(s * 0.22, s * 0.34);
            path.quadTo(s * 0.12, s * 0.50, s * 0.12, s * 0.72);
            path.closePath();
            g2.draw(path);
            g2.draw(new Line2D.Double(s * 0.12, s * 0.64, s * 0.87, s * 0.64));
        });
    }

    public static Icon categoryIcon() {
        return categoryIcon(20, UiColors.PRIMARY);
    }

    public static Icon categoryIcon(int size) {
        return categoryIcon(size, UiColors.PRIMARY);
    }

    public static Icon categoryIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            double box = s * 0.32;
            g2.draw(new RoundRectangle2D.Double(s * 0.14, s * 0.14, box, box, 4, 4));
            g2.draw(new RoundRectangle2D.Double(s * 0.54, s * 0.14, box, box, 4, 4));
            g2.draw(new RoundRectangle2D.Double(s * 0.14, s * 0.54, box, box, 4, 4));
            g2.draw(new RoundRectangle2D.Double(s * 0.54, s * 0.54, box, box, 4, 4));
        });
    }

    public static Icon posIcon() {
        return posIcon(20, UiColors.PRIMARY);
    }

    public static Icon posIcon(int size) {
        return posIcon(size, UiColors.PRIMARY);
    }

    public static Icon posIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            g2.draw(new RoundRectangle2D.Double(s * 0.18, s * 0.14, s * 0.64, s * 0.72, 5, 5));
            g2.draw(new Line2D.Double(s * 0.30, s * 0.32, s * 0.70, s * 0.32));
            g2.draw(new Line2D.Double(s * 0.30, s * 0.48, s * 0.70, s * 0.48));
            g2.draw(new Line2D.Double(s * 0.30, s * 0.64, s * 0.55, s * 0.64));
        });
    }

    public static Icon importIcon() {
        return importIcon(20, UiColors.PRIMARY);
    }

    public static Icon importIcon(int size) {
        return importIcon(size, UiColors.PRIMARY);
    }

    public static Icon importIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            g2.draw(new RoundRectangle2D.Double(s * 0.16, s * 0.36, s * 0.68, s * 0.48, 5, 5));
            double mid = s / 2.0;
            g2.draw(new Line2D.Double(mid, s * 0.14, mid, s * 0.62));
            g2.draw(new Line2D.Double(mid - s * 0.16, s * 0.48, mid, s * 0.64));
            g2.draw(new Line2D.Double(mid + s * 0.16, s * 0.48, mid, s * 0.64));
        });
    }

    public static Icon customerIcon() {
        return customerIcon(20, UiColors.PRIMARY);
    }

    public static Icon customerIcon(int size) {
        return customerIcon(size, UiColors.PRIMARY);
    }

    public static Icon customerIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            g2.draw(new Ellipse2D.Double(s * 0.33, s * 0.16, s * 0.34, s * 0.34));
            g2.draw(new Arc2D.Double(s * 0.18, s * 0.54, s * 0.64, s * 0.44, 0, 180, Arc2D.OPEN));
        });
    }

    public static Icon employeeIcon() {
        return employeeIcon(20, UiColors.PRIMARY);
    }

    public static Icon employeeIcon(int size) {
        return employeeIcon(size, UiColors.PRIMARY);
    }

    public static Icon employeeIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            g2.draw(new RoundRectangle2D.Double(s * 0.16, s * 0.24, s * 0.68, s * 0.58, 6, 6));
            g2.draw(new RoundRectangle2D.Double(s * 0.38, s * 0.12, s * 0.24, s * 0.14, 3, 3));
            g2.draw(new Ellipse2D.Double(s * 0.28, s * 0.40, s * 0.20, s * 0.20));
            g2.draw(new Line2D.Double(s * 0.54, s * 0.45, s * 0.74, s * 0.45));
            g2.draw(new Line2D.Double(s * 0.54, s * 0.60, s * 0.72, s * 0.60));
        });
    }

    public static Icon chartIcon() {
        return chartIcon(20, UiColors.PRIMARY);
    }

    public static Icon chartIcon(int size) {
        return chartIcon(size, UiColors.PRIMARY);
    }

    public static Icon chartIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            g2.draw(new Line2D.Double(s * 0.14, s * 0.82, s * 0.86, s * 0.82));
            g2.draw(new RoundRectangle2D.Double(s * 0.20, s * 0.52, s * 0.14, s * 0.30, 2, 2));
            g2.draw(new RoundRectangle2D.Double(s * 0.43, s * 0.34, s * 0.14, s * 0.48, 2, 2));
            g2.draw(new RoundRectangle2D.Double(s * 0.66, s * 0.20, s * 0.14, s * 0.62, 2, 2));
        });
    }

    public static Icon activityIcon() {
        return activityIcon(20, UiColors.PRIMARY);
    }

    public static Icon activityIcon(int size) {
        return activityIcon(size, UiColors.PRIMARY);
    }

    public static Icon activityIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            double pad = s * 0.14;
            g2.draw(new Arc2D.Double(pad, pad, s - pad * 2, s - pad * 2, -45, 305, Arc2D.OPEN));
            GeneralPath arrow = new GeneralPath();
            arrow.moveTo(s * 0.14, s * 0.38);
            arrow.lineTo(s * 0.23, s * 0.22);
            arrow.lineTo(s * 0.34, s * 0.34);
            g2.draw(arrow);
            double mid = s / 2.0;
            g2.draw(new Line2D.Double(mid, s * 0.30, mid, mid));
            g2.draw(new Line2D.Double(mid, mid, s * 0.66, s * 0.60));
        });
    }

    public static Icon shieldIcon() {
        return shieldIcon(20, UiColors.PRIMARY);
    }

    public static Icon shieldIcon(int size) {
        return shieldIcon(size, UiColors.PRIMARY);
    }

    public static Icon shieldIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            GeneralPath shield = new GeneralPath();
            shield.moveTo(s * 0.50, s * 0.13);
            shield.lineTo(s * 0.82, s * 0.25);
            shield.lineTo(s * 0.82, s * 0.50);
            shield.quadTo(s * 0.82, s * 0.76, s * 0.50, s * 0.88);
            shield.quadTo(s * 0.18, s * 0.76, s * 0.18, s * 0.50);
            shield.lineTo(s * 0.18, s * 0.25);
            shield.closePath();
            g2.draw(shield);
            g2.draw(new Line2D.Double(s * 0.36, s * 0.51, s * 0.46, s * 0.61));
            g2.draw(new Line2D.Double(s * 0.46, s * 0.61, s * 0.65, s * 0.40));
        });
    }

    public static Icon imageIcon() {
        return imageIcon(18, UiColors.PRIMARY);
    }

    public static Icon imageIcon(int size) {
        return imageIcon(size, UiColors.PRIMARY);
    }

    public static Icon imageIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            g2.draw(new RoundRectangle2D.Double(s * 0.14, s * 0.18, s * 0.72, s * 0.64, 5, 5));
            g2.draw(new Ellipse2D.Double(s * 0.27, s * 0.30, s * 0.14, s * 0.14));
            GeneralPath hills = new GeneralPath();
            hills.moveTo(s * 0.18, s * 0.74);
            hills.lineTo(s * 0.42, s * 0.52);
            hills.lineTo(s * 0.56, s * 0.65);
            hills.lineTo(s * 0.68, s * 0.50);
            hills.lineTo(s * 0.82, s * 0.74);
            g2.draw(hills);
        });
    }

    public static Icon logoutIcon() {
        return logoutIcon(18, UiColors.DANGER);
    }

    public static Icon logoutIcon(int size) {
        return logoutIcon(size, UiColors.DANGER);
    }

    public static Icon logoutIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            g2.draw(new Arc2D.Double(s * 0.16, s * 0.16, s * 0.50, s * 0.68, 90, 180, Arc2D.OPEN));
            double mid = s / 2.0;
            g2.draw(new Line2D.Double(s * 0.38, mid, s * 0.84, mid));
            g2.draw(new Line2D.Double(s * 0.68, mid - s * 0.16, s * 0.84, mid));
            g2.draw(new Line2D.Double(s * 0.68, mid + s * 0.16, s * 0.84, mid));
        });
    }

    public static Icon userAvatarIcon() {
        return userAvatarIcon(40, UiColors.PRIMARY_DARK);
    }

    public static Icon userAvatarIcon(int size) {
        return userAvatarIcon(size, UiColors.PRIMARY_DARK);
    }

    public static Icon userAvatarIcon(int size, Color color) {
        return userAvatarIcon(size, color, "QL");
    }

    public static Icon userAvatarIcon(int size, Color color, String initials) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.fill(new Ellipse2D.Double(1, 1, s - 2, s - 2));
            g2.setColor(Color.WHITE);
            String label = (initials == null || initials.isBlank()) ? "NV" : initials.trim().toUpperCase();
            if (label.length() > 2) {
                label = label.substring(0, 2);
            }
            g2.setFont(UiFonts.bold(Math.max(12f, s * 0.36f)));
            FontMetrics fm = g2.getFontMetrics();
            int tx = (s - fm.stringWidth(label)) / 2;
            int ty = (s - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(label, tx, ty);
        });
    }

    public static Icon statusDotIcon(int diameter, Color color) {
        int safeSize = Math.max(4, diameter);
        return createIcon(safeSize, (g2, s) -> {
            g2.setColor(color);
            g2.fill(new Ellipse2D.Double(0.25, 0.25, s - 0.5, s - 0.5));
        });
    }

    public static Icon starRatingIcon(int starSize, Color color, int count) {
        int safeCount = Math.max(1, count);
        int gap = 2;
        int totalWidth = safeCount * starSize + (safeCount - 1) * gap;
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                for (int i = 0; i < safeCount; i++) {
                    double cx = x + i * (starSize + gap) + starSize / 2.0;
                    double cy = y + starSize / 2.0;
                    double outerR = starSize * 0.48;
                    double innerR = starSize * 0.21;
                    GeneralPath star = new GeneralPath();
                    for (int p = 0; p < 10; p++) {
                        double angle = -Math.PI / 2.0 + p * Math.PI / 5.0;
                        double r = (p % 2 == 0) ? outerR : innerR;
                        double px = cx + Math.cos(angle) * r;
                        double py = cy + Math.sin(angle) * r;
                        if (p == 0) {
                            star.moveTo(px, py);
                        } else {
                            star.lineTo(px, py);
                        }
                    }
                    star.closePath();
                    g2.fill(star);
                }
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return totalWidth;
            }

            @Override
            public int getIconHeight() {
                return starSize;
            }
        };
    }

    public static Icon excelIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            g2.draw(new RoundRectangle2D.Double(s * 0.16, s * 0.14, s * 0.68, s * 0.72, s * 0.12, s * 0.12));
            g2.draw(new Line2D.Double(s * 0.16, s * 0.38, s * 0.84, s * 0.38));
            g2.draw(new Line2D.Double(s * 0.16, s * 0.62, s * 0.84, s * 0.62));
            g2.draw(new Line2D.Double(s * 0.42, s * 0.14, s * 0.42, s * 0.86));
        });
    }

    public static Icon printIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            g2.draw(new Line2D.Double(s * 0.30, s * 0.34, s * 0.30, s * 0.14));
            g2.draw(new Line2D.Double(s * 0.30, s * 0.14, s * 0.70, s * 0.14));
            g2.draw(new Line2D.Double(s * 0.70, s * 0.14, s * 0.70, s * 0.34));
            g2.draw(new RoundRectangle2D.Double(s * 0.12, s * 0.34, s * 0.76, s * 0.34, s * 0.10, s * 0.10));
            g2.draw(new RoundRectangle2D.Double(s * 0.30, s * 0.56, s * 0.40, s * 0.30, s * 0.04, s * 0.04));
        });
    }

    public static Icon barcodeIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            double[] xs = {0.14, 0.24, 0.30, 0.42, 0.50, 0.58, 0.70, 0.78, 0.86};
            double[] ws = {0.06, 0.03, 0.08, 0.03, 0.05, 0.08, 0.03, 0.05, 0.03};
            for (int i = 0; i < xs.length; i++) {
                g2.fill(new java.awt.geom.Rectangle2D.Double(s * xs[i], s * 0.18, s * ws[i], s * 0.64));
            }
        });
    }

    public static Icon tagIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            GeneralPath tag = new GeneralPath();
            tag.moveTo(s * 0.16, s * 0.16);
            tag.lineTo(s * 0.50, s * 0.16);
            tag.lineTo(s * 0.86, s * 0.52);
            tag.lineTo(s * 0.52, s * 0.86);
            tag.lineTo(s * 0.16, s * 0.50);
            tag.closePath();
            g2.draw(tag);
            g2.fill(new Ellipse2D.Double(s * 0.30, s * 0.30, s * 0.10, s * 0.10));
        });
    }

    public static Icon insightIcon(int size, Color color) {
        return createIcon(size, (g2, s) -> {
            g2.setColor(color);
            g2.setStroke(opticalStroke(s));
            g2.draw(new Ellipse2D.Double(s * 0.14, s * 0.56, s * 0.18, s * 0.18));
            g2.draw(new Ellipse2D.Double(s * 0.62, s * 0.18, s * 0.20, s * 0.20));
            g2.draw(new Ellipse2D.Double(s * 0.62, s * 0.62, s * 0.20, s * 0.20));
            g2.draw(new Line2D.Double(s * 0.31, s * 0.60, s * 0.63, s * 0.34));
            g2.draw(new Line2D.Double(s * 0.32, s * 0.68, s * 0.62, s * 0.72));
        });
    }

    private static Icon createIcon(int size, BiConsumer<Graphics2D, Integer> painter) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.translate(x, y);
                painter.accept(g2, size);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }
}
