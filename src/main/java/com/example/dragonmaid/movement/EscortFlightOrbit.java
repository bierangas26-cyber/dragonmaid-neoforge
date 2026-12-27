package com.example.dragonmaid.movement;

import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class EscortFlightOrbit {
   private static final int POSITIONS_PER_RING = 8;
   private static final int RESERVATION_TICKS = 80;
   private static final double SECTOR = (Math.PI / 4D);
   private static final Map<Player, EscortFlightOrbit.Formation> FORMATIONS = new WeakHashMap();

   private EscortFlightOrbit() {
   }

   static Vec3 offset(Player owner, UUID dragon, Vec3 relative, long time, boolean hovering, RandomSource random) {
      EscortFlightOrbit.Formation formation = (EscortFlightOrbit.Formation)FORMATIONS.computeIfAbsent(owner, (ignored) -> new EscortFlightOrbit.Formation());
      EscortFlightOrbit.Reservation reservation = formation.reserve(dragon, relative, time);
      if (!hovering) {
         reservation.nextShift = 0L;
      } else if (reservation.nextShift == 0L) {
         reservation.schedule(time, random);
      } else if (time >= reservation.nextShift) {
         reservation.shift(time, random);
      }

      int ring = reservation.slot / 8;
      double radius = (double)(5 + ring * 4) + reservation.radiusShift;
      double angle = angleOf(reservation.slot) + reservation.angleShift;
      double height = 0.6D + (double)ring * 1.4D + 0.35D * (double)(reservation.slot % 2) + reservation.heightShift;
      return new Vec3(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
   }

   private static double angleOf(int slot) {
      return ((double)(slot % 8) + 0.5D * (double)(slot / 8 % 2)) * (Math.PI / 4D);
   }

   static void release(Player owner, UUID dragon) {
      EscortFlightOrbit.Formation formation = (EscortFlightOrbit.Formation)FORMATIONS.get(owner);
      if (formation != null) {
         formation.reservations.remove(dragon);
         if (formation.reservations.isEmpty()) {
            FORMATIONS.remove(owner);
         }
      }

   }

   private static final class Formation {
      private final Map<UUID, EscortFlightOrbit.Reservation> reservations = new HashMap();
      private long nextPrune;

      private Formation() {
      }

      EscortFlightOrbit.Reservation reserve(UUID dragon, Vec3 relative, long time) {
         if (time >= this.nextPrune) {
            this.reservations.values().removeIf((reservationx) -> time >= reservationx.expires);
            this.nextPrune = time + 20L;
         }

         EscortFlightOrbit.Reservation existing = (EscortFlightOrbit.Reservation)this.reservations.get(dragon);
         if (existing != null) {
            existing.expires = time + 80L;
            return existing;
         } else {
            BitSet occupied = new BitSet();

            for(EscortFlightOrbit.Reservation reservation : this.reservations.values()) {
               occupied.set(reservation.slot);
            }

            int first = occupied.nextClearBit(0);
            int ring = first / 8;
            int end = (ring + 1) * 8;
            double currentAngle = Math.atan2(relative.z, relative.x);
            int slot = first;
            double closest = Double.POSITIVE_INFINITY;

            for(int candidate = first; candidate < end; candidate = occupied.nextClearBit(candidate + 1)) {
               double difference = Math.abs(Mth.wrapDegrees(Math.toDegrees(currentAngle - EscortFlightOrbit.angleOf(candidate))));
               if (difference < closest) {
                  closest = difference;
                  slot = candidate;
               }
            }

            EscortFlightOrbit.Reservation reservation = new EscortFlightOrbit.Reservation(slot, time + 80L);
            this.reservations.put(dragon, reservation);
            return reservation;
         }
      }
   }

   private static final class Reservation {
      private final int slot;
      private long expires;
      private long nextShift;
      private double angleShift;
      private double radiusShift;
      private double heightShift;

      Reservation(int slot, long expires) {
         this.slot = slot;
         this.expires = expires;
      }

      void schedule(long time, RandomSource random) {
         this.nextShift = time + 100L + (long)random.nextInt(121);
      }

      void shift(long time, RandomSource random) {
         this.angleShift = (random.nextDouble() - 0.5D) * 0.24D;
         this.radiusShift = random.nextDouble() - 0.5D;
         this.heightShift = (random.nextDouble() - 0.5D) * 0.8D;
         this.schedule(time, random);
      }
   }
}
