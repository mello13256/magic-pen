package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryUtil;

public final class CustomAudio {
   private static final int AL_SOURCE_DISTANCE_MODEL = 512;
   private static final int AL_DISTANCE_MODEL = 53248;
   private static final int AL_LINEAR_DISTANCE = 53251;
   private static final int AL_MAX_DISTANCE = 4131;
   private static final int MAX_BUFFERS = 64;
   private static final int MAX_PLAYING = 24;
   private static final LinkedHashMap<String, Integer> BUFFERS = new LinkedHashMap(16, 0.75F, true);
   private static final List<Integer> PLAYING = new ArrayList();
   private static final Map<String, Boolean> FAILED = new HashMap();
   private static long context;

   private CustomAudio() {
   }

   public static CustomAudio.Pcm decode(byte[] data, double maxSeconds) throws CustomAudio.BadSound {
      if (data.length >= 12
         && data[0] == 82
         && data[1] == 73
         && data[2] == 70
         && data[3] == 70
         && data[8] == 87
         && data[9] == 65
         && data[10] == 86
         && data[11] == 69) {
         return decodeWav(data, maxSeconds);
      } else if (data.length >= 4 && data[0] == 79 && data[1] == 103 && data[2] == 103 && data[3] == 83) {
         return decodeOgg(data, maxSeconds);
      } else {
         throw new CustomAudio.BadSound("not an .ogg or .wav file");
      }
   }

   private static CustomAudio.Pcm decodeOgg(byte[] data, double maxSeconds) throws CustomAudio.BadSound {
      ByteBuffer mem = MemoryUtil.memAlloc(data.length);
      long handle = 0L;
      STBVorbisInfo info = STBVorbisInfo.malloc();

      try {
         mem.put(data).flip();
         int[] error = new int[1];
         handle = STBVorbis.stb_vorbis_open_memory(mem, error, null);
         if (handle == 0L) {
            throw new CustomAudio.BadSound("unreadable Ogg Vorbis file (error " + error[0] + ")");
         }

         STBVorbis.stb_vorbis_get_info(handle, info);
         int channels = info.channels();
         int rate = info.sample_rate();
         if (channels >= 1 && channels <= 8 && rate >= 1000 && rate <= 192000) {
            int length = STBVorbis.stb_vorbis_stream_length_in_samples(handle);
            if (length <= 0) {
               throw new CustomAudio.BadSound("empty sound");
            } else if ((double)length / rate > maxSeconds + 0.05) {
               throw new CustomAudio.BadSound("too long");
            } else {
               short[] interleaved = new short[length * channels];
               int got = STBVorbis.stb_vorbis_get_samples_short_interleaved(handle, channels, interleaved);
               if (got <= 0) {
                  throw new CustomAudio.BadSound("empty sound");
               } else {
                  return new CustomAudio.Pcm(mono(interleaved, Math.min(got, length), channels), rate);
               }
            }
         } else {
            throw new CustomAudio.BadSound("unsupported Ogg Vorbis format");
         }
      } finally {
         if (handle != 0L) {
            STBVorbis.stb_vorbis_close(handle);
         }

         info.free();
         MemoryUtil.memFree(mem);
      }
   }

   private static short[] mono(short[] interleaved, int frames, int channels) {
      if (channels == 1) {
         if (frames == interleaved.length) {
            return interleaved;
         }

         short[] out = new short[frames];
         System.arraycopy(interleaved, 0, out, 0, frames);
         return out;
      } else {
         short[] out = new short[frames];

         for (int f = 0; f < frames; f++) {
            int sum = 0;

            for (int c = 0; c < channels; c++) {
               sum += interleaved[f * channels + c];
            }

            out[f] = (short)(sum / channels);
         }

         return out;
      }
   }

