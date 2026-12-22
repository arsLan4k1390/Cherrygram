/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

package uz.unnarsx.cherrygram.profile;

final class CGGiftBubble {

    static final int POINT_COUNT = 16;
    static final float HIT_RADIUS = 1.07f;
    private static final float ORBIT_SPEED = 0.28f;

    private float orbitPhase, orbitRadius, orbitHeight, orbitTilt, orbitOffsetY, orbitSize;
    private float slotPhase, slotRadius, slotHeight, slotTilt, slotOffsetY, slotSize;
    private final float wobblePhase;
    float orbitX, orbitY, orbitDepth, orbitScale;

    final float[] shapeX = new float[POINT_COUNT];
    final float[] shapeY = new float[POINT_COUNT];
    private final float shapePhase, shapeRotation;

    float x, y, vx, vy;
    float scale = 1f;
    float stretch, stretchAngle;
    float giftX, giftY, giftRotation;
    float depth;
    boolean dragging;

    private boolean initialized;
    private float scaleVelocity;
    private float giftVX, giftVY;
    private float pointerX, pointerY;
    private float interactionTime, interactionDepth;

    CGGiftBubble(long giftId, int slot, int count) {
        wobblePhase = fraction(mix(giftId ^ 0x5DEECE66DL)) * (float) (Math.PI * 2);
        setSlot(giftId, slot, count);
        approachSlot(0f, true);

        final long shapeSeed = giftId ^ (giftId >>> 29) ^ (giftId << 17);
        final float variant = (shapeSeed & 65535L) / 65535f;
        shapePhase = variant * (float) (Math.PI * 2);
        shapeRotation = (variant - 0.5f) * 1.1f;
    }

    void setSlot(long giftId, int slot, int count) {
        long seed = mix(giftId ^ (slot * 0x9e3779b97f4a7c15L));
        slotPhase = (float) (slot * Math.PI * 2.0 / Math.max(1, count) - Math.PI * 0.5);

        final float rBase, hBase, offYBase, tiltBase;
        switch (slot % 3) {
            case 0: rBase = 1.14f; hBase = 0.96f; offYBase = 0.04f; tiltBase = -0.12f; break;
            case 1: rBase = 0.88f; hBase = 0.86f; offYBase = -0.22f; tiltBase = 0.08f; break;
            default: rBase = 0.98f; hBase = 1.06f; offYBase = 0.16f; tiltBase = -0.04f; break;
        }
        slotRadius = rBase + (fraction(seed = mix(seed)) - 0.5f) * 0.06f;
        slotHeight = hBase + (fraction(seed = mix(seed)) - 0.5f) * 0.06f;
        slotOffsetY = offYBase + (fraction(seed = mix(seed)) - 0.5f) * 0.04f;
        slotTilt = tiltBase + (fraction(seed = mix(seed)) - 0.5f) * 0.04f;
        slotSize = 0.88f + fraction(mix(seed)) * 0.14f;
    }

    void approachSlot(float dt, boolean snap) {
        final float k = snap ? 1f : 1f - (float) Math.exp(-dt / 0.35f);
        orbitPhase += (float) Math.atan2(Math.sin(slotPhase - orbitPhase), Math.cos(slotPhase - orbitPhase)) * k;
        orbitRadius += (slotRadius - orbitRadius) * k;
        orbitHeight += (slotHeight - orbitHeight) * k;
        orbitTilt += (slotTilt - orbitTilt) * k;
        orbitOffsetY += (slotOffsetY - orbitOffsetY) * k;
        orbitSize += (slotSize - orbitSize) * k;
    }

    void sampleOrbit(float time, float spin, float radiusX, float radiusY) {
        final float angle = orbitPhase + time * ORBIT_SPEED + spin;
        final float sin = (float) Math.sin(angle);
        final float cos = (float) Math.cos(angle);
        final float breathing = 1f + 0.02f * (float) Math.sin(time * 0.8f + wobblePhase);
        final float u = cos * radiusX * orbitRadius * breathing;
        final float v = sin * radiusY * orbitHeight;
        final float tiltSin = (float) Math.sin(orbitTilt);
        final float tiltCos = (float) Math.cos(orbitTilt);

        orbitDepth = sin;
        final float perspective = 1f / (1f - orbitDepth * 0.11f);
        orbitX = (u * tiltCos - v * tiltSin) * perspective;
        orbitY = (u * tiltSin + v * tiltCos) * perspective + orbitOffsetY * radiusY
                + (float) Math.sin(time * 1.1f + wobblePhase) * radiusY * 0.025f;
        orbitScale = orbitSize * (0.86f + 0.16f * orbitDepth);
    }

