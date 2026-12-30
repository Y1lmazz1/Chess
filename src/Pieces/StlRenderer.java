package Pieces;

import Board.Board.BoardTheme;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.Map;

public class StlRenderer {

    private static class Mesh {
        final float[] verts; // 9 floats per triangle: x1,y1,z1, x2,y2,z2, x3,y3,z3
        final float[] norms; // 3 floats per triangle: nx,ny,nz
        final int triCount;

        Mesh(float[] verts, float[] norms, int triCount) {
            this.verts = verts;
            this.norms = norms;
            this.triCount = triCount;
        }
    }

    private static final Map<String, Mesh> MESH_CACHE = new HashMap<>();
    private static final Map<String, BufferedImage> IMAGE_CACHE = new HashMap<>();
    private static final int RENDER_SIZE = 180;

    public static boolean hasStlModels() {
        return getMesh("Pawn") != null;
    }

    public static BufferedImage getRenderedPiece(String pieceName, boolean isWhite, BoardTheme theme) {
        if (pieceName == null) return null;
        String key = pieceName + "_" + isWhite + "_" + theme.name();
        BufferedImage cached = IMAGE_CACHE.get(key);
        if (cached != null) return cached;

        Mesh mesh = getMesh(pieceName);
        if (mesh == null) return null;

        BufferedImage img = rasterizeMesh(mesh, pieceName, isWhite, theme);
        IMAGE_CACHE.put(key, img);
        return img;
    }

    private static Mesh getMesh(String pieceName) {
        String lower = pieceName.toLowerCase();
        if (MESH_CACHE.containsKey(lower)) {
            return MESH_CACHE.get(lower);
        }

        try {
            Mesh m;
            if ("king".equals(lower)) {
                File body = findStlFile("king-body.stl");
                File cross = findStlFile("king-cross.stl");
                if (body == null) {
                    MESH_CACHE.put(lower, null);
                    return null;
                }
                m = (cross != null) ? loadAndMergeStl(body, cross) : loadAndMergeStl(body);
            } else {
                File f = findStlFile(lower + ".stl");
                if (f == null) {
                    MESH_CACHE.put(lower, null);
                    return null;
                }
                m = loadAndMergeStl(f);
            }
            MESH_CACHE.put(lower, m);
            return m;
        } catch (IOException e) {
            MESH_CACHE.put(lower, null);
            return null;
        }
    }

    private static File findStlFile(String fileName) {
        File[] candidates = {
                new File("chess-set_stl-model_files", fileName),
                new File("src/Models", fileName),
                new File(fileName)
        };
        for (File f : candidates) {
            if (f.exists() && f.isFile()) {
                return f;
            }
        }
        return null;
    }

    private static Mesh loadAndMergeStl(File... files) throws IOException {
        java.util.List<byte[]> allBytes = new java.util.ArrayList<>();
        int totalTris = 0;

        for (File file : files) {
            byte[] data;
            try (FileInputStream fis = new FileInputStream(file);
                 ByteArrayOutputStream bos = new ByteArrayOutputStream((int) file.length())) {
                byte[] buf = new byte[16384];
                int n;
                while ((n = fis.read(buf)) != -1) {
                    bos.write(buf, 0, n);
                }
                data = bos.toByteArray();
            }
            if (data.length < 84) continue;
            ByteBuffer bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
            bb.position(80);
            int triCount = bb.getInt();
            if (triCount > 0 && 84L + triCount * 50L <= data.length) {
                allBytes.add(data);
                totalTris += triCount;
            }
        }

        if (totalTris == 0) return null;

        float[] verts = new float[totalTris * 9];
        float[] norms = new float[totalTris * 3];

        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE;
        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;

        int triOffset = 0;
        for (byte[] data : allBytes) {
            ByteBuffer bb = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
            bb.position(80);
            int triCount = bb.getInt();

            for (int i = 0; i < triCount; i++) {
                int base = 84 + i * 50;
                bb.position(base);
                float nx = bb.getFloat();
                float ny = bb.getFloat();
                float nz = bb.getFloat();

                int globalTri = triOffset + i;
                for (int v = 0; v < 3; v++) {
                    float x = bb.getFloat();
                    float y = bb.getFloat();
                    float z = bb.getFloat();
                    int vi = globalTri * 9 + v * 3;
                    verts[vi] = x;
                    verts[vi + 1] = y;
                    verts[vi + 2] = z;

                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                    if (z < minZ) minZ = z;
                    if (z > maxZ) maxZ = z;
                }

                if (nx == 0f && ny == 0f && nz == 0f) {
                    int vi = globalTri * 9;
                    float ax = verts[vi + 3] - verts[vi];
                    float ay = verts[vi + 4] - verts[vi + 1];
                    float az = verts[vi + 5] - verts[vi + 2];
                    float bx = verts[vi + 6] - verts[vi];
                    float by = verts[vi + 7] - verts[vi + 1];
                    float bz = verts[vi + 8] - verts[vi + 2];
                    nx = ay * bz - az * by;
                    ny = az * bx - ax * bz;
                    nz = ax * by - ay * bx;
                }
                float nLen = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (nLen > 1e-8f) {
                    nx /= nLen;
                    ny /= nLen;
                    nz /= nLen;
                }
                norms[globalTri * 3] = nx;
                norms[globalTri * 3 + 1] = ny;
                norms[globalTri * 3 + 2] = nz;
            }
            triOffset += triCount;
        }

        // Gerçekçi Staunton yükseklik oranlarını korumak için referans ölçek (75mm Şah yüksekliği)
        float cx = (minX + maxX) * 0.5f;
        float cy = (minY + maxY) * 0.5f;
        float spanMax = Math.max(75.0f, Math.max(maxZ - minZ, Math.max(maxX - minX, maxY - minY)));
        float invScale = 1.0f / spanMax;

        for (int i = 0; i < verts.length; i += 3) {
            verts[i] = (verts[i] - cx) * invScale;
            verts[i + 1] = (verts[i + 1] - cy) * invScale;
            verts[i + 2] = (verts[i + 2] - minZ) * invScale;
        }

        return new Mesh(verts, norms, totalTris);
    }

