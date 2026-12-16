package com.shoestore.util;

import com.shoestore.config.DatabaseConnection;
import com.shoestore.model.Product;
import com.shoestore.ui.theme.UiColors;
import com.shoestore.ui.theme.UiFonts;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ShoeRenderer {
    private static final Color CARD_BG = UiColors.SUBTLE_INSET;
    private static final Color CARD_BORDER = UiColors.BORDER;
    private static final Map<String, BufferedImage> IMAGE_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, BufferedImage> CUTOUT_CACHE = new ConcurrentHashMap<>();

    private ShoeRenderer() {
    }

    public static ImageIcon createProductImageIcon(Product product, int width, int height) {
        if (product == null) {
            return createShoeImageIcon("Trắng", "Sneaker", width, height);
        }
        String resolvedPath = product.getImagePath();
        if ((resolvedPath == null || resolvedPath.isBlank()) && product.getProductCode() != null && !product.getProductCode().isBlank()) {
            resolvedPath = "images/shoes/" + product.getProductCode().trim().toLowerCase(Locale.ROOT) + ".png";
        }
        String badgeText = (product.getBrand() != null && !product.getBrand().isBlank())
                ? product.getBrand()
                : product.getCategoryName();
        return createShoeImageIcon(resolvedPath, product.getColor(), badgeText, width, height);
    }

    public static ImageIcon createShoeImageIcon(Product product, int width, int height) {
        return createProductImageIcon(product, width, height);
    }

    public static ImageIcon createShoeImageIcon(String imagePath, String colorName, String brandName, int width, int height) {
        int safeWidth = Math.max(40, width);
        int safeHeight = Math.max(30, height);
        BufferedImage cutout = getCutoutPhoto(imagePath);
        if (cutout != null) {
            return renderRealPhotoCard(cutout, safeWidth, safeHeight);
        }
        return renderVectorShoeCard(colorName, brandName, safeWidth, safeHeight);
    }

    public static ImageIcon createShoeImageIcon(String colorName, int width, int height) {
        return createShoeImageIcon(colorName, "Sneaker", width, height);
    }

    public static ImageIcon createShoeImageIcon(String colorName, String categoryName, int width, int height) {
        int safeWidth = Math.max(40, width);
        int safeHeight = Math.max(30, height);
        return renderVectorShoeCard(colorName, categoryName, safeWidth, safeHeight);
    }

    public static ImageIcon createCircularCategoryIcon(String imagePath, int diameter) {
        int safeSize = Math.max(36, diameter);
        BufferedImage canvas = new BufferedImage(safeSize, safeSize, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = canvas.createGraphics();
        applyHighQualityHints(g2);

        g2.setColor(UiColors.QUICK_CIRCLE_BG);
        g2.fill(new Ellipse2D.Double(1, 1, safeSize - 2, safeSize - 2));

        BufferedImage cutout = getCutoutPhoto(imagePath);
        if (cutout != null) {
            int maxW = Math.round(safeSize * 0.78f);
            int maxH = Math.round(safeSize * 0.64f);
            double scale = Math.min((double) maxW / cutout.getWidth(), (double) maxH / cutout.getHeight());
            int drawW = Math.max(1, (int) Math.round(cutout.getWidth() * scale));
            int drawH = Math.max(1, (int) Math.round(cutout.getHeight() * scale));
            int drawX = (safeSize - drawW) / 2;
            int drawY = (safeSize - drawH) / 2 - 1;

            int shadowW = Math.max(16, Math.round(drawW * 0.86f));
            int shadowH = Math.max(5, Math.round(safeSize * 0.13f));
            int shadowX = (safeSize - shadowW) / 2;
            int shadowY = Math.min(safeSize - shadowH - 4, drawY + drawH - shadowH / 2 + 1);
            paintSoftEllipticalShadow(g2, shadowX, shadowY, shadowW, shadowH, UiColors.SHADOW_NAVY_SOFT);

            Shape prevClip = g2.getClip();
            g2.setClip(new Ellipse2D.Double(2, 2, safeSize - 4, safeSize - 4));
            BufferedImage scaled = scaleDownSmoothly(cutout, drawW, drawH);
            g2.drawImage(scaled, drawX, drawY, drawW, drawH, null);
            g2.setClip(prevClip);
        }

        g2.dispose();
        return new ImageIcon(canvas);
    }

    public static ImageIcon createPedestalHeroIcon(String imagePath, int width, int height) {
        int safeWidth = Math.max(220, width);
        int safeHeight = Math.max(150, height);
        BufferedImage canvas = new BufferedImage(safeWidth, safeHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = canvas.createGraphics();
        applyHighQualityHints(g2);

        int pedLeft = Math.round(safeWidth * 0.08f);
        int pedRight = safeWidth - pedLeft;
        int pedFrontTop = safeHeight - 38;
        int pedTopEdge = pedFrontTop - 20;
        int pedBottom = safeHeight - 10;
        int topInset = 22;

        paintSoftEllipticalShadow(
                g2,
                pedLeft - 14,
                pedBottom - 7,
                (pedRight - pedLeft) + 28,
                16,
                UiColors.SHADOW_NAVY_DEEP
        );

        GeneralPath topFace = new GeneralPath();
        topFace.moveTo(pedLeft + topInset, pedTopEdge);
        topFace.lineTo(pedRight - topInset, pedTopEdge);
        topFace.lineTo(pedRight, pedFrontTop);
        topFace.lineTo(pedLeft, pedFrontTop);
        topFace.closePath();
        g2.setPaint(new GradientPaint(0, pedTopEdge, UiColors.PEDESTAL_TOP_LIGHT, 0, pedFrontTop, UiColors.PEDESTAL_TOP_DARK));
        g2.fill(topFace);

        g2.setPaint(new GradientPaint(0, pedFrontTop, UiColors.PEDESTAL_FRONT_LIGHT, 0, pedBottom, UiColors.PEDESTAL_FRONT_DARK));
        g2.fillRect(pedLeft, pedFrontTop, pedRight - pedLeft, pedBottom - pedFrontTop);

        g2.setColor(UiColors.PEDESTAL_HIGHLIGHT);
        g2.drawLine(pedLeft, pedFrontTop, pedRight, pedFrontTop);

        paintSoftEllipticalShadow(
                g2,
                Math.round(safeWidth * 0.17f),
                pedTopEdge + 4,
                Math.round(safeWidth * 0.66f),
                14,
                UiColors.SHADOW_NAVY_MID
        );

        BufferedImage cutout = getCutoutPhoto(imagePath);
        if (cutout != null) {
            int maxW = Math.round(safeWidth * 0.72f);
            int maxH = Math.max(80, pedTopEdge + 11 - 6);
            double scale = Math.min((double) maxW / cutout.getWidth(), (double) maxH / cutout.getHeight());
            int drawW = Math.max(1, (int) Math.round(cutout.getWidth() * scale));
            int drawH = Math.max(1, (int) Math.round(cutout.getHeight() * scale));
            int drawX = (safeWidth - drawW) / 2;
            int drawY = (pedTopEdge + 11) - drawH;
            BufferedImage scaled = scaleDownSmoothly(cutout, drawW, drawH);
            g2.drawImage(scaled, drawX, drawY, drawW, drawH, null);
        }

        g2.dispose();
        return new ImageIcon(canvas);
    }

    public static ImageIcon createFloatingHeroIcon(String imagePath, int width, int height) {
        int safeWidth = Math.max(140, width);
        int safeHeight = Math.max(90, height);
        BufferedImage canvas = new BufferedImage(safeWidth, safeHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = canvas.createGraphics();
        applyHighQualityHints(g2);

        paintSoftEllipticalShadow(
                g2,
                Math.round(safeWidth * 0.08f),
                safeHeight - 20,
                Math.round(safeWidth * 0.84f),
                18,
                UiColors.SHADOW_NAVY_DEEP
        );

        BufferedImage cutout = getCutoutPhoto(imagePath);
        if (cutout != null) {
            int maxW = safeWidth - 10;
            int maxH = safeHeight - 12;
            double scale = Math.min((double) maxW / cutout.getWidth(), (double) maxH / cutout.getHeight());
            int drawW = Math.max(1, (int) Math.round(cutout.getWidth() * scale));
            int drawH = Math.max(1, (int) Math.round(cutout.getHeight() * scale));
            int drawX = (safeWidth - drawW) / 2;
            int drawY = (safeHeight - 10) - drawH;
            BufferedImage scaled = scaleDownSmoothly(cutout, drawW, drawH);
            g2.drawImage(scaled, drawX, drawY, drawW, drawH, null);
        }

        g2.dispose();
        return new ImageIcon(canvas);
    }

    private static void applyHighQualityHints(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
    }

    private static void paintSoftEllipticalShadow(Graphics2D g2, int x, int y, int width, int height, Color centerColor) {
        if (width <= 2 || height <= 2) {
            return;
        }
        Graphics2D sg = (Graphics2D) g2.create();
        sg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double cx = x + width / 2.0;
        double cy = y + height / 2.0;
        double rx = width / 2.0;
        double ry = height / 2.0;
        AffineTransform transform = new AffineTransform();
        transform.translate(cx, cy);
        transform.scale(1.0, ry / rx);
        RadialGradientPaint paint = new RadialGradientPaint(
                new Point2D.Double(0, 0),
                (float) rx,
                new Point2D.Double(0, 0),
                new float[]{0.0f, 0.55f, 1.0f},
                new Color[]{
                        centerColor,
                        new Color(centerColor.getRed(), centerColor.getGreen(), centerColor.getBlue(), centerColor.getAlpha() / 3),
                        UiColors.SHADOW_TRANSPARENT
                },
                MultipleGradientPaint.CycleMethod.NO_CYCLE,
                MultipleGradientPaint.ColorSpaceType.SRGB,
                transform
        );
        sg.setPaint(paint);
        sg.fill(new Ellipse2D.Double(x, y, width, height));
        sg.dispose();
    }

    private static BufferedImage getCutoutPhoto(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) {
            return null;
        }
        String cacheKey = resolveCacheKey(imagePath.trim());
        BufferedImage cached = CUTOUT_CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        BufferedImage source = loadRealPhoto(imagePath);
        if (source == null) {
            return null;
        }
        BufferedImage cutout = extractCutoutShoe(source);
        if (cutout != null) {
            CUTOUT_CACHE.put(cacheKey, cutout);
        }
        return cutout;
    }

    private static String resolveCacheKey(String trimmedPath) {
        Path localPath = resolvePortablePath(trimmedPath);
        if (localPath != null && Files.isRegularFile(localPath)) {
            return fileKey(localPath);
        }
        if (localPath != null && !localPath.isAbsolute()) {
            Path devResourcePath = Paths.get("src", "main", "resources").resolve(localPath);
            if (Files.isRegularFile(devResourcePath)) {
                return fileKey(devResourcePath);
            }
        }
        return "res:" + normalizeResourcePath(trimmedPath);
    }

    private static String fileKey(Path path) {
        try {
            long modified = Files.getLastModifiedTime(path).toMillis();
            return "file:" + path.toAbsolutePath() + ":" + modified;
        } catch (IOException ignored) {
            return "file:" + path.toAbsolutePath();
        }
    }

    private static BufferedImage extractCutoutShoe(BufferedImage source) {
        int w = source.getWidth();
        int h = source.getHeight();
        if (w <= 4 || h <= 4) {
            return source;
        }

        int[] pixels = source.getRGB(0, 0, w, h, null, 0, w);
        int total = w * h;
        int[] bgMedian = estimateBorderMedianRgb(pixels, w, h);
        int bgR = bgMedian[0];
        int bgG = bgMedian[1];
        int bgB = bgMedian[2];
        int bgRb = bgR - bgB;
        int bgGb = bgG - bgB;
        int[][] rowBg = estimateRowBorderRgb(pixels, w, h);

        int[] grad = computeEdgeGradient(pixels, w, h);

        boolean[] isBg = new boolean[total];
        int[] queueIdx = new int[total];
        int qHead = 0;
        int qTail = 0;

        for (int x = 0; x < w; x++) {
            int topIdx = x;
            if (!isBg[topIdx]) {
                isBg[topIdx] = true;
                queueIdx[qTail++] = topIdx;
            }
            int botIdx = (h - 1) * w + x;
            if (!isBg[botIdx]) {
                isBg[botIdx] = true;
                queueIdx[qTail++] = botIdx;
            }
        }
        for (int y = 0; y < h; y++) {
            int leftIdx = y * w;
            if (!isBg[leftIdx]) {
                isBg[leftIdx] = true;
                queueIdx[qTail++] = leftIdx;
            }
            int rightIdx = y * w + (w - 1);
            if (!isBg[rightIdx]) {
                isBg[rightIdx] = true;
                queueIdx[qTail++] = rightIdx;
            }
        }

        int[] dxs = {1, -1, 0, 0};
        int[] dys = {0, 0, 1, -1};

        while (qHead < qTail) {
            int cur = queueIdx[qHead++];
            int c0 = pixels[cur];
            int r0 = (c0 >> 16) & 0xFF;
            int g0 = (c0 >> 8) & 0xFF;
            int b0 = c0 & 0xFF;
            int x = cur % w;
            int y = cur / w;

            for (int k = 0; k < 4; k++) {
                int nx = x + dxs[k];
                int ny = y + dys[k];
                if (nx < 0 || nx >= w || ny < 0 || ny >= h) {
                    continue;
                }
                int nIdx = ny * w + nx;
                if (isBg[nIdx]) {
                    continue;
                }
                int c1 = pixels[nIdx];
                int r1 = (c1 >> 16) & 0xFF;
                int g1 = (c1 >> 8) & 0xFF;
                int b1 = c1 & 0xFF;

                int stepDiff = Math.max(Math.abs(r1 - r0), Math.max(Math.abs(g1 - g0), Math.abs(b1 - b0)));
                int stepChroma = Math.max(
                        Math.abs((g1 - b1) - (g0 - b0)),
                        Math.abs((r1 - b1) - (r0 - b0))
                );
                int medDiff = Math.max(Math.abs(r1 - bgR), Math.max(Math.abs(g1 - bgG), Math.abs(b1 - bgB)));
                int medChroma = Math.max(Math.abs((g1 - b1) - bgGb), Math.abs((r1 - b1) - bgRb));
                int lum1 = (r1 + g1 + b1) / 3;

                boolean pureBackdrop = medDiff <= 18 && medChroma <= 4 && stepDiff <= 6 && stepChroma <= 3 && grad[nIdx] <= 7;
                boolean castShadow = lum1 >= 178 && r1 <= bgR + 5 && g1 <= bgG + 5 && b1 <= bgB + 5
                        && medDiff <= 58 && medChroma <= 3 && stepDiff <= 5 && stepChroma <= 2 && grad[nIdx] <= 7;

                boolean floorBackdrop = false;
                if (ny >= (h * 78) / 100 && lum1 <= 243) {
                    int rBgR = rowBg[ny][0];
                    int rBgG = rowBg[ny][1];
                    int rBgB = rowBg[ny][2];
                    int rowDiff = Math.max(Math.abs(r1 - rBgR), Math.max(Math.abs(g1 - rBgG), Math.abs(b1 - rBgB)));
                    int rowChroma = Math.max(
                            Math.abs((g1 - b1) - (rBgG - rBgB)),
                            Math.abs((r1 - b1) - (rBgR - rBgB))
                    );
                    floorBackdrop = rowDiff <= 18 && rowChroma <= 3 && stepDiff <= 6 && stepChroma <= 2 && grad[nIdx] <= 11;
                }

                if (pureBackdrop || castShadow || floorBackdrop) {
                    isBg[nIdx] = true;
                    queueIdx[qTail++] = nIdx;
                }
            }
        }

        int[] bestComp = findLargestComponent(isBg, w, h);
        if (bestComp.length < 32) {
            return source;
        }

        boolean[] fgMask = new boolean[total];
        for (int idx : bestComp) {
            fgMask[idx] = true;
        }

        boolean[] extBg = floodExteriorBackground(fgMask, w, h, queueIdx);
        preserveBackdropHolesAndFillSolidInterior(fgMask, extBg, pixels, w, h, bgR, bgG, bgB, bgRb, bgGb, queueIdx);
        extBg = floodExteriorBackground(fgMask, w, h, queueIdx);

        peelStudioFringe(fgMask, extBg, pixels, grad, rowBg, w, h);
        extBg = floodExteriorBackground(fgMask, w, h, queueIdx);

        int[] distFromBg = computeDistanceFromBg(fgMask, w, h, queueIdx);

        BufferedImage argb = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int minX = w;
        int minY = h;
        int maxX = -1;
        int maxY = -1;

        for (int y = 0; y < h; y++) {
            int rBgR = rowBg[y][0];
            int rBgG = rowBg[y][1];
            int rBgB = rowBg[y][2];
            for (int x = 0; x < w; x++) {
                int pos = y * w + x;
                if (!fgMask[pos]) {
                    argb.setRGB(x, y, 0x00000000);
                    continue;
                }
                int dist = distFromBg[pos];
                int outArgb;
                if (dist <= 2) {
                    outArgb = decontaminateEdgePixel(pixels, fgMask, distFromBg, w, h, x, y, dist, rBgR, rBgG, rBgB);
                } else {
                    outArgb = 0xFF000000 | (pixels[pos] & 0x00FFFFFF);
                }
                int outAlpha = (outArgb >>> 24) & 0xFF;
                if (outAlpha < 16) {
                    argb.setRGB(x, y, 0x00000000);
                    continue;
                }
                argb.setRGB(x, y, outArgb);
                minX = Math.min(minX, x);
                minY = Math.min(minY, y);
                maxX = Math.max(maxX, x);
                maxY = Math.max(maxY, y);
            }
        }

        if (maxX <= minX || maxY <= minY) {
            return argb;
        }
        return argb.getSubimage(minX, minY, (maxX - minX) + 1, (maxY - minY) + 1);
    }

    private static int[][] estimateRowBorderRgb(int[] pixels, int w, int h) {
        int[][] rowBg = new int[h][3];
        int strip = Math.min(8, Math.max(2, w / 40));
        int[] rs = new int[strip * 2];
        int[] gs = new int[strip * 2];
        int[] bs = new int[strip * 2];
        for (int y = 0; y < h; y++) {
            int idx = 0;
            for (int dx = 0; dx < strip; dx++) {
                int left = pixels[y * w + dx];
                rs[idx] = (left >> 16) & 0xFF;
                gs[idx] = (left >> 8) & 0xFF;
                bs[idx] = left & 0xFF;
                idx++;
                int right = pixels[y * w + (w - 1 - dx)];
                rs[idx] = (right >> 16) & 0xFF;
                gs[idx] = (right >> 8) & 0xFF;
                bs[idx] = right & 0xFF;
                idx++;
            }
            Arrays.sort(rs);
            Arrays.sort(gs);
            Arrays.sort(bs);
            rowBg[y][0] = rs[strip];
            rowBg[y][1] = gs[strip];
            rowBg[y][2] = bs[strip];
        }
        return rowBg;
    }

    private static int[] estimateBorderMedianRgb(int[] pixels, int w, int h) {
        int count = 2 * w + 2 * h;
        int[] rs = new int[count];
        int[] gs = new int[count];
        int[] bs = new int[count];
        int idx = 0;
        for (int x = 0; x < w; x++) {
            int top = pixels[x];
            rs[idx] = (top >> 16) & 0xFF;
            gs[idx] = (top >> 8) & 0xFF;
            bs[idx] = top & 0xFF;
            idx++;
            int bot = pixels[(h - 1) * w + x];
            rs[idx] = (bot >> 16) & 0xFF;
            gs[idx] = (bot >> 8) & 0xFF;
            bs[idx] = bot & 0xFF;
            idx++;
        }
        for (int y = 0; y < h; y++) {
            int left = pixels[y * w];
            rs[idx] = (left >> 16) & 0xFF;
            gs[idx] = (left >> 8) & 0xFF;
            bs[idx] = left & 0xFF;
            idx++;
            int right = pixels[y * w + (w - 1)];
            rs[idx] = (right >> 16) & 0xFF;
            gs[idx] = (right >> 8) & 0xFF;
            bs[idx] = right & 0xFF;
            idx++;
        }
        Arrays.sort(rs);
        Arrays.sort(gs);
        Arrays.sort(bs);
        return new int[]{rs[count / 2], gs[count / 2], bs[count / 2]};
    }

    private static int[] computeEdgeGradient(int[] pixels, int w, int h) {
        int[] grad = new int[w * h];
        for (int y = 1; y < h - 1; y++) {
            for (int x = 1; x < w - 1; x++) {
                int c0 = pixels[y * w + x];
                int r0 = (c0 >> 16) & 0xFF;
                int g0 = (c0 >> 8) & 0xFF;
                int b0 = c0 & 0xFF;
                int gb0 = g0 - b0;
                int maxDiff = 0;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        if (dx == 0 && dy == 0) {
                            continue;
                        }
                        int c1 = pixels[(y + dy) * w + (x + dx)];
                        int r1 = (c1 >> 16) & 0xFF;
                        int g1 = (c1 >> 8) & 0xFF;
                        int b1 = c1 & 0xFF;
                        int diff = Math.max(
                                Math.max(Math.abs(r1 - r0), Math.abs(g1 - g0)),
                                Math.max(Math.abs(b1 - b0), Math.abs((g1 - b1) - gb0) * 2)
                        );
                        if (diff > maxDiff) {
                            maxDiff = diff;
                        }
                    }
                }
                grad[y * w + x] = maxDiff;
            }
        }
        return grad;
    }

    private static int[] findLargestComponent(boolean[] isBg, int w, int h) {
        int total = w * h;
        boolean[] visited = new boolean[total];
        int[] queue = new int[total];
        int[] best = new int[0];
        int[] dxs = {1, -1, 0, 0};
        int[] dys = {0, 0, 1, -1};
        for (int i = 0; i < total; i++) {
            if (!isBg[i] && !visited[i]) {
                int head = 0;
                int tail = 0;
                visited[i] = true;
                queue[tail++] = i;
                while (head < tail) {
                    int cur = queue[head++];
                    int cx = cur % w;
                    int cy = cur / w;
                    for (int k = 0; k < 4; k++) {
                        int nx = cx + dxs[k];
                        int ny = cy + dys[k];
                        if (nx >= 0 && nx < w && ny >= 0 && ny < h) {
                            int nIdx = ny * w + nx;
                            if (!isBg[nIdx] && !visited[nIdx]) {
                                visited[nIdx] = true;
                                queue[tail++] = nIdx;
                            }
                        }
                    }
                }
                if (tail > best.length) {
                    best = Arrays.copyOf(queue, tail);
                }
            }
        }
        return best;
    }

    private static boolean[] floodExteriorBackground(boolean[] fgMask, int w, int h, int[] queueIdx) {
        int total = w * h;
        boolean[] extBg = new boolean[total];
        int eHead = 0;
        int eTail = 0;
        for (int x = 0; x < w; x++) {
            int topIdx = x;
            if (!fgMask[topIdx] && !extBg[topIdx]) {
                extBg[topIdx] = true;
                queueIdx[eTail++] = topIdx;
            }
            int botIdx = (h - 1) * w + x;
            if (!fgMask[botIdx] && !extBg[botIdx]) {
                extBg[botIdx] = true;
                queueIdx[eTail++] = botIdx;
            }
        }
        for (int y = 0; y < h; y++) {
            int leftIdx = y * w;
            if (!fgMask[leftIdx] && !extBg[leftIdx]) {
                extBg[leftIdx] = true;
                queueIdx[eTail++] = leftIdx;
            }
            int rightIdx = y * w + (w - 1);
            if (!fgMask[rightIdx] && !extBg[rightIdx]) {
                extBg[rightIdx] = true;
                queueIdx[eTail++] = rightIdx;
            }
        }
        int[] dxs = {1, -1, 0, 0};
        int[] dys = {0, 0, 1, -1};
        while (eHead < eTail) {
            int cur = queueIdx[eHead++];
            int cx = cur % w;
            int cy = cur / w;
            for (int k = 0; k < 4; k++) {
                int nx = cx + dxs[k];
                int ny = cy + dys[k];
                if (nx >= 0 && nx < w && ny >= 0 && ny < h) {
                    int nIdx = ny * w + nx;
                    if (!fgMask[nIdx] && !extBg[nIdx]) {
                        extBg[nIdx] = true;
                        queueIdx[eTail++] = nIdx;
                    }
                }
            }
        }
        return extBg;
    }

    private static void preserveBackdropHolesAndFillSolidInterior(boolean[] fgMask, boolean[] extBg, int[] pixels,
                                                                  int w, int h, int bgR, int bgG, int bgB,
                                                                  int bgRb, int bgGb, int[] queue) {
        int total = w * h;
        boolean[] holeVisited = new boolean[total];
        int[] dxs = {1, -1, 0, 0};
        int[] dys = {0, 0, 1, -1};
        for (int i = 0; i < total; i++) {
            if (fgMask[i] || extBg[i] || holeVisited[i]) {
                continue;
            }
            int head = 0;
            int tail = 0;
            holeVisited[i] = true;
            queue[tail++] = i;
            long sumR = 0;
            long sumG = 0;
            long sumB = 0;
            int darkBorderCount = 0;
            int borderCount = 0;
            while (head < tail) {
                int cur = queue[head++];
                int c = pixels[cur];
                sumR += (c >> 16) & 0xFF;
                sumG += (c >> 8) & 0xFF;
                sumB += c & 0xFF;
                int cx = cur % w;
                int cy = cur / w;
                for (int k = 0; k < 4; k++) {
                    int nx = cx + dxs[k];
                    int ny = cy + dys[k];
                    if (nx < 0 || nx >= w || ny < 0 || ny >= h) {
                        continue;
                    }
                    int nIdx = ny * w + nx;
                    if (fgMask[nIdx]) {
                        int fc = pixels[nIdx];
                        int fLum = (((fc >> 16) & 0xFF) + ((fc >> 8) & 0xFF) + (fc & 0xFF)) / 3;
                        if (fLum <= 135) {
                            darkBorderCount++;
                        }
                        borderCount++;
                    } else if (!extBg[nIdx] && !holeVisited[nIdx]) {
                        holeVisited[nIdx] = true;
                        queue[tail++] = nIdx;
                    }
                }
            }
            int meanR = (int) (sumR / Math.max(1, tail));
            int meanG = (int) (sumG / Math.max(1, tail));
            int meanB = (int) (sumB / Math.max(1, tail));
            int meanDiff = Math.max(Math.abs(meanR - bgR), Math.max(Math.abs(meanG - bgG), Math.abs(meanB - bgB)));
            int meanChroma = Math.max(Math.abs((meanG - meanB) - bgGb), Math.abs((meanR - meanB) - bgRb));
            boolean surroundedByDark = borderCount > 0 && (darkBorderCount * 100 / borderCount) >= 85;

            boolean isBackdropOpening = tail >= 18 && meanDiff <= 8 && meanChroma <= 2 && surroundedByDark;
            if (!isBackdropOpening) {
                for (int j = 0; j < tail; j++) {
                    fgMask[queue[j]] = true;
                }
            }
        }

        boolean[] openBg = new boolean[total];
        int oHead = 0;
        int oTail = 0;
        for (int i = 0; i < total; i++) {
            if (!fgMask[i] && !extBg[i]) {
                openBg[i] = true;
                queue[oTail++] = i;
            }
        }
        while (oHead < oTail) {
            int cur = queue[oHead++];
            int cx = cur % w;
            int cy = cur / w;
            for (int k = 0; k < 4; k++) {
                int nx = cx + dxs[k];
                int ny = cy + dys[k];
                if (nx < 0 || nx >= w || ny < 0 || ny >= h) {
                    continue;
                }
                int nIdx = ny * w + nx;
                if (fgMask[nIdx] && !openBg[nIdx]) {
                    int c = pixels[nIdx];
                    int r = (c >> 16) & 0xFF;
                    int g = (c >> 8) & 0xFF;
                    int b = c & 0xFF;
                    int diff = Math.max(Math.abs(r - bgR), Math.max(Math.abs(g - bgG), Math.abs(b - bgB)));
                    int chroma = Math.max(Math.abs((g - b) - bgGb), Math.abs((r - b) - bgRb));
                    if (diff <= 22 && chroma <= 4) {
                        fgMask[nIdx] = false;
                        openBg[nIdx] = true;
                        queue[oTail++] = nIdx;
                    }
                }
            }
        }
    }

    private static void peelStudioFringe(boolean[] fgMask, boolean[] extBg, int[] pixels, int[] grad,
                                         int[][] rowBg, int w, int h) {
        int total = w * h;
        boolean[] peel = new boolean[total];
        for (int pass = 0; pass < 3; pass++) {
            Arrays.fill(peel, false);
            boolean any = false;
            for (int y = 1; y < h - 1; y++) {
                int rBgR = rowBg[y][0];
                int rBgG = rowBg[y][1];
                int rBgB = rowBg[y][2];
                int rBgRb = rBgR - rBgB;
                int rBgGb = rBgG - rBgB;
                for (int x = 1; x < w - 1; x++) {
                    int pos = y * w + x;
                    if (!fgMask[pos]) {
                        continue;
                    }
                    boolean touchesBg = !fgMask[pos - 1] || !fgMask[pos + 1] || !fgMask[pos - w] || !fgMask[pos + w];
                    if (!touchesBg) {
                        continue;
                    }
                    int c = pixels[pos];
                    int r = (c >> 16) & 0xFF;
                    int g = (c >> 8) & 0xFF;
                    int b = c & 0xFF;
                    int lum = (r + g + b) / 3;
                    int rowDiff = Math.max(Math.abs(r - rBgR), Math.max(Math.abs(g - rBgG), Math.abs(b - rBgB)));
                    int rowChroma = Math.max(Math.abs((g - b) - rBgGb), Math.abs((r - b) - rBgRb));

                    boolean warmBackdropFringe = rowDiff <= 18 && rowChroma <= 2 && lum >= 210;
                    boolean softShadowEdge = pass < 2 && rowDiff <= 44 && rowChroma <= 3 && lum >= 184 && grad[pos] <= 22;
                    if (warmBackdropFringe || softShadowEdge) {
                        peel[pos] = true;
                        any = true;
                    }
                }
            }
            if (!any) {
                break;
            }
            for (int i = 0; i < total; i++) {
                if (peel[i]) {
                    fgMask[i] = false;
                    extBg[i] = true;
                }
            }
        }
    }

    private static int[] computeDistanceFromBg(boolean[] fgMask, int w, int h, int[] queue) {
        int total = w * h;
        int[] dist = new int[total];
        Arrays.fill(dist, 99);
        int head = 0;
        int tail = 0;
        for (int i = 0; i < total; i++) {
            if (!fgMask[i]) {
                dist[i] = 0;
                queue[tail++] = i;
            }
        }
        int[] dxs = {1, -1, 0, 0};
        int[] dys = {0, 0, 1, -1};
        while (head < tail) {
            int cur = queue[head++];
            int nextDist = dist[cur] + 1;
            if (nextDist > 4) {
                continue;
            }
            int cx = cur % w;
            int cy = cur / w;
            for (int k = 0; k < 4; k++) {
                int nx = cx + dxs[k];
                int ny = cy + dys[k];
                if (nx >= 0 && nx < w && ny >= 0 && ny < h) {
                    int nIdx = ny * w + nx;
                    if (dist[nIdx] > nextDist) {
                        dist[nIdx] = nextDist;
                        queue[tail++] = nIdx;
                    }
                }
            }
        }
        return dist;
    }

    private static int decontaminateEdgePixel(int[] pixels, boolean[] fgMask, int[] distFromBg,
                                              int w, int h, int x, int y, int dist,
                                              int bgR, int bgG, int bgB) {
        int c = pixels[y * w + x];
        int pr = (c >> 16) & 0xFF;
        int pg = (c >> 8) & 0xFF;
        int pb = c & 0xFF;

        long sumR = 0;
        long sumG = 0;
        long sumB = 0;
        int interiorCount = 0;
        int radius = 3;
        for (int dy = -radius; dy <= radius; dy++) {
            int ny = y + dy;
            if (ny < 0 || ny >= h) {
                continue;
            }
            for (int dx = -radius; dx <= radius; dx++) {
                int nx = x + dx;
                if (nx < 0 || nx >= w) {
                    continue;
                }
                int nIdx = ny * w + nx;
                if (fgMask[nIdx] && distFromBg[nIdx] >= 3) {
                    int ic = pixels[nIdx];
                    sumR += (ic >> 16) & 0xFF;
                    sumG += (ic >> 8) & 0xFF;
                    sumB += ic & 0xFF;
                    interiorCount++;
                }
            }
        }

        if (interiorCount == 0) {
            int alpha = dist == 1 ? 180 : 235;
            return (alpha << 24) | (pr << 16) | (pg << 8) | pb;
        }

        double fr = (double) sumR / interiorCount;
        double fg = (double) sumG / interiorCount;
        double fb = (double) sumB / interiorCount;

        double vr = fr - bgR;
        double vg = fg - bgG;
        double vb = fb - bgB;
        double lenSq = vr * vr + vg * vg + vb * vb;

        if (lenSq < 625.0) {
            int alpha = dist == 1 ? 205 : 255;
            return (alpha << 24) | (pr << 16) | (pg << 8) | pb;
        }

        double dr = pr - bgR;
        double dg = pg - bgG;
        double db = pb - bgB;
        double t = (dr * vr + dg * vg + db * vb) / lenSq;
        double clampedT = Math.max(0.0, Math.min(1.0, t));

        double projR = clampedT * vr;
        double projG = clampedT * vg;
        double projB = clampedT * vb;
        double perpDist = Math.sqrt(
                (dr - projR) * (dr - projR)
                        + (dg - projG) * (dg - projG)
                        + (db - projB) * (db - projB)
        );

        if (perpDist > 42.0) {
            int alpha = dist == 1 ? 210 : 255;
            return (alpha << 24) | (pr << 16) | (pg << 8) | pb;
        }

        double alphaFactor = dist == 1 ? Math.min(clampedT, 0.92) : Math.min(1.0, Math.max(clampedT, 0.85));
        if (alphaFactor < 0.14) {
            return 0x00000000;
        }

        double unmixR = clampChannel((pr - (1.0 - alphaFactor) * bgR) / alphaFactor);
        double unmixG = clampChannel((pg - (1.0 - alphaFactor) * bgG) / alphaFactor);
        double unmixB = clampChannel((pb - (1.0 - alphaFactor) * bgB) / alphaFactor);

        double blendWeight = dist == 1 ? 0.65 : 0.35;
        int outR = (int) Math.round(clampChannel(unmixR * (1.0 - blendWeight) + fr * blendWeight));
        int outG = (int) Math.round(clampChannel(unmixG * (1.0 - blendWeight) + fg * blendWeight));
        int outB = (int) Math.round(clampChannel(unmixB * (1.0 - blendWeight) + fb * blendWeight));
        int outA = (int) Math.round(clampChannel(alphaFactor * 255.0));
        return (outA << 24) | (outR << 16) | (outG << 8) | outB;
    }

    private static double clampChannel(double value) {
        return Math.max(0.0, Math.min(255.0, value));
    }

    private static BufferedImage loadRealPhoto(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) {
            return null;
        }
        String trimmed = imagePath.trim();
        Path localPath = resolvePortablePath(trimmed);
        if (localPath != null && Files.isRegularFile(localPath)) {
            return readFileCached(localPath);
        }
        if (localPath != null && !localPath.isAbsolute()) {
            Path appHomeFile = DatabaseConnection.getAppHome().resolve(localPath);
            if (Files.isRegularFile(appHomeFile)) {
                return readFileCached(appHomeFile);
            }
            Path devResourcePath = Paths.get("src", "main", "resources").resolve(localPath);
            if (Files.isRegularFile(devResourcePath)) {
                return readFileCached(devResourcePath);
            }
            Path appHomeDevResource = DatabaseConnection.getAppHome().resolve("src").resolve("main").resolve("resources").resolve(localPath);
            if (Files.isRegularFile(appHomeDevResource)) {
                return readFileCached(appHomeDevResource);
            }
        }
        String resourceKey = normalizeResourcePath(trimmed);
        BufferedImage cachedResource = IMAGE_CACHE.get("res:" + resourceKey);
        if (cachedResource != null) {
            return cachedResource;
        }
        URL resourceUrl = ShoeRenderer.class.getResource(resourceKey);
        if (resourceUrl != null) {
            try {
                BufferedImage decoded = ImageIO.read(resourceUrl);
                if (decoded != null) {
                    IMAGE_CACHE.put("res:" + resourceKey, decoded);
                    return decoded;
                }
            } catch (IOException ignored) {
            }
        }
        return null;
    }

    private static BufferedImage readFileCached(Path path) {
        try {
            long modified = Files.getLastModifiedTime(path).toMillis();
            String key = "file:" + path.toAbsolutePath() + ":" + modified;
            BufferedImage cached = IMAGE_CACHE.get(key);
            if (cached != null) {
                return cached;
            }
            BufferedImage decoded = ImageIO.read(path.toFile());
            if (decoded != null) {
                IMAGE_CACHE.put(key, decoded);
            }
            return decoded;
        } catch (IOException exception) {
            return null;
        }
    }

    private static Path resolvePortablePath(String rawPath) {
        try {
            Path direct = Paths.get(rawPath);
            if (direct.isAbsolute()) {
                return direct;
            }
        } catch (InvalidPathException ignored) {
        }
        String[] segments = rawPath.split("[/\\\\]+");
        String[] cleanSegments = Arrays.stream(segments).filter(s -> !s.isEmpty()).toArray(String[]::new);
        if (cleanSegments.length == 0) {
            return null;
        }
        try {
            if (cleanSegments.length == 1) {
                return Paths.get(cleanSegments[0]);
            }
            return Paths.get(cleanSegments[0], Arrays.copyOfRange(cleanSegments, 1, cleanSegments.length));
        } catch (InvalidPathException exception) {
            return null;
        }
    }

    private static String normalizeResourcePath(String rawPath) {
        String forward = rawPath.replace('\\', '/');
        while (forward.startsWith("/")) {
            forward = forward.substring(1);
        }
        return "/" + forward;
    }

    private static ImageIcon renderRealPhotoCard(BufferedImage cutout, int width, int height) {
        BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = canvas.createGraphics();
        applyHighQualityHints(g2);

        Rectangle2D.Double cardShape = new Rectangle2D.Double(0, 0, width, height);
        g2.setColor(CARD_BG);
        g2.fill(cardShape);

        int padX = Math.max(4, width / 11);
        int padY = Math.max(4, height / 9);
        int availWidth = Math.max(16, width - padX * 2);
        int availHeight = Math.max(16, height - padY * 2);

        double scale = Math.min((double) availWidth / cutout.getWidth(), (double) availHeight / cutout.getHeight());
        int targetW = Math.max(1, (int) Math.round(cutout.getWidth() * scale));
        int targetH = Math.max(1, (int) Math.round(cutout.getHeight() * scale));
        int drawX = (width - targetW) / 2;
        int drawY = (height - targetH) / 2;

        if (width >= 70) {
            int shadowH = Math.max(7, Math.round(height * 0.10f));
            int shadowW = Math.max(22, Math.round(targetW * 0.88f));
            int shadowX = (width - shadowW) / 2;
            int shadowY = Math.min(height - shadowH - 2, drawY + targetH - shadowH / 2);
            paintSoftEllipticalShadow(g2, shadowX, shadowY, shadowW, shadowH, UiColors.SHADOW_NAVY_SOFT);
        }

        BufferedImage scaledPhoto = scaleDownSmoothly(cutout, targetW, targetH);

        Shape previousClip = g2.getClip();
        g2.setClip(new Rectangle2D.Double(1, 1, width - 2, height - 2));
        g2.drawImage(scaledPhoto, drawX, drawY, targetW, targetH, null);
        g2.setClip(previousClip);

        g2.dispose();
        return new ImageIcon(canvas);
    }

    private static BufferedImage scaleDownSmoothly(BufferedImage source, int targetWidth, int targetHeight) {
        int currentW = source.getWidth();
        int currentH = source.getHeight();
        if (currentW <= targetWidth || currentH <= targetHeight) {
            return source;
        }
        BufferedImage current = source;
        while (currentW / 2 >= targetWidth && currentH / 2 >= targetHeight) {
            currentW = Math.max(targetWidth, currentW / 2);
            currentH = Math.max(targetHeight, currentH / 2);
            BufferedImage stepImage = new BufferedImage(currentW, currentH, BufferedImage.TYPE_INT_ARGB);
            Graphics2D stepGraphics = stepImage.createGraphics();
            applyHighQualityHints(stepGraphics);
            stepGraphics.drawImage(current, 0, 0, currentW, currentH, null);
            stepGraphics.dispose();
            current = stepImage;
        }
        if (currentW != targetWidth || currentH != targetHeight) {
            BufferedImage finalImage = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB);
            Graphics2D finalGraphics = finalImage.createGraphics();
            applyHighQualityHints(finalGraphics);
            finalGraphics.drawImage(current, 0, 0, targetWidth, targetHeight, null);
            finalGraphics.dispose();
            return finalImage;
        }
        return current;
    }

    private static ImageIcon renderVectorShoeCard(String colorName, String categoryName, int safeWidth, int safeHeight) {
        BufferedImage image = new BufferedImage(safeWidth, safeHeight, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        g2.setPaint(new GradientPaint(0, 0, CARD_BG, 0, safeHeight, UiColors.TABLE_HEADER_BG));
        g2.fill(new Rectangle2D.Double(0, 0, safeWidth, safeHeight));
        g2.setColor(CARD_BORDER);
        g2.setStroke(new BasicStroke(1.0f));
        g2.draw(new Rectangle2D.Double(0.5, 0.5, safeWidth - 1, safeHeight - 1));

        Color primaryColor = resolvePrimaryColor(colorName);
        Color accentColor = resolveAccentColor(colorName, primaryColor);

        double cx = safeWidth * 0.5;
        double cy = safeHeight * 0.56;
        double scaleX = safeWidth / 160.0;
        double scaleY = safeHeight / 120.0;
        double scale = Math.min(scaleX, scaleY);

        paintSoftEllipticalShadow(
                g2,
                (int) (cx - 56 * scale),
                (int) (cy + 22 * scale),
                (int) (114 * scale),
                (int) (12 * scale),
                UiColors.SHADOW_NAVY_SOFT
        );

        GeneralPath upper = new GeneralPath();
        upper.moveTo(cx - 50 * scale, cy + 16 * scale);
        upper.curveTo(cx - 54 * scale, cy - 8 * scale, cx - 44 * scale, cy - 28 * scale, cx - 26 * scale, cy - 28 * scale);
        upper.lineTo(cx - 12 * scale, cy - 12 * scale);
        upper.lineTo(cx + 2 * scale, cy - 26 * scale);
        upper.curveTo(cx + 16 * scale, cy - 10 * scale, cx + 34 * scale, cy + 2 * scale, cx + 52 * scale, cy + 6 * scale);
        upper.curveTo(cx + 58 * scale, cy + 8 * scale, cx + 56 * scale, cy + 18 * scale, cx + 48 * scale, cy + 18 * scale);
        upper.closePath();

        g2.setPaint(new GradientPaint(
                (float) (cx - 45 * scale), (float) (cy - 25 * scale), brighter(primaryColor, 18),
                (float) (cx + 45 * scale), (float) (cy + 20 * scale), darker(primaryColor, 18)
        ));
        g2.fill(upper);

        GeneralPath stripe = new GeneralPath();
        stripe.moveTo(cx - 28 * scale, cy + 4 * scale);
        stripe.quadTo(cx - 4 * scale, cy + 12 * scale, cx + 24 * scale, cy - 4 * scale);
        stripe.quadTo(cx + 4 * scale, cy + 18 * scale, cx - 32 * scale, cy + 11 * scale);
        stripe.closePath();
        g2.setColor(accentColor);
        g2.fill(stripe);

        g2.setColor(darker(primaryColor, 35));
        g2.setStroke(new BasicStroke((float) (1.6 * scale)));
        g2.draw(upper);

        Rectangle2D.Double sole = new Rectangle2D.Double(
                cx - 53 * scale, cy + 14 * scale, 107 * scale, 11 * scale
        );
        g2.setColor(UiColors.WORKSPACE_BG);
        g2.fill(sole);
        g2.setColor(UiColors.STEEL_BLUE);
        g2.setStroke(new BasicStroke((float) (1.3 * scale)));
        g2.draw(sole);

        g2.setColor(accentColor);
        g2.setStroke(new BasicStroke((float) (2.0 * scale), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 3; i++) {
            double lx = cx - (2 - i * 7) * scale;
            double ly = cy - (18 - i * 5) * scale;
            g2.drawLine((int) lx, (int) ly, (int) (lx + 7 * scale), (int) (ly - 4 * scale));
        }

        if (categoryName != null && !categoryName.isBlank() && safeWidth >= 100) {
            String badge = categoryName.length() > 16 ? categoryName.substring(0, 16) : categoryName;
            g2.setFont(UiFonts.semiBold(Math.max(11f, (float) (11 * scale))));
            FontMetrics fm = g2.getFontMetrics();
            int bw = fm.stringWidth(badge) + 12;
            int bh = fm.getHeight() + 2;
            g2.setColor(UiColors.PRIMARY);
            g2.fillRect(8, 7, bw, bh);
            g2.setColor(Color.WHITE);
            g2.drawString(badge, 14, 7 + fm.getAscent() + 1);
        }

        g2.dispose();
        return new ImageIcon(image);
    }

    private static Color resolvePrimaryColor(String colorName) {
        if (colorName == null) {
            return UiColors.SUBTLE_INSET;
        }
        String norm = colorName.toLowerCase(Locale.ROOT);
        if (norm.contains("đỏ") || norm.contains("do")) {
            return UiColors.STATUS_URGENT;
        }
        if (norm.contains("nâu") || norm.contains("nau")) {
            return new Color(133, 77, 38);
        }
        if (norm.contains("xanh")) {
            return UiColors.STEEL_BLUE;
        }
        if (norm.contains("vàng") || norm.contains("vang")) {
            return new Color(180, 140, 60);
        }
        if (norm.contains("kem")) {
            return new Color(228, 219, 201);
        }
        if (norm.contains("đen") || norm.contains("den")) {
            return UiColors.TEXT_PRIMARY;
        }
        if (norm.contains("xám") || norm.contains("xam")) {
            return UiColors.TEXT_MUTED;
        }
        return UiColors.PRIMARY_LIGHT;
    }

    private static Color resolveAccentColor(String colorName, Color primary) {
        if (colorName == null) {
            return UiColors.PRIMARY;
        }
        String norm = colorName.toLowerCase(Locale.ROOT);
        if (norm.contains("trắng") && norm.contains("xanh")) {
            return UiColors.PRIMARY;
        }
        if (norm.contains("vàng") && norm.contains("đen")) {
            return UiColors.PRIMARY_DARK;
        }
        if (norm.contains("trắng") && norm.contains("xám")) {
            return UiColors.PRIMARY;
        }
        if (norm.contains("đen") && norm.contains("đỏ")) {
            return UiColors.STATUS_URGENT;
        }
        if (primary.getRed() > 205 && primary.getGreen() > 205 && primary.getBlue() > 190) {
            return UiColors.PRIMARY;
        }
        return UiColors.WORKSPACE_BG;
    }

    private static Color brighter(Color c, int delta) {
        return new Color(
                Math.min(255, c.getRed() + delta),
                Math.min(255, c.getGreen() + delta),
                Math.min(255, c.getBlue() + delta)
        );
    }

    private static Color darker(Color c, int delta) {
        return new Color(
                Math.max(0, c.getRed() - delta),
                Math.max(0, c.getGreen() - delta),
                Math.max(0, c.getBlue() - delta)
        );
    }
}
