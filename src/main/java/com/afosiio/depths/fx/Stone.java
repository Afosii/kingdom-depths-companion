package com.afosiio.depths.fx;

import com.afosiio.depths.fx.Gpu.Layer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

// The faces of the blocks around an effect: light falls on them, and circles, ice and lava lie on them, steps and all.
final class Stone {
   private static final Direction[] SIDES = Direction.values();
   private static final Face[] NONE = new Face[0];
   private final Map<Long, Face[]> blocks = new HashMap<>();
   private final Map<Long, Pool> pools = new HashMap<>();
   private final List<Lamp> lamps = new ArrayList<>();
   private final RandomSource random = RandomSource.create();
   private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(), next = new BlockPos.MutableBlockPos();
   private double forget;

   static final class Face {
      final double[] x = new double[4], y = new double[4], z = new double[4];
      final float[] u = new float[4], v = new float[4];
      float nx, ny, nz;
   }

   private record Lamp(double x, double y, double z, double r, int rgb, double strength) {
   }

   private static final class Pool {
      Face[] faces;
      double used;
   }

   private Face[] block(ClientLevel w, BlockStateModelSet models, int x, int y, int z) {
      long key = BlockPos.asLong(x, y, z);
      Face[] had = this.blocks.get(key);
      if (had != null) {
         return had;
      }

      this.at.set(x, y, z);
      BlockState s = w.getBlockState(this.at);
      Face[] out = NONE;
      if (!s.isAir() && s.getRenderShape() == RenderShape.MODEL) {
         boolean[] open = new boolean[SIDES.length];
         boolean any = !s.isSolidRender();
         for (Direction d : SIDES) {
            this.next.setWithOffset(this.at, d);
            any |= open[d.ordinal()] = Block.shouldRenderFace(s, w.getBlockState(this.next), d);
         }

         if (!any) {                               // walled in on every side
            this.blocks.put(key, NONE);
            return NONE;
         }

         BlockStateModel m = models.get(s);
         List<BlockStateModelPart> parts = new ArrayList<>();
         this.random.setSeed(s.getSeed(this.at));
         m.collectParts(this.random, parts);
         Vec3 off = s.getOffset(this.at);
         List<Face> l = new ArrayList<>();
         for (Direction d : SIDES) {
            if (open[d.ordinal()]) {
               for (BlockStateModelPart p : parts) {
                  add(l, p.getQuads(d), x + off.x, y + off.y, z + off.z);
               }
            }
         }

         for (BlockStateModelPart p : parts) {
            add(l, p.getQuads(null), x + off.x, y + off.y, z + off.z);
         }

         out = l.isEmpty() ? NONE : l.toArray(NONE);
      }

      this.blocks.put(key, out);
      return out;
   }

   private static void add(List<Face> to, List<BakedQuad> quads, double x, double y, double z) {
      for (BakedQuad q : quads) {
         Face f = new Face();
         for (int i = 0; i < 4; i++) {
            f.x[i] = x + q.position(i).x();
            f.y[i] = y + q.position(i).y();
            f.z[i] = z + q.position(i).z();
            f.u[i] = UVPair.unpackU(q.packedUV(i));
            f.v[i] = UVPair.unpackV(q.packedUV(i));
         }

         double ax = f.x[1] - f.x[0], ay = f.y[1] - f.y[0], az = f.z[1] - f.z[0], bx = f.x[2] - f.x[0], by = f.y[2] - f.y[0], bz = f.z[2] - f.z[0];
         double nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, n = Math.sqrt(nx * nx + ny * ny + nz * nz);
         if (n > 1e-9) {
            f.nx = (float)(nx / n);
            f.ny = (float)(ny / n);
            f.nz = (float)(nz / n);
            to.add(f);
         }
      }
   }

   void clear() {
      this.blocks.clear();
      this.pools.clear();
      this.lamps.clear();
   }

   // ------------------------------------------------------------------ light

   void lamp(double x, double y, double z, double radius, int rgb, double strength) {
      if (strength > 0.02 && radius > 0.5) {
         this.lamps.add(new Lamp(x, y, z, Math.min(radius, 13), rgb, strength));
      }
   }

   void shine(Pen pen, double now, int most, int faces) {
      ClientLevel w = Minecraft.getInstance().level;
      if (now > this.forget) {                    // blocks change
         this.forget = now + 4;
         this.blocks.clear();
         this.pools.clear();
      }

      if (most <= 0 || w == null) {
         this.lamps.clear();
         return;
      }

      this.lamps.sort((a, b) -> Double.compare(b.strength * b.r / (4 + pen.away(b.x, b.y, b.z)), a.strength * a.r / (4 + pen.away(a.x, a.y, a.z))));
      BlockStateModelSet models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
      int left = faces;
      for (int i = 0; i < Math.min(most, this.lamps.size()) && left > 0; i++) {
         Lamp l = this.lamps.get(i);
         left -= this.shine(pen, w, models, l, now);
      }

      this.lamps.clear();
      this.pools.values().removeIf(p -> now - p.used > 0.5);
   }