    private static BufferedImage rasterizeMesh(Mesh mesh, String pieceName, boolean isWhite, BoardTheme theme) {
        int w = RENDER_SIZE;
        int h = RENDER_SIZE;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        float[] zBuf = new float[w * h];
        for (int i = 0; i < zBuf.length; i++) zBuf[i] = -Float.MAX_VALUE;

        // Alt gölge
        Graphics2D gShadow = img.createGraphics();
        gShadow.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        gShadow.setColor(new Color(0, 0, 0, 72));
        gShadow.fillOval((int) (w * 0.22), (int) (h * 0.77), (int) (w * 0.62), (int) (h * 0.16));
        gShadow.dispose();

        // Tema renkleri
        Color baseColor = getThemeBaseColor(isWhite, theme);
        float br = baseColor.getRed();
        float bg = baseColor.getGreen();
        float bb = baseColor.getBlue();

        float specStrength = (theme == BoardTheme.DIAMOND) ? 0.65f
                : (theme == BoardTheme.KNIGHT_MEDIEVAL) ? 0.45f
                : (theme == BoardTheme.KNITTED) ? 0.10f : 0.30f;

        // Kamera dönüşümü: Z etrafında döndür + X etrafında eğ (30 derece yukarıdan bakış)
        double yawDeg = "Knight".equals(pieceName) ? (isWhite ? 32.0 : -148.0) : 22.0;
        double yaw = Math.toRadians(yawDeg);
        double pitch = Math.toRadians(28.0); // Öne doğru eğim

        float cosY = (float) Math.cos(yaw), sinY = (float) Math.sin(yaw);
        float cosP = (float) Math.cos(pitch), sinP = (float) Math.sin(pitch);

        // Işık yönleri (kamera uzayında)
        float[] light1 = normalize(-0.45f, 0.60f, 0.66f); // Sol üst ön ana ışık
        float[] light2 = normalize(0.60f, 0.20f, 0.35f);  // Sağ dolgu ışığı

        float scalePx = w * 0.96f;
        float originX = w * 0.50f;
        float originY = h * 0.88f;

        for (int i = 0; i < mesh.triCount; i++) {
            int vi = i * 9;
            int ni = i * 3;

            // Normal döndür
            float nx0 = mesh.norms[ni], ny0 = mesh.norms[ni + 1], nz0 = mesh.norms[ni + 2];
            float nx1 = nx0 * cosY - ny0 * sinY;
            float ny1 = nx0 * sinY + ny0 * cosY;
            float nz1 = nz0;
            // Pitch (X ekseni etrafında: y' = y*cosP - z*sinP, z' = y*sinP + z*cosP)
            float fnx = nx1;
            float fny = nz1 * cosP - ny1 * sinP;
            float fnz = ny1 * cosP + nz1 * sinP;

            // Back-face culling
            if (fnz <= -0.05f) continue;

            float[] sx = new float[3];
            float[] sy = new float[3];
            float[] sz = new float[3];

            for (int v = 0; v < 3; v++) {
                float x = mesh.verts[vi + v * 3];
                float y = mesh.verts[vi + v * 3 + 1];
                float z = mesh.verts[vi + v * 3 + 2] - 0.15f;

                float rx = x * cosY - y * sinY;
                float ry = x * sinY + y * cosY;
                float rz = z;

                float px = rx;
                float py = rz * cosP - ry * sinP;
                float pz = ry * cosP + rz * sinP;

                // Hafif perspektif
                float persp = 1.0f / (1.0f - pz * 0.18f);
                sx[v] = originX + px * scalePx * persp;
                sy[v] = originY - py * scalePx * persp;
                sz[v] = pz;
            }

            // Aydınlatma hesapla (flat/Lambert + specular)
            float diff1 = Math.max(0f, fnx * light1[0] + fny * light1[1] + fnz * light1[2]);
            float diff2 = Math.max(0f, fnx * light2[0] + fny * light2[1] + fnz * light2[2]);
            float ambient = isWhite ? 0.34f : 0.28f;
            float lum = Math.min(1.15f, ambient + diff1 * 0.65f + diff2 * 0.22f);

            // Specular parlama (yarı vektör yaklaşık (light1 + (0,0,1)) normalize)
            float[] half = normalize(light1[0], light1[1], light1[2] + 1.0f);
            float ndh = Math.max(0f, fnx * half[0] + fny * half[1] + fnz * half[2]);
            float spec = (float) Math.pow(ndh, 18.0) * specStrength * 255f;

            int rCol = clamp255(br * lum + spec);
            int gCol = clamp255(bg * lum + spec);
            int bCol = clamp255(bb * lum + spec);
            int argb = (0xFF << 24) | (rCol << 16) | (gCol << 8) | bCol;

            rasterTriangle(img, zBuf, w, h, sx, sy, sz, argb);
        }

        return img;
    }

