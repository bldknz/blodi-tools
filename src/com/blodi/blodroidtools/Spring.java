package com.blodi.blodroidtools;

/** Damped spring, integrated in small fixed steps. */
public class Spring {
    public float value, velocity, target;
    public float stiffness = 400f, dampingRatio = 0.8f;
    private final float epsilon;

    public Spring(float epsilon) {
        this.epsilon = epsilon;
    }

    public void set(float stiffness, float dampingRatio) {
        this.stiffness = stiffness;
        this.dampingRatio = dampingRatio;
    }

    public void snap(float v) {
        value = target = v;
        velocity = 0;
    }

    public boolean isActive() {
        return Math.abs(velocity) > epsilon * 10 || Math.abs(value - target) > epsilon;
    }

    /** Advances by dt seconds; returns true while still moving. */
    public boolean step(float dt) {
        float c = 2f * dampingRatio * (float) Math.sqrt(stiffness);
        int n = Math.max(1, (int) Math.ceil(dt / 0.004f));
        float h = dt / n;
        for (int i = 0; i < n; i++) {
            float a = -stiffness * (value - target) - c * velocity;
            velocity += a * h;
            value += velocity * h;
        }
        if (!isActive()) {
            value = target;
            velocity = 0;
            return false;
        }
        return true;
    }
}
