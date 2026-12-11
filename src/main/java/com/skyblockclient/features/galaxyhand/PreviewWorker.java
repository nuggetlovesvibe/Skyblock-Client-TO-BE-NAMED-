package com.skyblockclient.features.galaxyhand;

public final class PreviewWorker implements Runnable {
   public static final int BG_W = 160;
   public static final int BG_H = 90;
   private static final long FRAME_NANOS = 33333333L;
   private final GalaxySettings live;
   private final GalaxySettings snapshot = new GalaxySettings();
   private final long start = System.nanoTime();
   private volatile boolean running = true;
   public volatile int styleOverride = -1;
   private int[] bgBack = new int[14400];
   private int[] handBack = new int[25200];
   private int[] bgFront = new int[14400];
   private int[] handFront = new int[25200];
   private boolean fresh;

   public PreviewWorker(GalaxySettings live) {
      this.live = live;
   }

   public void start() {
      Thread th = new Thread(this, "Galaxy Hand preview");
      th.setDaemon(true);
      th.setPriority(4);
      th.start();
   }

   public void stop() {
      this.running = false;
   }

   @Override
   public void run() {
      while (this.running) {
         long begin = System.nanoTime();
         this.snapshot.copyFrom(this.live);
         if (this.styleOverride >= 0) {
            this.snapshot.style = this.styleOverride;
         }

         double t = (begin - this.start) / 1.0E9;
         double yaw01 = t * 0.015 % 1.0;
         double phase = GalaxyData.vaporPhase();
         double angle = GalaxyData.vaporAngle01(this.snapshot);

         try {
            GalaxyPreview.renderBackground(this.bgBack, 160, 90, this.snapshot, t, phase, angle, yaw01, 0.5);
            GalaxyPreview.renderHand(this.handBack, this.snapshot, t, phase, angle, yaw01, 0.5, 1.0);
         } catch (Throwable var17) {
         }

         synchronized (this) {
            int[] a = this.bgFront;
            this.bgFront = this.bgBack;
            this.bgBack = a;
            int[] b = this.handFront;
            this.handFront = this.handBack;
            this.handBack = b;
            this.fresh = true;
         }

         long sleep = 33333333L - (System.nanoTime() - begin);
         if (sleep > 0L) {
            try {
               Thread.sleep(sleep / 1000000L, (int)(sleep % 1000000L));
            } catch (InterruptedException var15) {
               return;
            }
         }
      }
   }

   public synchronized boolean takeFrame(PreviewWorker.FrameConsumer c) {
      if (!this.fresh) {
         return false;
      } else {
         this.fresh = false;
         c.accept(this.bgFront, this.handFront);
         return true;
      }
   }

   public interface FrameConsumer {
      void accept(int[] var1, int[] var2);
   }
}
