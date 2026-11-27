public class Camera {
    public Vector3 position = new Vector3(0, 0, 0);
    public Vector3 rotation = new Vector3(0, 0, 0);
    public float distance = 0f;

    public Camera() {}

    public Camera(Vector3 position, Vector3 rotation, float distance) {
        this.position = position.copy();
        this.rotation = rotation.copy();
        this.distance = distance;
    }
}
