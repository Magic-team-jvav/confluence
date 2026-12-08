package org.confluence.mod.client.effect;

import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.item.mana.ArcSurgePattern;

import java.util.ArrayList;
import java.util.List;

final class ArcSurgeMotion {
    private record Channel(ArcSurgePattern.Path path, double[] follow) {}

    private final List<Channel> channels = new ArrayList<>();

    ArcSurgeMotion(List<ArcSurgePattern.Path> paths) {
        for (var path : paths) {
            var points = path.points();
            double[] follow = new double[points.size()];
            double rootFollow = 1;
            if (path.parent() >= 0 && path.parent() < channels.size()) {
                Channel parent = channels.get(path.parent());
                int root = path.rootIndex();
                if (root < 0 || root >= parent.follow.length)
                    throw new IllegalArgumentException("Invalid arc junction");
                rootFollow = parent.follow[root];
                // 分支与主弧共用接点，避免网络量化造成断缝。
                var canonical = new ArrayList<>(points);
                canonical.set(0, parent.path.points().get(root));
                path = new ArcSurgePattern.Path(path.depth(), path.parent(), root, canonical);
                points = path.points();
            }
            double span = points.get(0).distanceToSqr(points.get(points.size() - 1));
            for (int i = 0; i < points.size(); i++) {
                double weight = span > 1.0E-9 ? Math.max(0, 1 - points.get(i).distanceToSqr(points.get(0)) / span) : 0;
                follow[i] = rootFollow * weight * weight;
            }
            channels.add(new Channel(path, follow));
        }
    }

    private static Vec3 follow(Channel channel, int index, Vec3 displacement) {
        return channel.path.points().get(index).add(displacement.scale(channel.follow[index]));
    }

    List<ArcSurgePattern.Path> paths(Vec3 displacement) {
        List<ArcSurgePattern.Path> result = new ArrayList<>();
        for (Channel channel : channels) {
            List<Vec3> points = new ArrayList<>();
            for (int i = 0; i < channel.follow.length; i++)
                points.add(follow(channel, i, displacement));
            result.add(new ArcSurgePattern.Path(channel.path.depth(), channel.path.parent(), channel.path.rootIndex(), points));
        }
        return result;
    }
}
