import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class Test {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            int renderW = 320*3;
            int renderH = 240*3;
            int scale = 3;

            JR64 renderer = new JR64(0x000000);
            Camera camera = new Camera(new Vector3(0f, 4f, 10f), new Vector3(0.5f, 0f, 0f), 30);
            BufferedImage[] currentImage = { new BufferedImage(renderW, renderH, BufferedImage.TYPE_INT_RGB) };

            JPanel canvas = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g;
                    g2.setRenderingHint(
                            RenderingHints.KEY_INTERPOLATION,
                            RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
                    );
                    g2.drawImage(currentImage[0], 0, 0, getWidth(), getHeight(), null);
                }
            };

            JFrame frame = new JFrame("JR64 Rotating Cube Test");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(renderW, renderH);
            frame.setLocationRelativeTo(null);
            frame.add(canvas);
            frame.setVisible(true);

            float[] angle = { 0f };
            new Timer(16, e -> {
                angle[0] += 0.01f;
                List<Triangle> mesh = createBobOmbBattlefieldTriangles(angle[0]);
                currentImage[0] = renderer.render(camera, renderW, renderH, mesh);
                canvas.repaint();
            }).start();
        });
    }

    private static int shadeGrayscaleTriangle(Vector3 a, Vector3 b, Vector3 c, Vector3 lightPos, float minBrightness) {
        float ux = b.x - a.x, uy = b.y - a.y, uz = b.z - a.z;
        float vx = c.x - a.x, vy = c.y - a.y, vz = c.z - a.z;

        float nx = uy * vz - uz * vy;
        float ny = uz * vx - ux * vz;
        float nz = ux * vy - uy * vx;
        float nLen = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nLen < 1e-6f) {
            int gFallback = Math.min(255, Math.max(0, Math.round(minBrightness * 255f)));
            return (gFallback << 16) | (gFallback << 8) | gFallback;
        }
        nx /= nLen;
        ny /= nLen;
        nz /= nLen;

        float cx = (a.x + b.x + c.x) / 3f;
        float cy = (a.y + b.y + c.y) / 3f;
        float cz = (a.z + b.z + c.z) / 3f;

        float lx = lightPos.x - cx;
        float ly = lightPos.y - cy;
        float lz = lightPos.z - cz;
        float lLen = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
        if (lLen < 1e-6f) {
            int gFallback = Math.min(255, Math.max(0, Math.round(minBrightness * 255f)));
            return (gFallback << 16) | (gFallback << 8) | gFallback;
        }
        lx /= lLen;
        ly /= lLen;
        lz /= lLen;

        float diffuse = Math.max(0f, nx * lx + ny * ly + nz * lz);
        float brightness = Math.min(1f, minBrightness + diffuse * (1f - minBrightness));

        int gray = Math.min(255, Math.max(0, Math.round(brightness * 255f)));
        return (gray << 16) | (gray << 8) | gray;
    }

    private static List<Triangle> createRotatedCube(float angle) {
        Vector3[] baseVerts = {
                new Vector3(-1f, -1f,  1f), // 0 vorne unten links
                new Vector3( 1f, -1f,  1f), // 1 vorne unten rechts
                new Vector3( 1f,  1f,  1f), // 2 vorne oben rechts
                new Vector3(-1f,  1f,  1f), // 3 vorne oben links
                new Vector3(-1f, -1f, -1f), // 4 hinten unten links
                new Vector3( 1f, -1f, -1f), // 5 hinten unten rechts
                new Vector3( 1f,  1f, -1f), // 6 hinten oben rechts
                new Vector3(-1f,  1f, -1f)  // 7 hinten oben links
        };

        float cosY = (float) Math.cos(angle);
        float sinY = (float) Math.sin(angle);
        float cosX = (float) Math.cos(angle * 0.6f);
        float sinX = (float) Math.sin(angle * 0.6f);

        Vector3[] v = new Vector3[baseVerts.length];
        for (int i = 0; i < baseVerts.length; i++) {
            float x = baseVerts[i].x;
            float y = baseVerts[i].y;
            float z = baseVerts[i].z;

            float rx = x * cosY + z * sinY;
            float rz = -x * sinY + z * cosY;

            float ry = y * cosX - rz * sinX;
            rz = y * sinX + rz * cosX;

            v[i] = new Vector3(rx, ry, rz);
        }

        int[][] quads = {
                { 0, 1, 2, 3 },
                { 5, 4, 7, 6 },
                { 3, 2, 6, 7 },
                { 4, 5, 1, 0 },
                { 1, 5, 6, 2 },
                { 4, 0, 3, 7 }
        };

        BufferedImage smile = null;
        try {
            smile = ImageIO.read(new File("src/smiley.png"));
        } catch (Exception ignored) {}

        Vector3 lightPos = new Vector3(2.5f, 3.0f, 4.0f);
        float minBrightness = 0.15f;

        List<Triangle> triangles = new ArrayList<>(12);
        for (int[] q : quads) {
            int c1 = shadeGrayscaleTriangle(v[q[0]], v[q[1]], v[q[2]], lightPos, minBrightness);
            triangles.add(new Triangle(
                    v[q[0]], v[q[1]], v[q[2]],
                    0f, 1f,
                    1f, 1f,
                    1f, 0f,
                    c1,
                    smile
            ));

            int c2 = shadeGrayscaleTriangle(v[q[0]], v[q[2]], v[q[3]], lightPos, minBrightness);
            triangles.add(new Triangle(
                    v[q[0]], v[q[2]], v[q[3]],
                    0f, 1f,
                    1f, 0f,
                    0f, 0f,
                    c2,
                    smile
            ));
        }
        return triangles;
    }

    private static List<Triangle> createHoodedEyeTriangles(float angle) {
        float[][] rawVerts = {
                {-0.350000f, 0.000000f,  0.590000f},
                {-0.537125f, 0.000000f,  0.477500f},
                {-0.800000f, 0.000000f,  0.100000f},
                {-0.700000f, 0.000000f,  0.300000f},
                { 0.295750f, 0.000000f,  0.713000f},
                { 0.496875f, 0.000000f,  0.607000f},
                { 0.606375f, 0.000000f,  0.408000f},
                { 0.685875f, 0.000000f,  0.189500f},
                {-0.830278f, 0.000000f,  0.000000f},
                { 0.080063f, 0.000000f,  0.722500f},
                { 0.695875f, 0.000000f,  0.000000f},
                {-0.150562f, 0.000000f,  0.670448f},
                {-0.319226f, 0.000000f,  0.531000f},
                {-0.487639f, 0.000000f,  0.429750f},
                {-0.724226f, 0.000000f,  0.090000f},
                {-0.634226f, 0.000000f,  0.270000f},
                { 0.261949f, 0.000000f,  0.641700f},
                { 0.442961f, 0.000000f,  0.546300f},
                { 0.541511f, 0.000000f,  0.367200f},
                { 0.613061f, 0.000000f,  0.170550f},
                {-0.751476f, 0.000000f,  0.000000f},
                { 0.067830f, 0.000000f,  0.650250f},
                { 0.622061f, 0.000000f,  0.000000f},
                {-0.139732f, 0.000000f,  0.603403f},
                {-0.350000f, 0.000000f, -0.590000f},
                {-0.537125f, 0.000000f, -0.477500f},
                {-0.800000f, 0.000000f, -0.100000f},
                {-0.700000f, 0.000000f, -0.300000f},
                { 0.295750f, 0.000000f, -0.713000f},
                { 0.496875f, 0.000000f, -0.607000f},
                { 0.606375f, 0.000000f, -0.408000f},
                { 0.685875f, 0.000000f, -0.189500f},
                { 0.080063f, 0.000000f, -0.722500f},
                {-0.150562f, 0.000000f, -0.670448f},
                {-0.319226f, 0.000000f, -0.531000f},
                {-0.487639f, 0.000000f, -0.429750f},
                {-0.724226f, 0.000000f, -0.090000f},
                {-0.634226f, 0.000000f, -0.270000f},
                { 0.261949f, 0.000000f, -0.641700f},
                { 0.442961f, 0.000000f, -0.546300f},
                { 0.541511f, 0.000000f, -0.367200f},
                { 0.613061f, 0.000000f, -0.170550f},
                { 0.067830f, 0.000000f, -0.650250f},
                {-0.139732f, 0.000000f, -0.603403f},
                { 0.100000f, 0.000000f,  0.100000f},
                { 0.023463f, 0.000000f,  0.115224f},
                {-0.041421f, 0.000000f,  0.158579f},
                {-0.084776f, 0.000000f,  0.223463f},
                {-0.100000f, 0.000000f,  0.300000f},
                {-0.084776f, 0.000000f,  0.376537f},
                {-0.041421f, 0.000000f,  0.441421f},
                { 0.023463f, 0.000000f,  0.484776f},
                { 0.100000f, 0.000000f,  0.500000f},
                { 0.176537f, 0.000000f,  0.484776f},
                { 0.241421f, 0.000000f,  0.441421f},
                { 0.284776f, 0.000000f,  0.376537f},
                { 0.300000f, 0.000000f,  0.300000f},
                { 0.284776f, 0.000000f,  0.223463f},
                { 0.241421f, 0.000000f,  0.158579f},
                { 0.176537f, 0.000000f,  0.115224f},
                {-0.350000f, 0.100000f,  0.590000f},
                {-0.537125f, 0.100000f,  0.477500f},
                {-0.800000f, 0.100000f,  0.100000f},
                {-0.700000f, 0.100000f,  0.300000f},
                { 0.295750f, 0.100000f,  0.713000f},
                { 0.496875f, 0.100000f,  0.607000f},
                { 0.606375f, 0.100000f,  0.408000f},
                { 0.685875f, 0.100000f,  0.189500f},
                {-0.830278f, 0.100000f,  0.000000f},
                { 0.080063f, 0.100000f,  0.722500f},
                { 0.695875f, 0.100000f,  0.000000f},
                {-0.150562f, 0.100000f,  0.670448f},
                {-0.319226f, 0.100000f,  0.531000f},
                {-0.487639f, 0.100000f,  0.429750f},
                {-0.724226f, 0.100000f,  0.090000f},
                {-0.634226f, 0.100000f,  0.270000f},
                { 0.261949f, 0.100000f,  0.641700f},
                { 0.442961f, 0.100000f,  0.546300f},
                { 0.541511f, 0.100000f,  0.367200f},
                { 0.613061f, 0.100000f,  0.170550f},
                {-0.751476f, 0.100000f,  0.000000f},
                { 0.067830f, 0.100000f,  0.650250f},
                { 0.622061f, 0.100000f,  0.000000f},
                {-0.139732f, 0.100000f,  0.603403f},
                {-0.350000f, 0.100000f, -0.590000f},
                {-0.537125f, 0.100000f, -0.477500f},
                {-0.800000f, 0.100000f, -0.100000f},
                {-0.700000f, 0.100000f, -0.300000f},
                { 0.295750f, 0.100000f, -0.713000f},
                { 0.496875f, 0.100000f, -0.607000f},
                { 0.606375f, 0.100000f, -0.408000f},
                { 0.685875f, 0.100000f, -0.189500f},
                { 0.080063f, 0.100000f, -0.722500f},
                {-0.150562f, 0.100000f, -0.670448f},
                {-0.319226f, 0.100000f, -0.531000f},
                {-0.487639f, 0.100000f, -0.429750f},
                {-0.724226f, 0.100000f, -0.090000f},
                {-0.634226f, 0.100000f, -0.270000f},
                { 0.261949f, 0.100000f, -0.641700f},
                { 0.442961f, 0.100000f, -0.546300f},
                { 0.541511f, 0.100000f, -0.367200f},
                { 0.613061f, 0.100000f, -0.170550f},
                { 0.067830f, 0.100000f, -0.650250f},
                {-0.139732f, 0.100000f, -0.603403f},
                { 0.100000f, 0.100000f,  0.100000f},
                { 0.023463f, 0.100000f,  0.115224f},
                {-0.041421f, 0.100000f,  0.158579f},
                {-0.084776f, 0.100000f,  0.223463f},
                {-0.100000f, 0.100000f,  0.300000f},
                {-0.084776f, 0.100000f,  0.376537f},
                {-0.041421f, 0.100000f,  0.441421f},
                { 0.023463f, 0.100000f,  0.484776f},
                { 0.100000f, 0.100000f,  0.500000f},
                { 0.176537f, 0.100000f,  0.484776f},
                { 0.241421f, 0.100000f,  0.441421f},
                { 0.284776f, 0.100000f,  0.376537f},
                { 0.300000f, 0.100000f,  0.300000f},
                { 0.284776f, 0.100000f,  0.223463f},
                { 0.241421f, 0.100000f,  0.158579f},
                { 0.176537f, 0.100000f,  0.115224f}
        };

        int[][] faces = {
                {4, 3, 15, 16},
                {11, 8, 20, 23},
                {8, 7, 19, 20},
                {2, 4, 16, 14},
                {12, 1, 13, 24},
                {5, 10, 22, 17},
                {6, 5, 17, 18},
                {12, 24, 22, 10},
                {1, 2, 14, 13},
                {3, 9, 21, 15},
                {7, 6, 18, 19},
                {28, 38, 37, 27},
                {11, 23, 42, 32},
                {32, 42, 41, 31},
                {26, 36, 38, 28},
                {34, 44, 35, 25},
                {29, 39, 43, 33},
                {30, 40, 39, 29},
                {34, 33, 43, 44},
                {25, 35, 36, 26},
                {27, 37, 21, 9},
                {31, 41, 40, 30},
                {46, 45, 60, 59, 58, 57, 56, 55, 54, 53, 52, 51, 50, 49, 48, 47},
                {64, 76, 75, 63},
                {71, 83, 80, 68},
                {68, 80, 79, 67},
                {62, 74, 76, 64},
                {72, 84, 73, 61},
                {65, 77, 82, 70},
                {66, 78, 77, 65},
                {72, 70, 82, 84},
                {61, 73, 74, 62},
                {63, 75, 81, 69},
                {67, 79, 78, 66},
                {88, 87, 97, 98},
                {71, 92, 102, 83},
                {92, 91, 101, 102},
                {86, 88, 98, 96},
                {94, 85, 95, 104},
                {89, 93, 103, 99},
                {90, 89, 99, 100},
                {94, 104, 103, 93},
                {85, 86, 96, 95},
                {87, 69, 81, 97},
                {91, 90, 100, 101},
                {106, 107, 108, 109, 110, 111, 112, 113, 114, 115, 116, 117, 118, 119, 120, 105},
                {38, 98, 97, 37},
                {13, 73, 84, 24},
                {52, 53, 113, 112},
                {36, 96, 98, 38},
                {22, 24, 84, 82},
                {53, 54, 114, 113},
                {40, 100, 99, 39},
                {54, 55, 115, 114},
                {41, 101, 100, 40},
                {55, 56, 116, 115},
                {42, 102, 101, 41},
                {56, 57, 117, 116},
                {39, 99, 103, 43},
                {57, 58, 118, 117},
                {37, 97, 81, 21},
                {1, 61, 62, 2},
                {58, 59, 119, 118},
                {23, 83, 102, 42},
                {4, 64, 63, 3},
                {59, 60, 120, 119},
                {44, 104, 95, 35},
                {2, 62, 64, 4},
                {60, 45, 105, 120},
                {44, 43, 103, 104},
                {6, 66, 65, 5},
                {7, 67, 66, 6},
                {8, 68, 67, 7},
                {5, 65, 70, 10},
                {3, 63, 69, 9},
                {26, 86, 85, 25},
                {11, 71, 68, 8},
                {27, 87, 88, 28},
                {12, 72, 61, 1},
                {28, 88, 86, 26},
                {12, 10, 70, 72},
                {29, 89, 90, 30},
                {14, 74, 73, 13},
                {30, 90, 91, 31},
                {15, 75, 76, 16},
                {31, 91, 92, 32},
                {16, 76, 74, 14},
                {45, 46, 106, 105},
                {33, 93, 89, 29},
                {17, 77, 78, 18},
                {46, 47, 107, 106},
                {9, 69, 87, 27},
                {18, 78, 79, 19},
                {47, 48, 108, 107},
                {32, 92, 71, 11},
                {19, 79, 80, 20},
                {48, 49, 109, 108},
                {25, 85, 94, 34},
                {22, 82, 77, 17},
                {49, 50, 110, 109},
                {33, 34, 94, 93},
                {21, 81, 75, 15},
                {50, 51, 111, 110},
                {35, 95, 96, 36},
                {20, 80, 83, 23},
                {51, 52, 112, 111}
        };

        float cosY = (float) Math.cos(angle);
        float sinY = (float) Math.sin(angle);
        float cosX = (float) Math.cos(angle * 0.6f);
        float sinX = (float) Math.sin(angle * 0.6f);

        float scale = 1.6f;
        Vector3[] v = new Vector3[rawVerts.length];
        for (int i = 0; i < rawVerts.length; i++) {
            float x = rawVerts[i][0] * scale;
            float y = rawVerts[i][1] * scale;
            float z = rawVerts[i][2] * scale;

            float rx = x * cosY + z * sinY;
            float rz = -x * sinY + z * cosY;

            float ry = y * cosX - rz * sinX;
            rz = y * sinX + rz * cosX;

            v[i] = new Vector3(rx, ry, rz);
        }

        Vector3 lightPos = new Vector3(2.5f, 3.0f, 4.0f);
        float minBrightness = 0.15f;

        List<Triangle> triangles = new ArrayList<>();

        for (int[] face : faces) {
            int i0 = face[0] - 1;
            for (int k = 1; k < face.length - 1; k++) {
                int i1 = face[k] - 1;
                int i2 = face[k + 1] - 1;
                int shade = shadeGrayscaleTriangle(v[i0], v[i1], v[i2], lightPos, minBrightness);

                triangles.add(new Triangle(
                        v[i0], v[i1], v[i2],
                        0f, 1f,
                        1f, 1f,
                        0.5f, 0f,
                        shade,
                        null
                ));
            }
        }

        return triangles;
    }

    private static List<Triangle> createBobOmbBattlefieldTriangles(float angle) {
        List<Triangle> rawTris = new ArrayList<>();

        // 1. Äußere grüne Grundfläche (Blick von oben: -Z -> +Z und -X -> +X => Normale +Y nach oben)
        float s = 8.0f;
        float baseY = -1.2f;
        addQuadCCWTop(
                rawTris,
                new Vector3(-s, baseY, -s),
                new Vector3(-s, baseY,  s),
                new Vector3( s, baseY,  s),
                new Vector3( s, baseY, -s),
                0x3A9D23
        );

        // 2. Erhöhtes Wiesen-Plateau in der Mitte
        float m = 4.6f;
        float midY = -0.95f;
        Vector3 m0 = new Vector3(-m, midY,  m); // vorne links
        Vector3 m1 = new Vector3( m, midY,  m); // vorne rechts
        Vector3 m2 = new Vector3( m, midY, -m); // hinten rechts
        Vector3 m3 = new Vector3(-m, midY, -m); // hinten links

        // Wiesen-Oberseite (+Y nach oben)
        addQuadCCWTop(rawTris, m3, m0, m1, m2, 0x48B82C);

        // Seitenwände der Stufe (von außen im Uhrzeigersinn/CCW je nach Sicht -> nach außen weisend)
        Vector3 g0 = new Vector3(-s, baseY,  s);
        Vector3 g1 = new Vector3( s, baseY,  s);
        Vector3 g2 = new Vector3( s, baseY, -s);
        Vector3 g3 = new Vector3(-s, baseY, -s);

        addQuadOutward(rawTris, g0, g1, m1, m0, 0x338A1E); // Vorderseite (+Z)
        addQuadOutward(rawTris, g1, g2, m2, m1, 0x2E7D1A); // Rechts (+X)
        addQuadOutward(rawTris, g2, g3, m3, m2, 0x297017); // Hinten (-Z)
        addQuadOutward(rawTris, g3, g0, m0, m3, 0x338A1E); // Links (-X)

        // 3. Sand-/Erdpfad
        addQuadCCWTop(
                rawTris,
                new Vector3(-0.55f, midY + 0.02f, 1.6f),
                new Vector3(-0.75f, midY + 0.02f, 4.5f),
                new Vector3( 0.75f, midY + 0.02f, 4.5f),
                new Vector3( 0.55f, midY + 0.02f, 1.6f),
                0xC8A96E
        );

        // Kleiner blauer Bachstreifen
        addQuadCCWTop(
                rawTris,
                new Vector3(1.8f, midY + 0.015f, -4.5f),
                new Vector3(2.2f, midY + 0.015f,  4.5f),
                new Vector3(3.0f, midY + 0.015f,  4.5f),
                new Vector3(2.6f, midY + 0.015f, -4.5f),
                0x2B82E6
        );

        // 4. Zentraler Berg (Basis unten bei midY, Gipfel oben bei peakY > midY)
        int segments = 8;
        float baseRadius = 2.6f;
        float topRadius = 0.65f;
        float peakY = 1.65f;

        Vector3[] baseRing = new Vector3[segments];
        Vector3[] topRing = new Vector3[segments];

        for (int i = 0; i < segments; i++) {
            // Im XZ-Kreis von +X Richtung +Z laufen
            double a = (2.0 * Math.PI * i) / segments;
            float jitter = (i % 2 == 0) ? 1.0f : 0.88f;
            float cosA = (float) Math.cos(a);
            float sinA = (float) Math.sin(a);

            baseRing[i] = new Vector3(cosA * baseRadius * jitter, midY, sinA * baseRadius * jitter);
            topRing[i] = new Vector3(
                    cosA * topRadius * (0.92f + 0.08f * jitter),
                    peakY,
                    sinA * topRadius * (0.92f + 0.08f * jitter)
            );
        }

        int[] rockPalette = { 0x7A746E, 0x8C857E, 0x69635E, 0x9A928A };
        for (int i = 0; i < segments; i++) {
            int next = (i + 1) % segments;
            int rockColor = rockPalette[i % rockPalette.length];

            // Außenwand des Hangs: (base[i], top[i], top[next]) & (base[i], top[next], base[next])
            rawTris.add(new Triangle(
                    baseRing[i], topRing[i], topRing[next],
                    0f, 1f, 0f, 0f, 1f, 0f,
                    rockColor, null
            ));
            rawTris.add(new Triangle(
                    baseRing[i], topRing[next], baseRing[next],
                    0f, 1f, 1f, 0f, 1f, 1f,
                    rockPalette[(i + 1) % rockPalette.length], null
            ));
        }

        // Gipfel-Deckel (Normale +Y nach oben)
        Vector3 topCenter = new Vector3(0f, peakY + 0.12f, 0f);
        for (int i = 0; i < segments; i++) {
            int next = (i + 1) % segments;
            rawTris.add(new Triangle(
                    topRing[i], topCenter, topRing[next],
                    0f, 1f, 0.5f, 0f, 1f, 1f,
                    0xD8D4CC, null
            ));
        }

        // 5. Low-Poly-Bäume
        addLowPolyTree(rawTris, new Vector3(-2.6f, midY,  2.2f), 0.75f);
        addLowPolyTree(rawTris, new Vector3(-3.1f, midY, -1.8f), 0.90f);
        addLowPolyTree(rawTris, new Vector3( 3.3f, midY,  0.8f), 0.80f);

        // Rotation um Y
        float cosY = (float) Math.cos(angle);
        float sinY = (float) Math.sin(angle);

        List<Triangle> result = new ArrayList<>(rawTris.size());
        for (Triangle t : rawTris) {
            result.add(new Triangle(
                    rotateY(t.c0, cosY, sinY),
                    rotateY(t.c1, cosY, sinY),
                    rotateY(t.c2, cosY, sinY),
                    t.u0, t.v0,
                    t.u1, t.v1,
                    t.u2, t.v2,
                    t.color,
                    t.texture
            ));
        }
        return result;
    }

    private static Vector3 rotateY(Vector3 p, float cosY, float sinY) {
        float rx = p.x * cosY + p.z * sinY;
        float rz = -p.x * sinY + p.z * cosY;
        return new Vector3(rx, p.y, rz);
    }

    private static void addLowPolyTree(List<Triangle> tris, Vector3 pos, float scale) {
        float trunkH = 0.65f * scale;
        float trunkR = 0.14f * scale;
        float crownBaseY = pos.y + trunkH;
        float crownTopY = crownBaseY + 1.15f * scale;
        float crownR = 0.55f * scale;

        Vector3 b0 = new Vector3(pos.x - trunkR, pos.y,      pos.z + trunkR);
        Vector3 b1 = new Vector3(pos.x + trunkR, pos.y,      pos.z + trunkR);
        Vector3 b2 = new Vector3(pos.x + trunkR, pos.y,      pos.z - trunkR);
        Vector3 b3 = new Vector3(pos.x - trunkR, pos.y,      pos.z - trunkR);

        Vector3 t0 = new Vector3(pos.x - trunkR, crownBaseY, pos.z + trunkR);
        Vector3 t1 = new Vector3(pos.x + trunkR, crownBaseY, pos.z + trunkR);
        Vector3 t2 = new Vector3(pos.x + trunkR, crownBaseY, pos.z - trunkR);
        Vector3 t3 = new Vector3(pos.x - trunkR, crownBaseY, pos.z - trunkR);

        int trunkColor = 0x6E4726;
        addQuadOutward(tris, b0, b1, t1, t0, trunkColor);
        addQuadOutward(tris, b1, b2, t2, t1, trunkColor);
        addQuadOutward(tris, b2, b3, t3, t2, trunkColor);
        addQuadOutward(tris, b3, b0, t0, t3, trunkColor);

        Vector3 c0 = new Vector3(pos.x - crownR, crownBaseY, pos.z + crownR);
        Vector3 c1 = new Vector3(pos.x + crownR, crownBaseY, pos.z + crownR);
        Vector3 c2 = new Vector3(pos.x + crownR, crownBaseY, pos.z - crownR);
        Vector3 c3 = new Vector3(pos.x - crownR, crownBaseY, pos.z - crownR);
        Vector3 tip = new Vector3(pos.x, crownTopY, pos.z);

        int[] leafColors = { 0x2B8A2E, 0x36A139, 0x237326, 0x3FB342 };
        tris.add(new Triangle(c0, c1, tip, 0f, 1f, 1f, 1f, 0.5f, 0f, leafColors[0], null));
        tris.add(new Triangle(c1, c2, tip, 0f, 1f, 1f, 1f, 0.5f, 0f, leafColors[1], null));
        tris.add(new Triangle(c2, c3, tip, 0f, 1f, 1f, 1f, 0.5f, 0f, leafColors[2], null));
        tris.add(new Triangle(c3, c0, tip, 0f, 1f, 1f, 1f, 0.5f, 0f, leafColors[3], null));
    }

    // Wenn a -> b -> c -> d von oben betrachtet CCW läuft, zeigt (a, b, c) und (a, c, d) nach +Y:
    private static void addQuadCCWTop(List<Triangle> tris, Vector3 a, Vector3 b, Vector3 c, Vector3 d, int color) {
        tris.add(new Triangle(a, b, c, 0f, 1f, 1f, 1f, 1f, 0f, color, null));
        tris.add(new Triangle(a, c, d, 0f, 1f, 1f, 0f, 0f, 0f, color, null));
    }

    private static void addQuadOutward(List<Triangle> tris, Vector3 a, Vector3 b, Vector3 c, Vector3 d, int color) {
        tris.add(new Triangle(a, b, c, 0f, 1f, 1f, 1f, 1f, 0f, color, null));
        tris.add(new Triangle(a, c, d, 0f, 1f, 1f, 0f, 0f, 0f, color, null));
    }
}