import java.awt.image.BufferedImage;

public class Triangle {
    public final Vector3 c0;
    public final Vector3 c1;
    public final Vector3 c2;

    public final float u0, v0;
    public final float u1, v1;
    public final float u2, v2;

    public final BufferedImage texture;
    public final int color;

    public Triangle(Vector3 c0, Vector3 c1, Vector3 c2, int color) {
        this(c0, c1, c2, 0f, 0f, 1f, 0f, 0f, 1f, color, null);
    }

    public Triangle(Vector3 c0, Vector3 c1, Vector3 c2, int color, BufferedImage image) {
        this(c0, c1, c2, 0f, 0f, 1f, 0f, 0f, 1f, color, image);
    }

    public Triangle(Vector3 c0, Vector3 c1, Vector3 c2, float u0, float v0, float u1, float v1, float u2, float v2, int color, BufferedImage texture) {
        this.c0 = c0;
        this.c1 = c1;
        this.c2 = c2;

        this.u0 = u0;
        this.u1 = u1;
        this.u2 = u2;

        this.v0 = v0;
        this.v1 = v1;
        this.v2 = v2;

        this.texture = texture;
        this.color = color;
    }

    public boolean textureExists() {
        return texture != null && texture.getWidth() > 0 && texture.getHeight() > 0;
    }
}