   private int shine(Pen pen, ClientLevel w, BlockStateModelSet models, Lamp l, double now) {
      int bx = floor(l.x), by = floor(l.y), bz = floor(l.z), r = (int)Math.ceil(l.r);
      long key = BlockPos.asLong(bx, by, bz) * 31 + r;
      Pool p = this.pools.get(key);
      if (p == null) {
         p = new Pool();
         List<Face> found = new ArrayList<>();
         for (int y = by - r; y <= by + r; y++) {
            for (int x = bx - r; x <= bx + r; x++) {
               for (int z = bz - r; z <= bz + r; z++) {
                  int dx = x - bx, dy = y - by, dz = z - bz;
                  if (dx * dx + dy * dy + dz * dz <= (r + 1) * (r + 1)) {
                     for (Face f : this.block(w, models, x, y, z)) {
                        // only what faces the light
                        if (f.nx * (l.x - f.x[0]) + f.ny * (l.y - f.y[0]) + f.nz * (l.z - f.z[0]) > -0.6) {
                           found.add(f);
                        }
                     }
                  }
               }
            }
         }

         p.faces = found.toArray(NONE);
         this.pools.put(key, p);
      }

      p.used = now;
      double rr = l.r * l.r;
      int cr = l.rgb >> 16 & 255, cg = l.rgb >> 8 & 255, cb = l.rgb & 255, n = 0;
      int[] c = new int[4];
      pen.kind(0, 0);
      for (Face f : p.faces) {
         boolean any = false;
         for (int i = 0; i < 4; i++) {
            double dx = l.x - f.x[i], dy = l.y - f.y[i], dz = l.z - f.z[i], d2 = dx * dx + dy * dy + dz * dz, k = 0;
            if (d2 < rr) {
               double d = Math.sqrt(d2) + 1e-6, fall = 1 - d2 / rr;
               k = fall * fall * l.strength * Math.max(0, 0.25 + 0.75 * (f.nx * dx + f.ny * dy + f.nz * dz) / d);
            }

            k = Math.min(1, k);
            c[i] = 0xFF000000 | (int)(cr * k) << 16 | (int)(cg * k) << 8 | (int)(cb * k);
            any |= k > 0.01;
         }

         if (any) {
            n++;
            for (int i = 0; i < 4; i++) {
               pen.vertex(Layer.LIGHT, f.x[i], f.y[i], f.z[i], f.u[i], f.v[i], c[i]);
            }
         }
      }

      return n;
   }

   // ------------------------------------------------------------------ the ground

   // the tops of the blocks within `r`, not far above or below y
   Face[] floor(double x, double y, double z, double r) {
      ClientLevel w = Minecraft.getInstance().level;
      if (w == null) {
         return NONE;
      }

      BlockStateModelSet models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
      List<Face> found = new ArrayList<>();
      for (int by = floor(y - 2.2); by <= floor(y + 1.1); by++) {
         for (int bx = floor(x - r); bx <= floor(x + r); bx++) {
            for (int bz = floor(z - r); bz <= floor(z + r); bz++) {
               double nx = Math.max(bx, Math.min(bx + 1, x)) - x, nz = Math.max(bz, Math.min(bz + 1, z)) - z;
               if (nx * nx + nz * nz < r * r) {
                  for (Face f : this.block(w, models, bx, by, bz)) {
                     if (f.ny > 0.9F && f.y[0] > y - 1.7 && f.y[0] < y + 1.2) {
                        found.add(f);
                     }
                  }
               }
            }
         }
      }

      return found.toArray(NONE);
   }

   // lays a picture of `r` around a point over those faces
   static void lay(Pen pen, Face[] on, double x, double z, double r, double turn, int argb) {
      double c = Math.cos(turn) / r, s = Math.sin(turn) / r;
      for (Face f : on) {
         double fx = (f.x[0] + f.x[2]) / 2 - x, fz = (f.z[0] + f.z[2]) / 2 - z;
         if (fx * fx + fz * fz > (r + 0.8) * (r + 0.8)) {
            continue;
         }

         for (int i = 0; i < 4; i++) {
            double dx = f.x[i] - x, dz = f.z[i] - z;
            pen.vertex(Layer.GROUND, f.x[i], f.y[i] + 0.004, f.z[i], dx * c - dz * s, dx * s + dz * c, argb);
         }
      }
   }

   // the height of the ground under a point (or the point itself, if it hangs over nothing)
   static double ground(double x, double y, double z) {
      return seek(x, y + 0.3, z, -1, 6, y);
   }

   static double ceiling(double x, double y, double z, int up) {
      return seek(x, y, z, 1, up, y + up);
   }

   private static double seek(double x, double y, double z, int way, int far, double or) {
      ClientLevel w = Minecraft.getInstance().level;
      if (w == null) {
         return or;
      }

      BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
      for (int i = 0; i <= far; i++) {
         p.set(floor(x), floor(y) + i * way, floor(z));
         VoxelShape s = w.getBlockState(p).getCollisionShape(w, p);
         if (!s.isEmpty()) {
            double edge = p.getY() + (way < 0 ? s.max(Direction.Axis.Y) : s.min(Direction.Axis.Y));
            if (way < 0 ? edge <= y + 0.8 : edge >= y) {
               return edge;
            }
         }
      }

      return or;
   }

   static int floor(double d) {
      return (int)Math.floor(d);
   }
}