   private static CustomAudio.Pcm decodeWav(byte[] d, double maxSeconds) throws CustomAudio.BadSound {
      int format = -1;
      int channels = 0;
      int rate = 0;
      int bits = 0;
      int dataAt = -1;
      int dataLen = 0;
      int p = 12;

      while (p + 8 <= d.length) {
         String id = new String(d, p, 4, StandardCharsets.US_ASCII);
         long size = le32(d, p + 4) & 4294967295L;
         int body = p + 8;
         if (id.equals("fmt ") && size >= 16L && body + 16 <= d.length) {
            format = le16(d, body);
            channels = le16(d, body + 2);
            rate = le32(d, body + 4);
            bits = le16(d, body + 14);
            if (format == 65534 && size >= 26L && body + 26 <= d.length) {
               format = le16(d, body + 24);
            }
         } else if (id.equals("data")) {
            dataAt = body;
            dataLen = (int)Math.min(size, d.length - body);
            break;
         }

         p = (int)Math.min(2147483647L, body + size + (size & 1L));
      }

      if (format >= 0 && dataAt >= 0) {
         if (channels >= 1 && channels <= 8 && rate >= 1000 && rate <= 192000) {
            boolean pcm = format == 1 && (bits == 8 || bits == 16 || bits == 24 || bits == 32);
            boolean flt = format == 3 && (bits == 32 || bits == 64);
            if (!pcm && !flt) {
               throw new CustomAudio.BadSound("unsupported WAV encoding (use plain PCM)");
            }

            int bytes = bits / 8;
            int frameBytes = bytes * channels;
            int frames = dataLen / frameBytes;
            if (frames <= 0) {
               throw new CustomAudio.BadSound("empty sound");
            }

            if ((double)frames / rate > maxSeconds + 0.05) {
               throw new CustomAudio.BadSound("too long");
            }

            short[] out = new short[frames];

            for (int f = 0; f < frames; f++) {
               double sum = 0.0;

               for (int c = 0; c < channels; c++) {
                  int at = dataAt + f * frameBytes + c * bytes;
                  double v;
                  if (flt) {
                     v = bits == 32 ? Float.intBitsToFloat(le32(d, at)) : Double.longBitsToDouble(le64(d, at));
                  } else if (bits == 8) {
                     v = ((d[at] & 255) - 128) / 128.0;
                  } else if (bits == 16) {
                     v = (short)le16(d, at) / 32768.0;
                  } else if (bits == 24) {
                     int s = d[at] & 255 | (d[at + 1] & 255) << 8 | d[at + 2] << 16;
                     v = s / 8388608.0;
                  } else {
                     v = le32(d, at) / 2.1474836E9F;
                  }

                  sum += v;
               }

               double m = Math.max(-1.0, Math.min(1.0, sum / channels));
               out[f] = (short)Math.round(m * 32767.0);
            }

            return new CustomAudio.Pcm(out, rate);
         } else {
            throw new CustomAudio.BadSound("unsupported WAV format");
         }
      } else {
         throw new CustomAudio.BadSound("broken WAV file");
      }
   }

   private static int le16(byte[] d, int at) {
      return d[at] & 0xFF | (d[at + 1] & 0xFF) << 8;
   }

   private static int le32(byte[] d, int at) {
      return d[at] & 0xFF | (d[at + 1] & 0xFF) << 8 | (d[at + 2] & 0xFF) << 16 | (d[at + 3] & 0xFF) << 24;
   }

   private static long le64(byte[] d, int at) {
      return le32(d, at) & 4294967295L | (long)le32(d, at + 4) << 32;
   }