    void updateShape(float time) {
        final float cycle = time * 0.8f + shapePhase;
        final float aspect = 1f + 0.012f * (float) Math.sin(cycle);
        for (int i = 0; i < POINT_COUNT; i++) {
            final float angle = (float) (i * Math.PI * 2 / POINT_COUNT);
            final float radius = 1f + 0.035f * (float) Math.sin(angle * 2 + cycle)
                    + 0.009f * (float) Math.sin(angle * 3 - cycle * 0.7f + shapePhase);
            shapeX[i] = (float) Math.sin(angle) * radius * aspect;
            shapeY[i] = -(float) Math.cos(angle) * radius / aspect;
        }
    }

    float shapeRotation(float time) {
        final float idle = shapeRotation + 0.16f * (float) Math.sin(time * 0.38f + shapePhase);
        final float blend = Math.max(0f, Math.min(1f, (stretch - 0.055f) / 0.225f));
        final float moving = stretchAngle + (float) Math.PI / 2f;
        final float delta = (float) Math.atan2(Math.sin(moving - idle), Math.cos(moving - idle));
        return (float) Math.toDegrees(idle + delta * blend);
    }

    void update(float elapsed, float radius, boolean onOrbit) {
        if (!initialized) {
            x = orbitX;
            y = orbitY;
            vx = vy = giftX = giftY = giftVX = giftVY = 0f;
            scale = 1f;
            scaleVelocity = stretch = giftRotation = 0f;
            if (!dragging) interactionTime = 0f;
            initialized = true;
            if (!dragging) return;
        }
        float remaining = Math.max(0f, Math.min(elapsed, 0.05f));
        while (remaining > 0f) {
            final float dt = Math.min(remaining, 1f / 120f);
            remaining -= dt;
            final float tx = dragging ? pointerX : orbitX;
            final float ty = dragging ? pointerY : orbitY;
            interactionTime = Math.max(0f, interactionTime - dt);
            final float recovery = 1f - Math.min(1f, interactionTime / 0.65f);
            final float stiffness = dragging ? 190f : 8f + 30f * recovery;
            final float damping = dragging ? 23f : 1.8f + 5.7f * recovery;
            if (onOrbit && !dragging) {
                final float k = 1f - (float) Math.exp(-dt / 0.03f);
                final float nx = x + (tx - x) * k;
                final float ny = y + (ty - y) * k;
                vx = (nx - x) / dt;
                vy = (ny - y) / dt;
                x = nx;
                y = ny;
            } else {
                vx += ((tx - x) * stiffness - vx * damping) * dt;
                vy += ((ty - y) * stiffness - vy * damping) * dt;
                x += vx * dt;
                y += vy * dt;
            }

            scaleVelocity += ((dragging ? 1.7f : 1f) - scale) * 100f * dt - scaleVelocity * 13f * dt;
            scale += scaleVelocity * dt;
            final float speed = (float) Math.hypot(vx, vy);
            final float targetStretch = Math.min(0.28f, speed / Math.max(1f, radius * 42f));
            stretch += (targetStretch - stretch) * Math.min(1f, dt * 14f);
            if (speed > radius * 0.15f) {
                stretchAngle = (float) Math.atan2(vy, vx);
            }

            final float targetGiftX = clamp(-vx * 0.013f, -radius * 0.2f, radius * 0.2f);
            final float targetGiftY = clamp(-vy * 0.013f, -radius * 0.2f, radius * 0.2f);
            giftVX += ((targetGiftX - giftX) * 85f - giftVX * 12f) * dt;
            giftVY += ((targetGiftY - giftY) * 85f - giftVY * 12f) * dt;
            giftX += giftVX * dt;
            giftY += giftVY * dt;
            giftRotation += (clamp(-vx / Math.max(1f, radius * 2f), -14f, 14f) - giftRotation) * Math.min(1f, dt * 10f);
        }
    }

    void dragTo(float x, float y) {
        if (!dragging) interactionTime = 0f;
        pointerX = x;
        pointerY = y;
        dragging = true;
    }

