public class Vector3 {
    public float x;
    public float y;
    public float z;

    public Vector3(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public Vector3() {
        this(0f, 0f, 0f);
    }

    public Vector3 copy() {
        return new Vector3(this.x, this.y, this.z);
    }

    public void set(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public void add(Vector3 vector) {
        this.x += vector.x;
        this.y += vector.y;
        this.z += vector.z;
    }

    public void sub(Vector3 vector) {
        this.x -= vector.x;
        this.y -= vector.y;
        this.z -= vector.z;
    }

    public void scale(float multiplier) {
        this.x *= multiplier;
        this.y *= multiplier;
        this.z *= multiplier;
    }

    public Vector3 addNew(Vector3 vector) {
        return new Vector3(this.x + vector.x, this.y + vector.y, this.z + vector.z);
    }

    public Vector3 subNew(Vector3 vector) {
        return new Vector3(this.x - vector.x, this.y - vector.y, this.z - vector.z);
    }

    public Vector3 scaleNew(float multiplier) {
        return new Vector3(this.x * multiplier, this.y * multiplier, this.z * multiplier);
    }

    public float length() {
        return (float) Math.sqrt(x*x + y*y + z*z);
    }

    public Vector3 normalize() {
        float len = length();
        if (len > 0.00001f) {
            return new Vector3(this.x / len, this.y / len, this.z / len);
        }
        return this;
    }

    public float distance(Vector3 vector) {
        float dx = this.x - vector.x;
        float dy = this.y - vector.y;
        float dz = this.z - vector.z;
        return (float) Math.sqrt(dx*dx + dy*dy + dz*dz);
    }

    public float dot(Vector3 vector) {
        return this.x * vector.x + this.y * vector.y + this.z * vector.z;
    }

    public Vector3 cross(Vector3 vector) {
        return new Vector3(
                this.y * vector.z - this.z * vector.y,
                this.z * vector.x - this.x * vector.z,
                this.x * vector.y - this.y * vector.x
        );
    }

    public float lengthSquared() {
        return x*x + y*y + z*z;
    }
}
