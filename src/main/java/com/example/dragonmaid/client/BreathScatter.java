package com.example.dragonmaid.client;

final class BreathScatter {
   static final int COLUMNS = 9;
   static final int ROWS = 5;
   static final int CELLS = 45;

   private BreathScatter() {
   }

   static int count(int quality) {
      return quality == 0 ? 54 : (quality == 1 ? 30 : 12);
   }

   static BreathScatter.Sample sample(long seed, int tick, int index) {
      long n = seed + (long)tick * 1009L + (long)index * 37L;
      double u = fract((double)index * 0.6180339887498949D + unit(seed + (long)tick * 101L));
      double side = (u * 2.0D - 1.0D) * 0.97D;
      int layer = index % 6;
      double height = (unit(n + 7L) * 2.0D - 1.0D) * Math.sqrt(1.0D - side * side);
      if (layer == 0 || layer == 2) {
         height *= 0.48D;
      }

      if (layer == 4 || layer == 5) {
         double angle = u * Math.PI * 2.0D;
         double radius = 0.7D + unit(n + 23L) * 0.25D;
         side = Math.cos(angle) * radius;
         height = Math.sin(angle) * radius;
      }

      return new BreathScatter.Sample(side, height * 0.96D, unit(n + 19L), layer);
   }

   static BreathScatter.Sample fireSample(long seed, int tick, int index) {
      BreathScatter.Sample sample = sample(seed, tick, index);
      if (sample.layer != 0 && sample.layer != 2) {
         return sample.layer == 1 ? new BreathScatter.Sample(sample.side * 0.68D, sample.height * 0.48D * 0.9D, sample.depth, sample.layer) : sample;
      } else {
         return new BreathScatter.Sample(sample.side * 0.68D, sample.height * 0.9D, sample.depth, sample.layer);
      }
   }

   static int cell(double side, double height) {
      int x = Math.max(0, Math.min(8, (int)((side + 1.0D) * 0.5D * 9.0D)));
      int y = Math.max(0, Math.min(4, (int)((height + 1.0D) * 0.5D * 5.0D)));
      return y * 9 + x;
   }

   private static double fract(double n) {
      return n - Math.floor(n);
   }

   private static double unit(long n) {
      n = (n ^ n >>> 30) * -4658895280553007687L;
      n = (n ^ n >>> 27) * -7723592293110705685L;
      return (double)((n ^ n >>> 31) >>> 11) * (double)1.110223E-16F;
   }

   static record Sample(double side, double height, double depth, int layer) {
   }
}
