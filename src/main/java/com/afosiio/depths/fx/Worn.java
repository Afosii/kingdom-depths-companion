package com.afosiio.depths.fx;

import static com.afosiio.depths.fx.Fx.rnd;

import com.afosiio.depths.fx.Gpu.Layer;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

// A Suit on somebody: it turns with their body, nods with their head, and burns out when they fall. The server says who
// wears what; everybody without the mod sees the creature as the game draws it.
final class Worn implements Fx.Show {
   private static final double FAR = 56;
   private static final Map<Integer, String> LOOKS = new HashMap<>();
   private static final Set<Integer> ON = new HashSet<>();
   private final int id;
   private final String look;
   private Suit suit;
   private double age, embers, smoke, drops, sample, lagX, lagZ;
   private Vec3 was;
   private final double[][] trails = new double[2][18];     // where the two eyes have just been
   private int known;
   // this frame's wearer
   private double x, y, z, s, bodyC, bodyS, headC, headS, nodC, nodS;

   private Worn(int id, String look) {
      this.id = id;
      this.look = look;
   }

   // {"k":"looks","l":[[id,"look"],...]}: everybody near you who wears something
   static void hear(JsonObject o) {
      LOOKS.clear();
      for (JsonElement e : o.getAsJsonArray("l")) {
         JsonArray a = e.getAsJsonArray();
         LOOKS.put(a.get(0).getAsInt(), a.get(1).getAsString());
      }
   }

   // nothing's drawn any more; who wears what stays known until the server says otherwise
   static void clear() {
      ON.clear();
   }

   static void forget() {
      LOOKS.clear();
      ON.clear();
   }