   public static void play(String hash, byte[] data, boolean positional, double x, double y, double z, float volume, float pitch) {
      try {
         checkContext();
         if (context == 0L || FAILED.containsKey(hash)) {
            return;
         }

         Integer buffer = (Integer)BUFFERS.get(hash);
         if (buffer == null) {
            if (data == null) {
               return;
            }

            CustomAudio.Pcm pcm;
            try {
               pcm = decode(data, 10.0);
            } catch (CustomAudio.BadSound e) {
               FAILED.put(hash, Boolean.TRUE);
               GlyphMagic.LOGGER.warn("Could not play custom sound {}: {}", hash, e.getMessage());
               return;
            }

            buffer = AL10.alGenBuffers();
            AL10.alBufferData(buffer, 4353, pcm.samples, pcm.rate);
            if (AL10.alGetError() != 0) {
               AL10.alDeleteBuffers(buffer);
               return;
            }

            BUFFERS.put(hash, buffer);
            trimBuffers();
         }

         tick();
         if (PLAYING.size() >= 24) {
            return;
         }

         int src = AL10.alGenSources();
         if (AL10.alGetError() != 0) {
            return;
         }

         Minecraft mc = Minecraft.getInstance();
         float category = positional ? mc.options.getSoundSourceVolume(SoundSource.PLAYERS) : 1.0F;
         AL10.alSourcei(src, 4105, buffer);
         AL10.alSourcef(src, 4106, Math.max(0.0F, Math.min(1.0F, volume)) * category);
         AL10.alSourcef(src, 4099, Math.max(0.5F, Math.min(2.0F, pitch)));
         if (positional) {
            AL10.alSourcei(src, 514, 0);
            AL10.alSource3f(src, 4100, (float)x, (float)y, (float)z);
            if (AL10.alIsExtensionPresent("AL_EXT_source_distance_model")) {
               AL10.alEnable(512);
               AL10.alSourcei(src, 53248, 53251);
            }

            AL10.alSourcef(src, 4129, 1.0F);
            AL10.alSourcef(src, 4128, 0.0F);
            AL10.alSourcef(src, 4131, 16.0F * Math.max(1.0F, volume));
         } else {
            AL10.alSourcei(src, 514, 1);
            AL10.alSource3f(src, 4100, 0.0F, 0.0F, 0.0F);
            AL10.alSourcef(src, 4129, 0.0F);
         }

         AL10.alSourcePlay(src);
         if (AL10.alGetError() != 0) {
            AL10.alDeleteSources(src);
            return;
         }

         PLAYING.add(src);
      } catch (Throwable t) {
         GlyphMagic.LOGGER.debug("Custom sound {} not played: {}", hash, t.toString());
      }
   }

   public static boolean loaded(String hash) {
      try {
         checkContext();
      } catch (Throwable t) {
         return false;
      }

      return BUFFERS.containsKey(hash);
   }

   public static void tick() {
      if (!PLAYING.isEmpty()) {
         try {
            checkContext();
            Iterator<Integer> it = PLAYING.iterator();

            while (it.hasNext()) {
               int src = (Integer)it.next();
               if (AL10.alGetSourcei(src, 4112) != 4114) {
                  AL10.alDeleteSources(src);
                  it.remove();
               }
            }
         } catch (Throwable t) {
            PLAYING.clear();
         }
      }
   }

   public static void stopAll() {
      try {
         checkContext();

         for (int src : PLAYING) {
            AL10.alSourceStop(src);
            AL10.alDeleteSources(src);
         }
      } catch (Throwable var2) {
      }

      PLAYING.clear();
   }

   public static void forget(String hash) {
      FAILED.remove(hash);
      Integer b = (Integer)BUFFERS.remove(hash);
      if (b != null) {
         try {
            stopAll();
            AL10.alDeleteBuffers(b);
         } catch (Throwable var3) {
         }
      }
   }

   private static void checkContext() {
      long now = ALC10.alcGetCurrentContext();
      if (now != context) {
         context = now;
         BUFFERS.clear();
         PLAYING.clear();
      }
   }

   private static void trimBuffers() {
      Iterator<Entry<String, Integer>> it = BUFFERS.entrySet().iterator();

      while (BUFFERS.size() > 64 && it.hasNext()) {
         int b = (Integer)((Entry)it.next()).getValue();
         it.remove();

         try {
            stopAll();
            AL10.alDeleteBuffers(b);
         } catch (Throwable var3) {
         }
      }
   }

   public static final class BadSound extends Exception {
      BadSound(String why) {
         super(why);
      }
   }

   public static final class Pcm {
      public final short[] samples;
      public final int rate;

      Pcm(short[] samples, int rate) {
         this.samples = samples;
         this.rate = rate;
      }

      public double seconds() {
         return (double)this.samples.length / Math.max(1, this.rate);
      }
   }
}
