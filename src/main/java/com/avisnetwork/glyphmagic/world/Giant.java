package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Masmorra gigante: um molde so. Escolhe chao plano, mar fundo ou ceu livre, e faz alicerce onde o terreno desce. */
public final class Giant extends Structure {
   private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, GlyphMagic.MODID);
   private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, GlyphMagic.MODID);
   public static final Codec<Giant> CODEC = RecordCodecBuilder.create(i -> i.group(settingsCodec(i), ResourceLocation.CODEC.fieldOf("molde").forGetter(g -> g.mold), Codec.STRING.fieldOf("lugar").forGetter(g -> g.place), BlockPos.CODEC.fieldOf("origem").forGetter(g -> g.origin)).apply(i, Giant::new));
   public static final RegistryObject<StructureType<Giant>> TYPE = TYPES.register("gigante", () -> () -> CODEC);
   public static final RegistryObject<StructurePieceType> PIECE = PIECES.register("gigante", () -> (StructurePieceType)Piece::new);
   private final ResourceLocation mold;
   private final String place;
   /** Onde fica o (0,0,0) do desenho dentro do molde. */
   private final BlockPos origin;

   private Giant(StructureSettings s, ResourceLocation mold, String place, BlockPos origin) {
      super(s);
      this.mold = mold;
      this.place = place;
      this.origin = origin;
   }

   public static void register(IEventBus bus) {
      TYPES.register(bus);
      PIECES.register(bus);
   }

   @Override
   protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
      ChunkPos k = c.chunkPos();
      int x = k.getMiddleBlockX(), z = k.getMiddleBlockZ(), sea = c.chunkGenerator().getSeaLevel();
      boolean wet = this.place.equals("mar"), sky = this.place.equals("ceu");
      int[] h = new int[9];
      for (int i = 0; i < 9; i++) {
         int d = sky ? 40 : 33;
         h[i] = c.chunkGenerator().getBaseHeight(x + (i % 3 - 1) * d, z + (i / 3 - 1) * d, wet ? Heightmap.Types.OCEAN_FLOOR_WG : Heightmap.Types.WORLD_SURFACE_WG, c.heightAccessor(), c.randomState());
      }

      Arrays.sort(h);
      int y;
      if (wet) {
         if (h[7] > sea - 8) {
            return Optional.empty(); // raso demais para o casco
         }

         y = sea - 1;
      } else if (sky) {
         y = Math.max(200 + c.random().nextInt(6), h[8] + 62); // o conves e o chao da ilha ficam acima das nuvens (192 a 196)
         if (y > 240) {
            return Optional.empty();
         }
      } else {
         if (h[0] <= sea || h[8] - h[0] > 12) {
            return Optional.empty(); // morro ou beira de agua
         }

         y = h[5] - 1;
      }

      BlockPos at = new BlockPos(x, y, z);
      Rotation r = Rotation.getRandom(c.random());
      return Optional.of(new GenerationStub(at, b -> b.addPiece(new Piece(c.structureTemplateManager(), this.mold, at, this.origin, r, !wet && !sky))));
   }

   /** Onde o chao cede, a pedra desce ate encontrar apoio. */
   @Override
   public void afterPlace(WorldGenLevel l, StructureManager m, ChunkGenerator g, RandomSource r, BoundingBox box, ChunkPos k, PiecesContainer all) {
      if (this.place.equals("chao")) {
         BoundingBox b = all.calculateBoundingBox();
         BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
         int cx = (b.minX() + b.maxX()) / 2, cz = (b.minZ() + b.maxZ()) / 2, y0 = b.minY() + this.origin.getY() - 4, reach = Math.min(b.getXSpan(), b.getZSpan()) / 2 + 1;
         for (int x = Math.max(box.minX(), b.minX()); x <= Math.min(box.maxX(), b.maxX()); x++) {
            for (int z = Math.max(box.minZ(), b.minZ()); z <= Math.min(box.maxZ(), b.maxZ()); z++) {
               q.set(x, y0, z);
               if (Math.max(Math.abs(x - cx), Math.abs(z - cz)) > reach || l.isEmptyBlock(q)) {
                  continue;
               }

               for (int y = y0 - 1; y > y0 - 26; y--) {
                  q.setY(y);
                  if (!l.isEmptyBlock(q) && !l.getBlockState(q).liquid() && !l.getBlockState(q).canBeReplaced()) {
                     break;
                  }

                  BlockState s = r.nextInt(3) == 0 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.STONE.defaultBlockState();
                  l.setBlock(q, s, 2);
               }
            }
         }
      }
   }

   @Override
   public StructureType<?> type() {
      return TYPE.get();
   }

   public static final class Piece extends TemplateStructurePiece {
      Piece(StructureTemplateManager m, ResourceLocation id, BlockPos at, BlockPos origin, Rotation r, boolean dry) {
         super(PIECE.get(), 0, m, id, id.toString(), settings(origin, r, dry), at.subtract(origin));
      }

      private static StructurePlaceSettings settings(BlockPos origin, Rotation r, boolean dry) {
         return new StructurePlaceSettings().setRotation(r).setRotationPivot(new BlockPos(origin.getX(), 0, origin.getZ())).setKeepLiquids(false);
      }

      Piece(StructurePieceSerializationContext c, CompoundTag t) {
         super(PIECE.get(), t, c.structureTemplateManager(), id -> settings(new BlockPos(t.getInt("Ox"), 0, t.getInt("Oz")), Rotation.valueOf(t.getString("Giro")), true));
      }

      @Override
      protected void addAdditionalSaveData(StructurePieceSerializationContext c, CompoundTag t) {
         super.addAdditionalSaveData(c, t);
         t.putString("Giro", this.placeSettings.getRotation().name());
         t.putInt("Ox", this.placeSettings.getRotationPivot().getX());
         t.putInt("Oz", this.placeSettings.getRotationPivot().getZ());
      }

      @Override
      protected void handleDataMarker(String s, BlockPos p, ServerLevelAccessor l, RandomSource r, BoundingBox b) {
      }
   }
}
