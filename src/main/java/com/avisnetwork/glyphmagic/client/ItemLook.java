package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.world.OrbItem;
import com.avisnetwork.glyphmagic.world.Things;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** As esferas brilham com o shader da propria magia; o tomo e um livro de verdade, em 3D. */
public final class ItemLook implements IClientItemExtensions {
   public static final ItemLook INSTANCE = new ItemLook();
   private Renderer renderer;

   @Override
   public BlockEntityWithoutLevelRenderer getCustomRenderer() {
      if (this.renderer == null) {
         this.renderer = new Renderer();
      }

      return this.renderer;
   }

   private static final class Renderer extends BlockEntityWithoutLevelRenderer {
      Renderer() {
         super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
      }

      @Override
      public void renderByItem(ItemStack s, ItemDisplayContext how, PoseStack pose, MultiBufferSource src, int light, int overlay) {
         if (s.is(Things.TOME.get())) {
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            if (how == ItemDisplayContext.GUI) {
               pose.mulPose(Axis.XP.rotationDegrees(24));
               pose.mulPose(Axis.YP.rotationDegrees(-34));
            }

            Book.item(pose, src, light, how == ItemDisplayContext.GUI || how == ItemDisplayContext.GROUND || how == ItemDisplayContext.FIXED ? 0 : 0.12F);
            pose.popPose();
            return;
         }

         if (relic(s, how, pose, src, light, overlay) || !Shade.ready()) {
            return;
         }

         if (src instanceof MultiBufferSource.BufferSource b) {
            b.endBatch();
         }

         int[] c = OrbItem.colors(s);
         Matrix4f m = new Matrix4f(pose.last().pose());
         Vector3f at = m.transformPosition(new Vector3f(0.5F, 0.5F, 0.5F));
         float k = m.getScale(new Vector3f()).x;
         double t = Fxs.time(Minecraft.getInstance().getFrameTime());
         boolean gui = how == ItemDisplayContext.GUI;
         // Sempre de frente para quem olha.
         Shade.matrix(new Matrix4f().translation(at));
         Shade.on();
         RenderSystem.enableDepthTest();
         double half = k * (gui ? 0.80 : 0.27), y = gui ? 1 : 1;
         int mode = Shade.orb(c[2]);
         Shade.begin(mode, t, 2.5, 1, 1, c[0], c[1]);
         square(half * 0.92, y);
         Shade.end();
         if (c[3] > 1) { // evoluidas e fusoes ganham aneis
            Shade.begin(Shade.CIRCLE, t, 1, 1, 0.85, c[1], 0xFFFFFF, 1 + c[3], 0, 0, 0);
            square(half * 0.80, y);
            Shade.end();
         }

         Shade.off();
         RenderSystem.enableBlend();
      }

      /** Os miticos sao modelos de verdade; a pose de cada mao vem do json do item. */
      private static boolean relic(ItemStack s, ItemDisplayContext how, PoseStack pose, MultiBufferSource src, int light, int overlay) {
         net.minecraft.resources.ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem());
         String n = id == null ? "" : id.getPath();
         if (!com.avisnetwork.glyphmagic.world.Mythic.MODELS.contains(n)) {
            return false;
         }

         if (s.getTag() != null && s.getTag().contains("Longe") && Minecraft.getInstance().level != null && s.getTag().getLong("Longe") > Minecraft.getInstance().level.getGameTime() && how != ItemDisplayContext.GUI) {
            return true; // o malho esta voando
         }

         double now = Fxs.ticks(Minecraft.getInstance().getFrameTime());
         Shape m = Shape.of(n).rest();
         pose.pushPose();
         pose.translate(0.5, 0.5, 0.5);
         pose.scale(1, -1, -1);
         float glow = 0.85F + 0.15F * (float)Math.sin(now * 0.12);
         switch (n) {
            case "selo" -> Regal.rings(m, now, how == ItemDisplayContext.GUI ? 0.35 : 0.6, how == ItemDisplayContext.GROUND ? 1.6 : 0.5);
            case "malho" -> {
               m.get("chama").turn(0, now * 0.1, 0);
               m.get("chama").size = 1 + 0.12F * (float)Math.sin(now * 0.3);
            }
            case "ampulheta" -> {
               if (how == ItemDisplayContext.GUI) {
                  m.get("tudo").turn(0.42, 0.7, 0);
               }
            }
            case "arco" -> {
               net.minecraft.client.player.LocalPlayer p = Minecraft.getInstance().player;
               if (p != null && p.getUseItem() == s && p.isUsingItem()) {
                  double k = Math.min(1, p.getTicksUsingItem() / 18.0);
                  m.get("gC").turn(-0.35 * k, 0, 0);
                  m.get("gB").turn(0.35 * k, 0, 0);
                  m.get("fioC").turn(0.62 * k, 0, 0); // o fio abre para tras, na direcao da mao
                  m.get("fioB").turn(-0.62 * k, 0, 0);
                  glow = (float)(0.6 + 0.4 * k);
               }
            }
            default -> {
            }
         }

         m.draw(pose, src, n.equals("selo") ? Regal.shine(light) : light, overlay, glow);
         pose.popPose();
         return true;
      }

      private static void square(double h, double y) {
         Shade.raw(-h, -h * y, 0, -1, -1);
         Shade.raw(h, -h * y, 0, 1, -1);
         Shade.raw(h, h * y, 0, 1, 1);
         Shade.raw(-h, h * y, 0, -1, 1);
      }
   }
}