    void release(float velocityX, float velocityY, float maxVelocity) {
        dragging = false;
        vx = velocityX;
        vy = velocityY;
        limitVelocity(maxVelocity);
        interactionDepth = clamp(depth, -1f, 1f);
        retainImpulse(Math.min(1f, (float) Math.hypot(vx, vy) / Math.max(1f, maxVelocity)));
    }

    void kick(float nx, float ny, float speed, float strength) {
        vx += nx * speed;
        vy += ny * speed;
        scaleVelocity += 2f * strength;
    }

    void resolveDepth() {
        if (dragging) {
            depth = 2f;
            return;
        }
        final float blend = Math.min(1f, interactionTime / 0.35f);
        depth = orbitDepth + (interactionDepth - orbitDepth) * blend;
    }

    private void retainImpulse(float strength) {
        if (interactionTime <= 0f || dragging) interactionDepth = clamp(depth, -1f, 1f);
        interactionTime = Math.max(interactionTime, 0.45f + strength * 0.95f);
    }

    void limitVelocity(float maxVelocity) {
        final float speed = (float) Math.hypot(vx, vy);
        if (speed > maxVelocity && speed > 0f) {
            final float k = maxVelocity / speed;
            vx *= k;
            vy *= k;
        }
    }

    void collideWith(CGGiftBubble other, float radius, float otherRadius, float maxVelocity) {
        if (radius <= 0f || otherRadius <= 0f || dragging && other.dragging) return;
        if (depth < -0.15f && other.depth > 0.15f || depth > 0.15f && other.depth < -0.15f) return;
        final float dx = other.x - x;
        final float dy = other.y - y;
        final float sum = radius + otherRadius;
        final float distanceSquared = dx * dx + dy * dy;
        if (distanceSquared >= sum * sum) return;
        final float distance = (float) Math.sqrt(distanceSquared);
        final float nx = distance > 0.001f ? dx / distance : 1f;
        final float ny = distance > 0.001f ? dy / distance : 0f;
        final float inverseMass = dragging ? 0f : 1f / (radius * radius);
        final float otherInverseMass = other.dragging ? 0f : 1f / (otherRadius * otherRadius);
        final float totalInverseMass = inverseMass + otherInverseMass;
        if (totalInverseMass <= 0f) return;

        final float correction = Math.max(0f, sum - distance - sum * 0.01f) * 0.85f / totalInverseMass;
        x -= nx * correction * inverseMass;
        y -= ny * correction * inverseMass;
        other.x += nx * correction * otherInverseMass;
        other.y += ny * correction * otherInverseMass;

        final float closingVelocity = (other.vx - vx) * nx + (other.vy - vy) * ny;
        if (closingVelocity >= 0f) return;
        final float impulse = -1.8f * closingVelocity / totalInverseMass;
        vx -= nx * impulse * inverseMass;
        vy -= ny * impulse * inverseMass;
        other.vx += nx * impulse * otherInverseMass;
        other.vy += ny * impulse * otherInverseMass;
        limitVelocity(maxVelocity);
        other.limitVelocity(maxVelocity);

        if (-closingVelocity > sum * 0.75f) {
            final float strength = Math.min(1f, -closingVelocity / Math.max(1f, maxVelocity * 0.65f));
            if (!dragging) retainImpulse(strength);
            if (!other.dragging) other.retainImpulse(strength);
            stretch = Math.max(stretch, 0.08f + strength * 0.16f);
            other.stretch = Math.max(other.stretch, 0.08f + strength * 0.16f);
            stretchAngle = (float) Math.atan2(ny, nx);
            other.stretchAngle = stretchAngle + (float) Math.PI;
        }
    }

    void constrain(float minX, float maxX, float minY, float maxY) {
        if (minX > maxX || minY > maxY) return;
        if (x < minX || x > maxX) {
            x = clamp(x, minX, maxX);
            vx *= -0.35f;
        }
        if (y < minY || y > maxY) {
            y = clamp(y, minY, maxY);
            vy *= -0.35f;
        }
        if (dragging) {
            pointerX = clamp(pointerX, minX, maxX);
            pointerY = clamp(pointerY, minY, maxY);
        }
    }

    void reset() {
        initialized = false;
        dragging = false;
        interactionTime = 0f;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static long mix(long value) {
        value = (value ^ (value >>> 30)) * 0xbf58476d1ce4e5b9L;
        value = (value ^ (value >>> 27)) * 0x94d049bb133111ebL;
        return value ^ (value >>> 31);
    }

    private static float fraction(long value) {
        return (value >>> 40) / 16777216f;
    }

}