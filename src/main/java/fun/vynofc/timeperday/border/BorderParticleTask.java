package fun.vynofc.timeperday.border;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;

public class BorderParticleTask implements Runnable {

    private static final Color BORDER_COLOR = Color.RED;
    private static final float PARTICLE_SIZE = 1.0f;
    private static final int SEGMENT_HALF_LENGTH = 15;
    private static final double PARTICLE_STEP = 0.8;
    private static final int WALL_HEIGHT = 3;
    private static final double WALL_STEP_Y = 0.6;

    private final BorderManager borderManager;
    private final double viewDistance;

    public BorderParticleTask(BorderManager borderManager, double viewDistance) {
        this.borderManager = borderManager;
        this.viewDistance = viewDistance;
    }

    @Override
    public void run() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            World world = player.getWorld();
            BorderData border = borderManager.getBorder(world.getName());
            if (border == null) {
                continue;
            }

            Location playerLoc = player.getLocation();
            double px = playerLoc.getX();
            double pz = playerLoc.getZ();

            switch (border.getShapeType()) {
                case SQUARE, RECTANGLE -> spawnSquareParticles(player, border, px, pz);
                case CIRCLE, ELLIPSE -> spawnEllipseParticles(player, border, px, pz);
            }
        }
    }

    private void spawnSquareParticles(Player player, BorderData border, double px, double pz) {
        double minX = border.getCenterX() - border.getRadiusX();
        double maxX = border.getCenterX() + border.getRadiusX();
        double minZ = border.getCenterZ() - border.getRadiusZ();
        double maxZ = border.getCenterZ() + border.getRadiusZ();

        double distToMinX = Math.abs(px - minX);
        double distToMaxX = Math.abs(px - maxX);
        double distToMinZ = Math.abs(pz - minZ);
        double distToMaxZ = Math.abs(pz - maxZ);

        double closestDist = Math.min(Math.min(distToMinX, distToMaxX), Math.min(distToMinZ, distToMaxZ));
        if (closestDist > viewDistance) {
            return;
        }

        if (closestDist == distToMinX) {
            spawnWallSegment(player, border, minX, px, pz, minZ, maxZ, true);
        } else if (closestDist == distToMaxX) {
            spawnWallSegment(player, border, maxX, px, pz, minZ, maxZ, true);
        } else if (closestDist == distToMinZ) {
            spawnWallSegment(player, border, minZ, pz, px, minX, maxX, false);
        } else {
            spawnWallSegment(player, border, maxZ, pz, px, minX, maxX, false);
        }
    }

    private void spawnEllipseParticles(Player player, BorderData border, double px, double pz) {
        double cx = border.getCenterX();
        double cz = border.getCenterZ();
        double rx = border.getRadiusX();
        double rz = border.getRadiusZ();

        double dx = px - cx;
        double dz = pz - cz;
        double dist = Math.sqrt(dx * dx + dz * dz);
        double angle = Math.atan2(dz, dx);

        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double denom = Math.sqrt((cos * cos) / (rx * rx) + (sin * sin) / (rz * rz));
        double edgeDist = 1.0 / denom;
        if (Math.abs(dist - edgeDist) > viewDistance) {
            return;
        }

        double playerY = player.getLocation().getY();
        World world = player.getWorld();

        double angleStep = PARTICLE_STEP / Math.max(rx, rz);
        double startAngle = angle - SEGMENT_HALF_LENGTH * angleStep;
        double endAngle = angle + SEGMENT_HALF_LENGTH * angleStep;

        for (double a = startAngle; a <= endAngle; a += angleStep) {
            double ca = Math.cos(a);
            double sa = Math.sin(a);
            double denomA = Math.sqrt((ca * ca) / (rx * rx) + (sa * sa) / (rz * rz));
            double bx = cx + ca / denomA;
            double bz = cz + sa / denomA;

            for (double yOff = 0; yOff < WALL_HEIGHT; yOff += WALL_STEP_Y) {
                Location loc = new Location(world, bx, playerY + yOff, bz);
                player.spawnParticle(Particle.DUST, loc, 1,
                        new Particle.DustOptions(BORDER_COLOR, PARTICLE_SIZE));
            }
        }
    }

    private void spawnWallSegment(Player player, BorderData border, double fixedCoord,
                                  double playerPrimary, double playerSecondary,
                                  double minSecondary, double maxSecondary, boolean isXFixed) {
        double playerY = player.getLocation().getY();
        World world = player.getWorld();

        double clampedSecondary = Math.max(minSecondary, Math.min(maxSecondary, playerSecondary));
        double startSecondary = clampedSecondary - SEGMENT_HALF_LENGTH;
        double endSecondary = clampedSecondary + SEGMENT_HALF_LENGTH;

        for (double secondary = startSecondary; secondary <= endSecondary; secondary += PARTICLE_STEP) {
            if (secondary < minSecondary || secondary > maxSecondary) {
                continue;
            }

            double x = isXFixed ? fixedCoord : secondary;
            double z = isXFixed ? secondary : fixedCoord;

            for (double yOff = 0; yOff < WALL_HEIGHT; yOff += WALL_STEP_Y) {
                Location loc = new Location(world, x, playerY + yOff, z);
                player.spawnParticle(Particle.DUST, loc, 1,
                        new Particle.DustOptions(BORDER_COLOR, PARTICLE_SIZE));
            }
        }
    }
}