    private static void rasterTriangle(BufferedImage img, float[] zBuf, int w, int h,
                                       float[] sx, float[] sy, float[] sz, int argb) {
        int minX = Math.max(0, (int) Math.floor(Math.min(sx[0], Math.min(sx[1], sx[2]))));
        int maxX = Math.min(w - 1, (int) Math.ceil(Math.max(sx[0], Math.max(sx[1], sx[2]))));
        int minY = Math.max(0, (int) Math.floor(Math.min(sy[0], Math.min(sy[1], sy[2]))));
        int maxY = Math.min(h - 1, (int) Math.ceil(Math.max(sy[0], Math.max(sy[1], sy[2]))));

        float area = edge(sx[0], sy[0], sx[1], sy[1], sx[2], sy[2]);
        if (Math.abs(area) < 1e-4f) return;
        float invArea = 1.0f / area;

        for (int py = minY; py <= maxY; py++) {
            float y = py + 0.5f;
            for (int px = minX; px <= maxX; px++) {
                float x = px + 0.5f;
                float w0 = edge(sx[1], sy[1], sx[2], sy[2], x, y) * invArea;
                float w1 = edge(sx[2], sy[2], sx[0], sy[0], x, y) * invArea;
                float w2 = 1.0f - w0 - w1;
                if (w0 >= -0.001f && w1 >= -0.001f && w2 >= -0.001f) {
                    float z = w0 * sz[0] + w1 * sz[1] + w2 * sz[2];
                    int idx = py * w + px;
                    if (z > zBuf[idx]) {
                        zBuf[idx] = z;
                        img.setRGB(px, py, argb);
                    }
                }
            }
        }
    }

    private static float edge(float ax, float ay, float bx, float by, float cx, float cy) {
        return (cx - ax) * (by - ay) - (cy - ay) * (bx - ax);
    }

    private static float[] normalize(float x, float y, float z) {
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        return (len > 1e-6f) ? new float[]{x / len, y / len, z / len} : new float[]{0, 0, 1};
    }

    private static int clamp255(float v) {
        return v < 0 ? 0 : (v > 255 ? 255 : Math.round(v));
    }

    private static Color getThemeBaseColor(boolean isWhite, BoardTheme theme) {
        switch (theme) {
            case OTTOMAN:
                return isWhite ? new Color(246, 234, 205) : new Color(110, 28, 36);
            case KNIGHT_MEDIEVAL:
                return isWhite ? new Color(232, 238, 246) : new Color(48, 58, 74);
            case DIAMOND:
                return isWhite ? new Color(220, 244, 255) : new Color(64, 52, 138);
            case KNITTED:
                return isWhite ? new Color(246, 234, 210) : new Color(96, 72, 62);
            case WOOD_CARVED:
                return isWhite ? new Color(238, 212, 168) : new Color(98, 64, 40);
            case CLASSIC_WOOD:
            default:
                return isWhite ? new Color(246, 236, 216) : new Color(66, 54, 46);
        }
    }
}