   static void keep() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return;
      }

      for (Map.Entry<Integer, String> l : LOOKS.entrySet()) {
         int id = l.getKey();
         if (!ON.contains(id) && mc.level.getEntity(id) != null && Fx.show(l.getValue().equals("totem") ? new Tomb(id, () -> ON.remove(id)) : new Worn(id, l.getValue()))) {
            ON.add(id);
         }
      }
   }

   private boolean off() {
      ON.remove(this.id);
      return false;
   }

   // ------------------------------------------------------------------ where things are on them

   private void stand(LivingEntity e, Pen pen) {
      Vec3 p = Fx.pos(e, pen);
      this.x = p.x;
      this.y = p.y;
      this.z = p.z;
      this.s = e.getScale() * this.suit.b.scale();
      double body = Math.toRadians(e.yBodyRotO + wrap(e.yBodyRot - e.yBodyRotO) * pen.part), head = Math.toRadians(e.getViewYRot(pen.part)), nod = Math.toRadians(e.getViewXRot(pen.part));
      this.bodyC = Math.cos(body);
      this.bodyS = Math.sin(body);
      this.headC = Math.cos(head);
      this.headS = Math.sin(head);
      this.nodC = Math.cos(nod);
      this.nodS = Math.sin(nod);
   }

   private static double wrap(double d) {
      double k = d % 360;
      return k >= 180 ? k - 360 : k < -180 ? k + 360 : k;
   }

   // from the suit's own measure (side, up, ahead) into the world
   private void put(boolean head, double a, double b, double c, double[] to, int at) {
      double side = a * this.s, up = b * this.s, ahead = c * this.s;
      if (head) {
         double u = up * this.nodC - ahead * this.nodS, f = up * this.nodS + ahead * this.nodC, n = this.suit.b.ahead() * this.s;
         to[at] = this.x + side * this.headC - f * this.headS - n * this.bodyS;
         to[at + 1] = this.y + this.suit.b.neck() * this.s + u;
         to[at + 2] = this.z + side * this.headS + f * this.headC + n * this.bodyC;
      } else {
         to[at] = this.x + side * this.bodyC - ahead * this.bodyS;
         to[at + 1] = this.y + up;
         to[at + 2] = this.z + side * this.bodyS + ahead * this.bodyC;
      }
   }

   // ------------------------------------------------------------------ drawing

   @Override
   public boolean frame(Pen pen, double dt) {
      Entity w = Minecraft.getInstance().level.getEntity(this.id);
      if (!(w instanceof LivingEntity e) || w.isRemoved() || !e.isDeadOrDying() && !this.look.equals(LOOKS.get(this.id))) {
         return this.off();
      }

      if (this.suit == null) {
         this.suit = Suit.of(this.look, e);
      }

      this.stand(e, pen);
      if (e.isDeadOrDying()) {
         this.fall();
         LOOKS.remove(this.id);
         return this.off();
      }

      double away = pen.away(this.x, this.y, this.z);
      if (e.isInvisible() || away > FAR || Fx.own(e)) {
         this.known = 0;
         return true;
      }

      this.age += dt;
      this.drag(dt);
      double in = Shapes.ease(this.age / 0.7), t = this.age;
      boolean near = away < 26;
      Hue h = this.suit.hue;
      for (Suit.Part p : this.suit.parts) {
         this.rod(pen, p, in, t, near ? p.sides : 3);
      }

      double[] a = new double[3];
      if (this.suit.core != null) {
         double[] c = this.suit.core;
         this.put(false, 0, c[0], c[1], a, 0);
         double beat = 1 + 0.12 * Math.sin(t * 3.1) + 0.05 * Math.sin(t * 9.7), r = c[2] * this.s * beat * in;
         double calm = Math.min(1, pen.away(a[0], a[1], a[2]) / (r * 8));        // toe to toe with it the fire would fill the screen
         r *= 0.45 + 0.55 * calm;
         // it faces us while their chest does: brought forward by as much as it leans into the body, gone from behind
         double[] to = pen.toward(a[0], a[1], a[2]);
         double facing = to[2] * this.bodyC - to[0] * this.bodyS, k = Math.max(0, Math.min(1, facing * 2.4 + 0.1)), lean = r * 1.7 * Math.sqrt(Math.max(0, 1 - facing * facing));
         if (k > 0 && lean < away * 0.8) {
            for (int i = 0; i < 3; i++) {
               a[i] += to[i] * lean;
            }

            pen.kind(Kind.GLOW, 0).args(0.9, 0).sprite(Layer.GLOW, a[0], a[1], a[2], r * 1.7, 0, Hue.a(h.mid(), 0.85 * k * (0.2 + 0.8 * calm)));
            pen.kind(Kind.FIRE, this.id).args(0.12, 0).sprite(Layer.GLOW, a[0], a[1], a[2], r * 0.8, t * 0.7, Hue.a(h.mid(), 0.8 * k * (0.35 + 0.65 * calm)));
         }
      }

      for (double[] l : this.suit.lights) {
         this.put(l[0] > 0, l[1], l[2], l[3], a, 0);
         double r = l[4] * this.s * in * (1 + 0.14 * Math.sin(t * 7 + l[1] * 40 + l[3] * 23));
         pen.kind(Kind.GLOW, 0).args(1.5, 0).sprite(Layer.GLOW, a[0], a[1], a[2], r, 0, Hue.a(h.mid(), 0.9));
      }

      this.eyes(pen, dt, in, near);
      if (this.suit.mantle != null && near) {
         this.mantle(pen, t, in);
      }

      this.orbit(pen, t, in);
      if (this.suit.ground && near) {
         double r = Math.max(0.9, 0.62 * this.s), f = Stone.ground(this.x, this.y + 0.4, this.z);
         pen.kind(Kind.RING, this.id).args(0.3, 0.8);
         pen.plate(Layer.GLOW, this.x, f + 0.03, this.z, r, 0, 0, 0, 0, r, Hue.a(h.mid(), 0.42 * in));
      }

      Fx.STONE.lamp(this.x, this.y + this.suit.b.chest() * this.s, this.z, 3 + this.s * 1.5, h.mid(), (this.suit.core != null ? 0.6 : 0.34) * in);
      this.air(dt, near);
      return true;
   }

   // hanging things trail behind whoever walks
   private void drag(double dt) {
      Vec3 now = new Vec3(this.x, this.y, this.z);
      if (this.was != null && dt > 0.0001) {
         double k = Math.min(1, dt * 5), vx = Math.max(-6, Math.min(6, (now.x - this.was.x) / dt)), vz = Math.max(-6, Math.min(6, (now.z - this.was.z) / dt));
         this.lagX += (vx - this.lagX) * k;
         this.lagZ += (vz - this.lagZ) * k;
      }

      this.was = now;
   }

   private void rod(Pen pen, Suit.Part p, double in, double t, int sides) {
      int n = p.p.length / 3;
      double[] q = new double[p.p.length];
      for (int i = 0; i < n; i++) {
         this.put(p.head, p.p[i * 3], p.p[i * 3 + 1], p.p[i * 3 + 2], q, i * 3);
         if (p.sway > 0) {
            double f = i / (double)(n - 1), k = p.sway * f * Math.sqrt(f) * this.s;
            q[i * 3] += k * (0.13 * Math.sin(t * 1.9 + p.seed + f * 3.2) - this.lagX * 0.09);
            q[i * 3 + 1] += k * Math.min(0.5, Math.hypot(this.lagX, this.lagZ) * 0.05);
            q[i * 3 + 2] += k * (0.13 * Math.cos(t * 1.6 + p.seed * 1.7 + f * 2.8) - this.lagZ * 0.09);
         }
      }

      Shapes.tube(pen, p.kind, p.heat, p.coat, q, n, p.w0 * this.s * in, p.w1 * this.s * in, sides, p.seed, Hue.a(this.suit.hue.mid(), 1));
   }

   private void eyes(Pen pen, double dt, double in, boolean near) {
      Hue h = this.suit.hue;
      double[] a = new double[3];
      this.sample += dt;
      boolean step = this.sample > 0.035;
      this.sample = step ? 0 : this.sample;
      for (int i = 0; i < this.suit.eyes.size(); i++) {
         double[] e = this.suit.eyes.get(i);
         this.put(true, e[0], e[1], e[2], a, 0);
         double r = e[3] * this.s * in;
         pen.kind(Kind.GLOW, 0).args(2.2, 0).sprite(Layer.GLOW, a[0], a[1], a[2], r * 1.25, 0, Hue.a(h.mid(), 1));
         if (i > 1 || !near) {
            continue;
         }

         double[] l = this.trails[i];
         if (this.known == 0) {
            for (int j = 0; j < 6; j++) {
               System.arraycopy(a, 0, l, j * 3, 3);
            }
         } else if (step) {                         // the fire is left hanging where the eyes were
            System.arraycopy(l, 0, l, 3, 15);
            for (int j = 1; j < 6; j++) {
               l[j * 3 + 1] += 0.012 * this.s;
            }
         }

         System.arraycopy(a, 0, l, 0, 3);
         pen.kind(Kind.BEAM, this.id + i).args(0.4, 0.5).ribbon(Layer.GLOW, l, 6, r * 0.62, 0.004, Hue.a(h.mid(), 0.9), Hue.a(h.edge(), 0));
      }

      this.known = 1;
   }

   // rags of light from the shoulders to the ground
   private void mantle(Pen pen, double t, double in) {
      Hue h = this.suit.mantle;
      Suit.Body b = this.suit.b;
      double[] q = new double[24];
      for (int i = 0; i < 7; i++) {
         double k = i / 3.0 - 1, len = b.shoulder() * (0.86 - 0.1 * (i % 2));
         for (int j = 0; j < 8; j++) {
            double f = j / 7.0, wave = f * f;
            this.put(false, k * b.wide() * (0.95 + 0.55 * f) + 0.05 * wave * Math.sin(t * 2.1 + i * 1.3 + f * 4), b.shoulder() - 0.04 - len * f, -b.deep() - 0.05 - 0.2 * wave - 0.05 * wave * Math.sin(t * 1.7 + i + f * 3), q, j * 3);
            q[j * 3] -= this.lagX * 0.11 * wave * this.s;
            q[j * 3 + 2] -= this.lagZ * 0.11 * wave * this.s;
         }

         double w = 0.11 * this.s * in;
         pen.kind(Kind.BEAM, this.id + i * 31).args(0, 0.35).ribbon(Layer.SMOKE, q, 8, w * 1.2, w * 0.7, Hue.a(h.smoke(), 0.9), Hue.a(h.smoke(), 0.2));
         pen.kind(Kind.BEAM, this.id + i * 57).args(0.1, 0.85).ribbon(Layer.GLOW, q, 8, w, w * 0.6, Hue.a(h.mid(), 0.5), Hue.a(h.edge(), 0.06));
      }
   }

   private void orbit(Pen pen, double t, double in) {
      Hue h = this.suit.hue;
      for (int i = 0; i < this.suit.orbiters; i++) {
         double a = t * (0.7 + 0.12 * (i % 3)) * (i % 4 == 3 ? -1 : 1) + Math.PI * 2 * i / this.suit.orbiters, r = this.suit.orbitR * this.s * in * (1 + 0.13 * Math.sin(i * 2.1)), up = (this.suit.orbitY + 0.28 * Math.sin(t * 0.9 + i * 1.9)) * this.s;
         double px = this.x + Math.cos(a) * r, py = this.y + up, pz = this.z + Math.sin(a) * r, size = (0.1 + 0.05 * (i % 3)) * this.s * in;
         if (this.suit.orbitKind == Kind.FLARE) {      // moths
            pen.kind(Kind.FLARE, i).args(0, t * 3 + i).sprite(Layer.GLOW, px, py + 0.1 * Math.sin(t * 11 + i), pz, size * 1.5, 0, Hue.a(h.mid(), 0.9));
            continue;
         }

         double[] d = Shapes.unit(Math.sin(t * 0.8 + i), 1.2 + Math.sin(i * 1.4), Math.cos(t * 0.6 + i * 2));
         if (this.suit.orbitKind == Kind.ICE) {
            Shapes.shard(pen, px, py, pz, d, size * 2.6, size * 0.5, t + i, 40 + i, Hue.a(h.mid(), 1));
         } else {
            Shapes.slab(pen, this.suit.orbitKind, 1.8, px, py, pz, d, size * 2.4, size * 0.6, t + i, 40 + i, Hue.a(h.mid(), 1));
         }
      }
   }

   private void air(double dt, boolean near) {
      double k = dt * Fx.much * (near ? 1 : 0.35), wide = this.suit.b.wide() * this.s * 1.1, tall = this.suit.b.shoulder() * this.s;
      Hue h = this.suit.hue;
      for (this.embers += k * this.suit.embers; this.embers > 1; this.embers--) {
         double a = rnd(0, 6.283), r = wide * rnd(0.5, 1.2);
         Fx.DOTS.add(Kind.GLOW).at(this.x + Math.cos(a) * r, this.y + rnd(0.15, 1.1) * tall, this.z + Math.sin(a) * r).go(rnd(-0.2, 0.2), rnd(0.4, 1.2), rnd(-0.2, 0.2)).lives(rnd(0.6, 1.5)).size(0.025 + 0.012 * this.s, 0.006).falls(-0.25, 0.4)
            .args(1.2, 0).colour(h.core(), 1, h.edge(), 0.8);
      }

      for (this.smoke += k * this.suit.smoke; this.smoke > 1; this.smoke--) {
         double a = rnd(0, 6.283), r = wide * rnd(0.3, 1.5);
         Fx.DOTS.add(Kind.SMOKE).at(this.x + Math.cos(a) * r, this.y + rnd(0.05, 0.3) * this.s, this.z + Math.sin(a) * r).go(Math.cos(a) * 0.35, rnd(0.05, 0.4), Math.sin(a) * 0.35).lives(rnd(0.8, 1.8)).size(0.12 * this.s, 0.34 * this.s)
            .falls(-0.05, 1).spins(rnd(-0.6, 0.6)).colour(h.smoke(), 0.38, h.smoke(), 0.05);
      }

      for (this.drops += k * this.suit.drops; this.drops > 1; this.drops--) {
         double a = rnd(0, 6.283);
         Fx.DOTS.add(Kind.GLOW).at(this.x + Math.cos(a) * wide, this.y + rnd(0.6, 1) * tall, this.z + Math.sin(a) * wide).go(0, -0.2, 0).lives(rnd(0.7, 1.3)).size(0.03 + 0.01 * this.s, 0.015).falls(7, 0.2).streaks(0.035)
            .args(0.8, 0).colour(h.mid(), 0.9, h.edge(), 0.7);
      }
   }

   // they fell: what they wore bursts into sparks where it was
   private void fall() {
      double[] a = new double[3];
      for (Suit.Part p : this.suit.parts) {
         int last = p.p.length - 3;
         this.put(p.head, p.p[last], p.p[last + 1], p.p[last + 2], a, 0);
         for (int i = Fx.some(3); i > 0; i--) {
            Fx.DOTS.add(Kind.GLOW).at(a[0], a[1], a[2]).go(rnd(-1.8, 1.8), rnd(0.2, 2.6), rnd(-1.8, 1.8)).lives(rnd(0.5, 1.2)).size(0.05, 0.01).falls(5, 0.6).streaks(0.04).args(1, 0).colour(this.suit.hue.core(), 1, this.suit.hue.edge(), 0.7);
         }
      }

      Fx.show(new Soul(this.suit.hue, this.x, this.y + 0.4, this.z, 0.45 + 0.22 * this.s, 1.6, 1.5));
   }
}
