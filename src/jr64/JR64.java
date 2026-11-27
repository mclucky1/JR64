import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import java.util.List;

public class JR64 {
    private int backgroundColor = 0x181828;

    public JR64(int backgroundColor) {
        this.backgroundColor = backgroundColor;
    }

    public BufferedImage render(Camera camera, int width, int height, List<Triangle> triangles) {
        width = Math.max(1, width);
        height = Math.max(1, height);

        int[] valueImage = new int[width * height];
        Arrays.fill(valueImage, backgroundColor);

        float[] zBuffer = new float[width * height];
        Arrays.fill(zBuffer, Float.POSITIVE_INFINITY);

        if (triangles != null) {
            for (Triangle triangle : triangles) {
                drawTriangle(valueImage, width, height, zBuffer, camera, triangle);
            }
        }

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        if (image.getRaster().getDataBuffer() instanceof DataBufferInt dataBuffer) {
            System.arraycopy(valueImage, 0, dataBuffer.getData(), 0, valueImage.length);
        }
        else {
            for (int y = 0; y < height; y++) {
                int row = y * width;
                for (int x = 0; x <width; x++) {
                    image.setRGB(x, y, valueImage[row + x]);
                }
            }
        }

        return image;
    }

    private void clear(BufferedImage image, int color) {
        int w = image.getWidth();
        int h = image.getHeight();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                image.setRGB(x, y, color);
            }
        }
    }

    private void drawTriangle(int[] image, int width, int height, float[] zBuffer, Camera camera, Triangle triangle) {
        if (triangle == null || triangle.c0 == null || triangle.c1 == null || triangle.c2 == null) return;

        for (Vector3 vector : new Vector3[] {triangle.c0, triangle.c1, triangle.c2}) {
            float distance = vector.distance(camera.position);
            if (distance > camera.distance) return;
        }

        float cosPitch = (float) Math.cos(camera.rotation.x);
        float sinPitch = (float) Math.sin(camera.rotation.x);
        float cosYaw = (float) Math.cos(camera.rotation.y);
        float sinYaw = (float) Math.sin(camera.rotation.y);

        float fx = sinYaw * cosPitch;
        float fy = -sinPitch;
        float fz = -cosYaw * cosPitch;

        float rx = -fz;
        float ry = 0f;
        float rz = fx;
        float rLen = (float) Math.sqrt(rx*rx + rz*rz);

        if (rLen > 0.00001f) {
            rx /= rLen;
            rz /= rLen;
        } else {
            rx = 1f;
            rz = 0f;
        }

        float ux = ry * fz - rz * fy;
        float uy = rz * fx - rx * fz;
        float uz = rx * fy - ry * fx;

        float[] p0 = toCameraSpace(triangle.c0, camera.position, rx, ry, rz, ux, uy, uz, fx, fy, fz);
        float[] p1 = toCameraSpace(triangle.c1, camera.position, rx, ry, rz, ux, uy, uz, fx, fy, fz);
        float[] p2 = toCameraSpace(triangle.c2, camera.position, rx, ry, rz, ux, uy, uz, fx, fy, fz);

        float d0 = -p0[2];
        float d1 = -p1[2];
        float d2 = -p2[2];
        float near = 0.1f;

        if (d0 <= near || d1 <= near || d2 <= near) return;

        float e1x = p1[0] - p0[0], e1y = p1[1] - p0[1], e1z = p1[2] - p0[2];
        float e2x = p2[0] - p0[0], e2y = p2[1] - p0[1], e2z = p2[2] - p0[2];
        float nx = e1y * e2z - e1z * e2y;
        float ny = e1z * e2x - e1x * e2z;
        float nz = e1x * e2y - e1y * e2x;

        if (nx * (-p0[0]) + ny * (-p0[1]) + nz * (-p0[2]) <= 0f) {
            return;
        }

        float fovScale = 1.0f / (float) Math.tan(Math.toRadians(65.0) * 0.5);
        float aspect = (float) width / (float) height;
        float scaleX = fovScale / aspect;
        float scaleY = fovScale;
        float halfW = width * 0.5f;
        float halfH = height * 0.5f;

        float sx0 = (p0[0] / d0) * scaleX * halfW + halfW;
        float sy0 = -(p0[1] / d0) * scaleY * halfH + halfH;

        float sx1 = (p1[0] / d1) * scaleX * halfW + halfW;
        float sy1 = -(p1[1] / d1) * scaleY * halfH + halfH;

        float sx2 = (p2[0] / d2) * scaleX * halfW + halfW;
        float sy2 = -(p2[1] / d2) * scaleY * halfH + halfH;

        int minX = Math.max(0, (int) Math.floor(Math.min(sx0, Math.min(sx1, sx2))));
        int maxX = Math.min(width - 1, (int) Math.ceil(Math.max(sx0, Math.max(sx1, sx2))));
        int minY = Math.max(0, (int) Math.floor(Math.min(sy0, Math.min(sy1, sy2))));
        int maxY = Math.min(height - 1, (int) Math.ceil(Math.max(sy0, Math.max(sy1, sy2))));

        float area = edge(sx0, sy0, sx1, sy1, sx2, sy2);
        if (Math.abs(area) < 0.0001f) {
            return;
        }

        float invD0 = 1.0f / d0;
        float invD1 = 1.0f / d1;
        float invD2 = 1.0f / d2;

        float u0d = triangle.u0 * invD0, v0d = triangle.v0 * invD0;
        float u1d = triangle.u1 * invD1, v1d = triangle.v1 * invD1;
        float u2d = triangle.u2 * invD2, v2d = triangle.v2 * invD2;

        boolean hasTex = triangle.textureExists();
        int texW = hasTex ? triangle.texture.getWidth() : 0;
        int texH = hasTex ? triangle.texture.getHeight() : 0;

        for (int y = minY; y <= maxY; y++) {
            float py = y + 0.5f;
            for (int x = minX; x <= maxX; x++) {
                float px = x + 0.5f;

                float w0 = edge(sx1, sy1, sx2, sy2, px, py);
                float w1 = edge(sx2, sy2, sx0, sy0, px, py);
                float w2 = edge(sx0, sy0, sx1, sy1, px, py);

                boolean inside = (area > 0f) ? (w0 >= 0f && w1 >= 0f && w2 >= 0f) : (w0 <= 0f && w1 <= 0f && w2 <= 0f);

                if (!inside) continue;

                float b0 = w0 / area;
                float b1 = w1 / area;
                float b2 = w2 / area;

                float invD = b0 * invD0 + b1 * invD1 + b2 * invD2;
                float depth = 1.0f / invD;
                int idx = y * width + x;

                if (depth < zBuffer[idx]) {
                    zBuffer[idx] = depth;

                    if (hasTex) {
                        float u = (b0 * u0d + b1 * u1d + b2 * u2d) / invD;
                        float v = (b0 * v0d + b1 * v1d + b2 * v2d) / invD;

                        int tx = Math.min(texW - 1, Math.max(0, (int) (u * texW)));
                        int ty = Math.min(texH - 1, Math.max(0, (int) (v * texH)));
                        image[idx] = triangle.texture.getRGB(tx, ty);
                    } else {
                        image[idx] = triangle.color;
                    }
                }
            }
        }
    }

    private float[] toCameraSpace(Vector3 p, Vector3 camPos, float rx, float ry, float rz, float ux, float uy, float uz, float fx, float fy, float fz) {
        float dx = p.x - camPos.x;
        float dy = p.y - camPos.y;
        float dz = p.z - camPos.z;

        return new float[] {dx * rx + dy * ry + dz * rz, dy * ux + dy * uy + dz * uz, -(dx * fx +dy * fy + dz * fz)};
    }

    private float edge(float ax, float ay, float bx, float by, float px, float py) {
        return (px -ax) * (by - ay) - (py - ay) * (bx - ax);
    }
}
